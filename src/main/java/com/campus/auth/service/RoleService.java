package com.campus.auth.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campus.auth.common.PageResult;
import com.campus.auth.entity.Menu;
import com.campus.auth.entity.Permission;
import com.campus.auth.entity.Role;
import com.campus.auth.entity.RoleMenu;
import com.campus.auth.entity.RolePermission;
import com.campus.auth.exception.BusinessException;
import com.campus.auth.mapper.MenuMapper;
import com.campus.auth.mapper.PermissionMapper;
import com.campus.auth.mapper.RoleMapper;
import com.campus.auth.mapper.RoleMenuMapper;
import com.campus.auth.mapper.RolePermissionMapper;
import com.campus.auth.mapper.UserRoleMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.List;

/**
 * 角色服务类
 * 处理角色的增删改查、权限分配等业务
 */
@Service
public class RoleService {

    private static final Logger logger = LoggerFactory.getLogger(RoleService.class);

    @Autowired
    private RoleMapper roleMapper;

    @Autowired
    private MenuMapper menuMapper;

    @Autowired
    private PermissionMapper permissionMapper;

    @Autowired
    private RoleMenuMapper roleMenuMapper;

    @Autowired
    private RolePermissionMapper rolePermissionMapper;

    @Autowired
    private UserRoleMapper userRoleMapper;

    /**
     * 分页查询角色列表
     */
    public PageResult<Role> getRolePage(Integer pageNum, Integer pageSize,
                                         String roleName, String roleCode, Integer status) {
        Page<Role> page = new Page<>(pageNum, pageSize);
        
        LambdaQueryWrapper<Role> wrapper = new LambdaQueryWrapper<>();
        wrapper.like(StringUtils.hasText(roleName), Role::getRoleName, roleName);
        wrapper.like(StringUtils.hasText(roleCode), Role::getRoleCode, roleCode);
        wrapper.eq(status != null, Role::getStatus, status);
        wrapper.orderByAsc(Role::getRoleLevel);
        wrapper.orderByDesc(Role::getCreateTime);
        
        Page<Role> result = roleMapper.selectPage(page, wrapper);
        
        return PageResult.fromPage(result);
    }

