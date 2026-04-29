package com.campus.auth.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campus.auth.common.PageResult;
import com.campus.auth.entity.Permission;
import com.campus.auth.exception.BusinessException;
import com.campus.auth.mapper.PermissionMapper;
import com.campus.auth.mapper.RolePermissionMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;

/**
 * 权限服务类
 * 处理接口权限的增删改查、权限校验等业务
 */
@Service
public class PermissionService {

    private static final Logger logger = LoggerFactory.getLogger(PermissionService.class);

    @Autowired
    private PermissionMapper permissionMapper;

    @Autowired
    private RolePermissionMapper rolePermissionMapper;

    /**
     * 分页查询权限列表
     */
    public PageResult<Permission> getPermissionPage(Integer pageNum, Integer pageSize,
                                                      String permissionName, String permissionCode,
                                                      Integer resourceType, Integer status) {
        Page<Permission> page = new Page<>(pageNum, pageSize);
        
        LambdaQueryWrapper<Permission> wrapper = new LambdaQueryWrapper<>();
        wrapper.like(StringUtils.hasText(permissionName), Permission::getPermissionName, permissionName);
        wrapper.like(StringUtils.hasText(permissionCode), Permission::getPermissionCode, permissionCode);
        wrapper.eq(resourceType != null, Permission::getResourceType, resourceType);
        wrapper.eq(status != null, Permission::getStatus, status);
        wrapper.orderByDesc(Permission::getCreateTime);
        
        Page<Permission> result = permissionMapper.selectPage(page, wrapper);
        
        return PageResult.fromPage(result);
    }

    /**
     * 查询所有权限
     */
    public List<Permission> getAllPermissions() {
        LambdaQueryWrapper<Permission> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Permission::getStatus, 1);
        wrapper.orderByAsc(Permission::getResourceType);
        return permissionMapper.selectList(wrapper);
    }

    /**
     * 查询公开权限
     */
    public List<Permission> getPublicPermissions() {
        return permissionMapper.selectPublicPermissions();
    }

    /**
     * 根据ID查询权限详情
     */
    public Permission getPermissionById(Long id) {
        Permission permission = permissionMapper.selectById(id);
        if (permission == null) {
            throw new BusinessException(404, "权限不存在");
        }
        return permission;
    }

    /**
     * 新增权限
     */
    @Transactional(rollbackFor = Exception.class)
    public Permission createPermission(Permission permission) {
        // 检查权限编码是否已存在
        Permission existPermission = permissionMapper.selectByPermissionCode(permission.getPermissionCode());
        if (existPermission != null) {
            throw new BusinessException(400, "权限编码已存在");
        }

        // 设置默认值
        if (permission.getStatus() == null) {
            permission.setStatus(1);
        }
        if (permission.getIsPublic() == null) {
            permission.setIsPublic(0);
        }
        if (permission.getResourceType() == null) {
            permission.setResourceType(2); // 默认接口类型
        }

        permissionMapper.insert(permission);

        logger.info("创建权限成功: {}", permission.getPermissionName());
        return permission;
    }

    /**
     * 更新权限
     */
    @Transactional(rollbackFor = Exception.class)
    public Permission updatePermission(Permission permission) {
        Permission existPermission = permissionMapper.selectById(permission.getId());
        if (existPermission == null) {
            throw new BusinessException(404, "权限不存在");
        }

        permissionMapper.updateById(permission);

        logger.info("更新权限成功: {}", existPermission.getPermissionName());
        return permissionMapper.selectById(permission.getId());
    }

    /**
     * 删除权限
     */
    @Transactional(rollbackFor = Exception.class)
    public void deletePermission(Long id) {
        Permission permission = permissionMapper.selectById(id);
        if (permission == null) {
            throw new BusinessException(404, "权限不存在");
        }

        // 检查是否有角色绑定该权限
        LambdaQueryWrapper<com.campus.auth.entity.RolePermission> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(com.campus.auth.entity.RolePermission::getPermissionId, id);
        Long count = rolePermissionMapper.selectCount(wrapper);
        if (count > 0) {
            throw new BusinessException(400, "该权限已分配给角色，无法删除");
        }

        // 删除角色权限关联
        rolePermissionMapper.deleteByPermissionId(id);

        // 逻辑删除权限
        permissionMapper.deleteById(id);

        logger.info("删除权限成功: {}", permission.getPermissionName());
    }

    /**
     * 批量删除权限
     */
    @Transactional(rollbackFor = Exception.class)
    public void batchDeletePermissions(List<Long> ids) {
        for (Long id : ids) {
            deletePermission(id);
        }
    }

    /**
     * 修改权限状态
     */
    @Transactional(rollbackFor = Exception.class)
    public void updateStatus(Long id, Integer status) {
        Permission permission = permissionMapper.selectById(id);
        if (permission == null) {
            throw new BusinessException(404, "权限不存在");
        }

        permission.setStatus(status);
        permissionMapper.updateById(permission);

        logger.info("更新权限状态成功: {}, status={}", permission.getPermissionName(), status);
    }

    /**
     * 根据用户ID查询权限列表
     */
    public List<Permission> getPermissionsByUserId(Long userId) {
        return permissionMapper.selectPermissionsByUserId(userId);
    }

    /**
     * 根据角色ID查询权限列表
     */
    public List<Permission> getPermissionsByRoleId(Long roleId) {
        return permissionMapper.selectPermissionsByRoleId(roleId);
    }

    /**
     * 检查用户是否有指定权限
     */
    public boolean hasPermission(Long userId, String permissionCode) {
        // 超级管理员拥有所有权限
        if (isSuperAdmin(userId)) {
            return true;
        }

        List<Permission> userPermissions = getPermissionsByUserId(userId);
        return userPermissions.stream()
                .anyMatch(p -> permissionCode.equals(p.getPermissionCode()));
    }

    /**
     * 检查用户是否有任意一个指定权限
     */
    public boolean hasAnyPermission(Long userId, List<String> permissionCodes) {
        if (permissionCodes == null || permissionCodes.isEmpty()) {
            return true;
        }

        for (String code : permissionCodes) {
            if (hasPermission(userId, code)) {
                return true;
            }
        }
        return false;
    }

    /**
     * 检查用户是否有所有指定权限
     */
    public boolean hasAllPermissions(Long userId, List<String> permissionCodes) {
        if (permissionCodes == null || permissionCodes.isEmpty()) {
            return true;
        }

        for (String code : permissionCodes) {
            if (!hasPermission(userId, code)) {
                return false;
            }
        }
        return true;
    }

    /**
     * 检查用户是否有指定角色
     */
    public boolean hasRole(Long userId, String roleCode) {
        // 超级管理员拥有所有角色
        if (isSuperAdmin(userId)) {
            return true;
        }

        // 这里可以扩展为查询用户角色
        // 简化实现，实际项目中应该查询数据库
        return false;
    }

    /**
     * 判断用户是否是超级管理员
     */
    private boolean isSuperAdmin(Long userId) {
        return userId != null && userId == 1L;
    }

    /**
     * 批量导入权限
     */
    @Transactional(rollbackFor = Exception.class)
    public void batchImportPermissions(List<Permission> permissions) {
        if (permissions == null || permissions.isEmpty()) {
            return;
        }

        for (Permission permission : permissions) {
            try {
                createPermission(permission);
            } catch (BusinessException e) {
                // 忽略已存在的权限
                if (!"权限编码已存在".equals(e.getMessage())) {
                    throw e;
                }
            }
        }

        logger.info("批量导入权限成功: 数量={}", permissions.size());
    }
}