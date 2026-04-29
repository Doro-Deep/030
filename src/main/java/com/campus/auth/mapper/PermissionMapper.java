package com.campus.auth.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.campus.auth.entity.Permission;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 权限Mapper接口
 */
@Mapper
public interface PermissionMapper extends BaseMapper<Permission> {

    /**
     * 根据用户ID查询权限列表
     */
    @Select("SELECT DISTINCT p.* FROM sys_user_role ur " +
            "INNER JOIN sys_role_permission rp ON ur.role_id = rp.role_id " +
            "INNER JOIN sys_permission p ON rp.permission_id = p.id " +
            "WHERE ur.user_id = #{userId} AND p.status = 1 AND p.deleted = 0")
    List<Permission> selectPermissionsByUserId(@Param("userId") Long userId);

    /**
     * 根据角色ID查询权限列表
     */
    @Select("SELECT p.* FROM sys_role_permission rp " +
            "INNER JOIN sys_permission p ON rp.permission_id = p.id " +
            "WHERE rp.role_id = #{roleId} AND p.status = 1 AND p.deleted = 0")
    List<Permission> selectPermissionsByRoleId(@Param("roleId") Long roleId);

    /**
     * 查询所有公开权限（无需认证）
     */
    @Select("SELECT * FROM sys_permission WHERE is_public = 1 AND status = 1 AND deleted = 0")
    List<Permission> selectPublicPermissions();

    /**
     * 根据权限标识查询权限
     */
    @Select("SELECT * FROM sys_permission WHERE permission_code = #{permissionCode} AND deleted = 0")
    Permission selectByPermissionCode(@Param("permissionCode") String permissionCode);

    /**
     * 根据请求URL和请求方式查询权限
     */
    @Select("SELECT * FROM sys_permission WHERE request_url = #{requestUrl} " +
            "AND request_method = #{requestMethod} AND deleted = 0")
    Permission selectByUrlAndMethod(@Param("requestUrl") String requestUrl, @Param("requestMethod") String requestMethod);
}