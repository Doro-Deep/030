package com.campus.auth.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.campus.auth.entity.Menu;
import com.campus.auth.entity.Role;
import com.campus.auth.exception.BusinessException;
import com.campus.auth.mapper.MenuMapper;
import com.campus.auth.mapper.RoleMenuMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 菜单服务类
 * 处理菜单的增删改查、树形结构构建等业务
 */
@Service
public class MenuService {

    private static final Logger logger = LoggerFactory.getLogger(MenuService.class);

    @Autowired
    private MenuMapper menuMapper;

    @Autowired
    private RoleMenuMapper roleMenuMapper;

    /**
     * 获取所有菜单（树形结构）
     */
    public List<Menu> getAllMenusTree() {
        List<Menu> allMenus = menuMapper.selectAllMenus();
        return buildMenuTree(allMenus);
    }

    /**
     * 根据用户ID获取菜单树
     */
    public List<Menu> getUserMenusTree(Long userId) {
        // 超级管理员获取所有菜单
        if (isSuperAdmin(userId)) {
            return getAllMenusTree();
        }

        List<Menu> userMenus = menuMapper.selectMenusByUserId(userId);
        return buildMenuTree(userMenus);
    }

    /**
     * 根据角色ID列表获取菜单树
     */
    public List<Menu> getMenusByRoleIds(List<Long> roleIds) {
        if (CollectionUtils.isEmpty(roleIds)) {
            return new ArrayList<>();
        }
        List<Menu> menus = menuMapper.selectMenusByRoleIds(roleIds);
        return buildMenuTree(menus);
    }

    /**
     * 根据ID查询菜单详情
     */
    public Menu getMenuById(Long id) {
        Menu menu = menuMapper.selectById(id);
        if (menu == null) {
            throw new BusinessException(404, "菜单不存在");
        }
        return menu;
    }

    /**
     * 新增菜单
     */
    @Transactional(rollbackFor = Exception.class)
    public Menu createMenu(Menu menu) {
        // 检查父菜单是否存在
        if (menu.getParentId() != null && menu.getParentId() > 0) {
            Menu parentMenu = menuMapper.selectById(menu.getParentId());
            if (parentMenu == null) {
                throw new BusinessException(400, "父菜单不存在");
            }
        }

        // 设置默认值
        if (menu.getParentId() == null) {
            menu.setParentId(0L);
        }
        if (menu.getSort() == null) {
            menu.setSort(0);
        }
        if (menu.getVisible() == null) {
            menu.setVisible(1);
        }
        if (menu.getStatus() == null) {
            menu.setStatus(1);
        }
        if (menu.getIsFrame() == null) {
            menu.setIsFrame(0);
        }
        if (menu.getIsCache() == null) {
            menu.setIsCache(0);
        }

        menuMapper.insert(menu);

        logger.info("创建菜单成功: {}", menu.getMenuName());
        return menu;
    }

    /**
     * 更新菜单
     */
    @Transactional(rollbackFor = Exception.class)
    public Menu updateMenu(Menu menu) {
        Menu existMenu = menuMapper.selectById(menu.getId());
        if (existMenu == null) {
            throw new BusinessException(404, "菜单不存在");
        }

        // 检查父菜单是否存在
        if (menu.getParentId() != null && menu.getParentId() > 0) {
            // 不能将自己设为父菜单
            if (menu.getParentId().equals(menu.getId())) {
                throw new BusinessException(400, "不能将自己设为父菜单");
            }
            Menu parentMenu = menuMapper.selectById(menu.getParentId());
            if (parentMenu == null) {
                throw new BusinessException(400, "父菜单不存在");
            }
        }

        menuMapper.updateById(menu);

        logger.info("更新菜单成功: {}", existMenu.getMenuName());
        return menuMapper.selectById(menu.getId());
    }

    /**
     * 删除菜单
     */
    @Transactional(rollbackFor = Exception.class)
    public void deleteMenu(Long id) {
        Menu menu = menuMapper.selectById(id);
        if (menu == null) {
            throw new BusinessException(404, "菜单不存在");
        }

        // 检查是否有子菜单
        List<Menu> children = menuMapper.selectMenusByParentId(id);
        if (!children.isEmpty()) {
            throw new BusinessException(400, "存在子菜单，无法删除");
        }

        // 检查是否有角色绑定该菜单
        LambdaQueryWrapper<com.campus.auth.entity.RoleMenu> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(com.campus.auth.entity.RoleMenu::getMenuId, id);
        Long count = roleMenuMapper.selectCount(wrapper);
        if (count > 0) {
            throw new BusinessException(400, "该菜单已分配给角色，无法删除");
        }

        // 删除菜单角色关联
        roleMenuMapper.deleteByMenuId(id);

        // 逻辑删除菜单
        menuMapper.deleteById(id);

        logger.info("删除菜单成功: {}", menu.getMenuName());
    }

    /**
     * 构建菜单树形结构
     */
    private List<Menu> buildMenuTree(List<Menu> menus) {
        if (CollectionUtils.isEmpty(menus)) {
            return new ArrayList<>();
        }

        // 按父ID分组
        Map<Long, List<Menu>> menuMap = menus.stream()
                .collect(Collectors.groupingBy(
                        menu -> menu.getParentId() == null ? 0L : menu.getParentId(),
                        Collectors.toList()
                ));

        // 找出所有顶级菜单（parentId为0或不在菜单列表中的）
        List<Long> menuIds = menus.stream().map(Menu::getId).collect(Collectors.toList());
        List<Menu> rootMenus = new ArrayList<>();

        for (Menu menu : menus) {
            Long parentId = menu.getParentId() == null ? 0L : menu.getParentId();
            if (parentId == 0 || !menuIds.contains(parentId)) {
                if (!rootMenus.contains(menu)) {
                    rootMenus.add(menu);
                }
            }
            // 设置子菜单
            List<Menu> children = menuMap.get(menu.getId());
            if (children != null) {
                // 按排序号排序
                children.sort(Comparator.comparingInt(m -> m.getSort() == null ? 0 : m.getSort()));
                menu.setChildren(children);
            }
        }

        // 顶级菜单按排序号排序
        rootMenus.sort(Comparator.comparingInt(m -> m.getSort() == null ? 0 : m.getSort()));

        return rootMenus;
    }

    /**
     * 判断用户是否是超级管理员
     * 简化实现，实际项目中可以通过角色编码判断
     */
    private boolean isSuperAdmin(Long userId) {
        // 用户ID为1的是超级管理员
        return userId != null && userId == 1L;
    }

    /**
     * 查询菜单列表（非树形）
     */
    public List<Menu> getMenuList(String menuName, Integer status) {
        LambdaQueryWrapper<Menu> wrapper = new LambdaQueryWrapper<>();
        wrapper.like(StringUtils.hasText(menuName), Menu::getMenuName, menuName);
        wrapper.eq(status != null, Menu::getStatus, status);
        wrapper.orderByAsc(Menu::getParentId);
        wrapper.orderByAsc(Menu::getSort);
        
        return menuMapper.selectList(wrapper);
    }
}