    /**
     * 查询所有角色
     */
    public List<Role> getAllRoles() {
        LambdaQueryWrapper<Role> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Role::getStatus, 1);
        wrapper.orderByAsc(Role::getRoleLevel);
        return roleMapper.selectList(wrapper);
    }

    /**
     * 根据ID查询角色详情
     */
    public Role getRoleById(Long id) {
        Role role = roleMapper.selectById(id);
        if (role == null) {
            throw new BusinessException(404, "角色不存在");
        }
        return role;
    }

    /**
     * 新增角色
     */
    @Transactional(rollbackFor = Exception.class)
    public Role createRole(Role role) {
        // 检查角色编码是否已存在
        Role existRole = roleMapper.selectByRoleCode(role.getRoleCode());
        if (existRole != null) {
            throw new BusinessException(400, "角色编码已存在");
        }

        // 设置默认值
        if (role.getStatus() == null) {
            role.setStatus(1);
        }
        if (role.getRoleLevel() == null) {
            role.setRoleLevel(99);
        }
        if (role.getDataScope() == null) {
            role.setDataScope(5);
        }

        roleMapper.insert(role);

        logger.info("创建角色成功: {}", role.getRoleName());
        return role;
    }

    /**
     * 更新角色信息
     */
    @Transactional(rollbackFor = Exception.class)
    public Role updateRole(Role role) {
        Role existRole = roleMapper.selectById(role.getId());
        if (existRole == null) {
            throw new BusinessException(404, "角色不存在");
        }

        // 超级管理员角色不能修改角色编码
        if ("SUPER_ADMIN".equals(existRole.getRoleCode())) {
            role.setRoleCode(null);
        }

        roleMapper.updateById(role);

        logger.info("更新角色成功: {}", existRole.getRoleName());
        return roleMapper.selectById(role.getId());
    }

    /**
     * 删除角色
     */
    @Transactional(rollbackFor = Exception.class)
    public void deleteRole(Long id) {
        Role role = roleMapper.selectById(id);
        if (role == null) {
            throw new BusinessException(404, "角色不存在");
        }

        // 超级管理员不能删除
        if ("SUPER_ADMIN".equals(role.getRoleCode())) {
            throw new BusinessException(400, "超级管理员角色不可删除");
        }

        // 检查是否有用户绑定该角色
        LambdaQueryWrapper<com.campus.auth.entity.UserRole> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(com.campus.auth.entity.UserRole::getRoleId, id);
        Long count = userRoleMapper.selectCount(wrapper);
        if (count > 0) {
            throw new BusinessException(400, "该角色下还有用户，无法删除");
        }

        // 删除角色菜单关联
        roleMenuMapper.deleteByRoleId(id);

        // 删除角色权限关联
        rolePermissionMapper.deleteByRoleId(id);

        // 逻辑删除角色
        roleMapper.deleteById(id);

        logger.info("删除角色成功: {}", role.getRoleName());
    }

    /**
     * 批量删除角色
     */
    @Transactional(rollbackFor = Exception.class)
    public void batchDeleteRoles(List<Long> ids) {
        for (Long id : ids) {
            deleteRole(id);
        }
    }

    /**
     * 修改角色状态
     */
    @Transactional(rollbackFor = Exception.class)
    public void updateStatus(Long id, Integer status) {
        Role role = roleMapper.selectById(id);
        if (role == null) {
            throw new BusinessException(404, "角色不存在");
        }

        // 超级管理员不能禁用
        if ("SUPER_ADMIN".equals(role.getRoleCode()) && status == 0) {
            throw new BusinessException(400, "超级管理员角色不可禁用");
        }

        role.setStatus(status);
        roleMapper.updateById(role);

        logger.info("更新角色状态成功: {}, status={}", role.getRoleName(), status);
    }

    /**
     * 获取角色的菜单ID列表
     */
    public List<Long> getRoleMenuIds(Long roleId) {
        return roleMapper.selectMenuIdsByRoleId(roleId);
    }

    /**
     * 获取角色的权限ID列表
     */
    public List<Long> getRolePermissionIds(Long roleId) {
        return roleMapper.selectPermissionIdsByRoleId(roleId);
    }

    /**
     * 为角色分配菜单权限
     */
    @Transactional(rollbackFor = Exception.class)
    public void assignMenus(Long roleId, List<Long> menuIds) {
        Role role = roleMapper.selectById(roleId);
        if (role == null) {
            throw new BusinessException(404, "角色不存在");
        }

        // 删除原有关联
        roleMenuMapper.deleteByRoleId(roleId);

        // 添加新关联
        if (menuIds != null && !menuIds.isEmpty()) {
            List<RoleMenu> roleMenus = new ArrayList<>();
            for (Long menuId : menuIds) {
                RoleMenu rm = new RoleMenu();
                rm.setRoleId(roleId);
                rm.setMenuId(menuId);
                roleMenus.add(rm);
            }
            roleMenuMapper.batchInsert(roleMenus);
        }

        logger.info("分配菜单权限成功: roleId={}, menuIds={}", roleId, menuIds);
    }

    /**
     * 为角色分配接口权限
     */
    @Transactional(rollbackFor = Exception.class)
    public void assignPermissions(Long roleId, List<Long> permissionIds) {
        Role role = roleMapper.selectById(roleId);
        if (role == null) {
            throw new BusinessException(404, "角色不存在");
        }

        // 删除原有关联
        rolePermissionMapper.deleteByRoleId(roleId);

        // 添加新关联
        if (permissionIds != null && !permissionIds.isEmpty()) {
            List<RolePermission> rolePermissions = new ArrayList<>();
            for (Long permissionId : permissionIds) {
                RolePermission rp = new RolePermission();
                rp.setRoleId(roleId);
                rp.setPermissionId(permissionId);
                rolePermissions.add(rp);
            }
            rolePermissionMapper.batchInsert(rolePermissions);
        }

        logger.info("分配接口权限成功: roleId={}, permissionIds={}", roleId, permissionIds);
    }

    /**
     * 批量配置角色权限
     * 支持为多个角色批量分配相同的权限
     */
    @Transactional(rollbackFor = Exception.class)
    public void batchAssignPermissions(List<Long> roleIds, List<Long> menuIds, List<Long> permissionIds) {
        if (roleIds == null || roleIds.isEmpty()) {
            throw new BusinessException(400, "请选择要配置的角色");
        }

        for (Long roleId : roleIds) {
            // 分配菜单权限
            if (menuIds != null) {
                assignMenus(roleId, menuIds);
            }
            // 分配接口权限
            if (permissionIds != null) {
                assignPermissions(roleId, permissionIds);
            }
        }

        logger.info("批量配置权限成功: roleIds={}, menuIds={}, permissionIds={}", 
            roleIds, menuIds, permissionIds);
    }

    /**
     * 根据用户ID查询角色列表
     */
    public List<Role> getRolesByUserId(Long userId) {
        return roleMapper.selectRolesByUserId(userId);
    }
}