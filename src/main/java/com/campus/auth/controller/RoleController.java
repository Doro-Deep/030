package com.campus.auth.controller;

import com.campus.auth.annotation.OperationLog;
import com.campus.auth.annotation.RequirePermission;
import com.campus.auth.common.PageResult;
import com.campus.auth.common.Result;
import com.campus.auth.entity.Role;
import com.campus.auth.service.RoleService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 角色控制器
 * 处理角色的增删改查、权限分配等接口
 * 
 * <p>接口列表：</p>
 * <ul>
 *     <li>GET /api/system/role/list - 分页查询角色列表</li>
 *     <li>GET /api/system/role/all - 查询所有角色</li>
 *     <li>GET /api/system/role/{id} - 根据ID查询角色详情</li>
 *     <li>POST /api/system/role - 新增角色</li>
 *     <li>PUT /api/system/role - 更新角色</li>
 *     <li>DELETE /api/system/role/{id} - 删除角色</li>
 *     <li>DELETE /api/system/role/batch - 批量删除角色</li>
 *     <li>PUT /api/system/role/status - 修改角色状态</li>
 *     <li>GET /api/system/role/{id}/menuIds - 获取角色菜单ID</li>
 *     <li>GET /api/system/role/{id}/permissionIds - 获取角色权限ID</li>
 *     <li>POST /api/system/role/menu - 分配菜单权限</li>
 *     <li>POST /api/system/role/permission - 分配接口权限</li>
 * </ul>
 */
@Api(tags = "角色管理")
@RestController
@RequestMapping("/system/role")
public class RoleController {

    @Autowired
    private RoleService roleService;

    /**
     * 分页查询角色列表
     */
    @ApiOperation("分页查询角色列表")
    @RequirePermission("system:role:list")
    @OperationLog(module = "角色管理", operation = "查询角色列表")
    @GetMapping("/list")
    public Result<PageResult<Role>> getRoleList(
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize,
            @RequestParam(required = false) String roleName,
            @RequestParam(required = false) String roleCode,
            @RequestParam(required = false) Integer status) {
        
        PageResult<Role> result = roleService.getRolePage(pageNum, pageSize, roleName, roleCode, status);
        return Result.success(result);
    }

    /**
     * 查询所有角色
     */
    @ApiOperation("查询所有角色")
    @RequirePermission("system:role:list")
    @GetMapping("/all")
    public Result<List<Role>> getAllRoles() {
        List<Role> roles = roleService.getAllRoles();
        return Result.success(roles);
    }

    /**
     * 根据ID查询角色详情
     */
    @ApiOperation("根据ID查询角色详情")
    @RequirePermission("system:role:get")
    @GetMapping("/{id}")
    public Result<Role> getRoleById(@PathVariable Long id) {
        Role role = roleService.getRoleById(id);
        return Result.success(role);
    }

    /**
     * 新增角色
     */
    @ApiOperation("新增角色")
    @RequirePermission("system:role:add")
    @OperationLog(module = "角色管理", operation = "新增角色")
    @PostMapping
    public Result<Role> createRole(@RequestBody Role role) {
        Role createdRole = roleService.createRole(role);
        return Result.success("创建成功", createdRole);
    }

    /**
     * 更新角色
     */
    @ApiOperation("更新角色")
    @RequirePermission("system:role:edit")
    @OperationLog(module = "角色管理", operation = "更新角色")
    @PutMapping
    public Result<Role> updateRole(@RequestBody Role role) {
        Role updatedRole = roleService.updateRole(role);
        return Result.success("更新成功", updatedRole);
    }

    /**
     * 删除角色
     */
    @ApiOperation("删除角色")
    @RequirePermission("system:role:delete")
    @OperationLog(module = "角色管理", operation = "删除角色")
    @DeleteMapping("/{id}")
    public Result<Void> deleteRole(@PathVariable Long id) {
        roleService.deleteRole(id);
        return Result.success();
    }

    /**
     * 批量删除角色
     */
    @ApiOperation("批量删除角色")
    @RequirePermission("system:role:delete")
    @OperationLog(module = "角色管理", operation = "批量删除角色")
    @DeleteMapping("/batch")
    public Result<Void> batchDeleteRoles(@RequestBody List<Long> ids) {
        roleService.batchDeleteRoles(ids);
        return Result.success();
    }

    /**
     * 修改角色状态
     */
    @ApiOperation("修改角色状态")
    @RequirePermission("system:role:edit")
    @OperationLog(module = "角色管理", operation = "修改角色状态")
    @PutMapping("/status")
    public Result<Void> updateStatus(@RequestBody Map<String, Object> params) {
        Long id = Long.valueOf(params.get("id").toString());
        Integer status = (Integer) params.get("status");
        roleService.updateStatus(id, status);
        return Result.success();
    }

    /**
     * 获取角色的菜单ID列表
     */
    @ApiOperation("获取角色菜单ID")
    @RequirePermission("system:role:view")
    @GetMapping("/{id}/menuIds")
    public Result<List<Long>> getRoleMenuIds(@PathVariable Long id) {
        List<Long> menuIds = roleService.getRoleMenuIds(id);
        return Result.success(menuIds);
    }

    /**
     * 获取角色的权限ID列表
     */
    @ApiOperation("获取角色权限ID")
    @RequirePermission("system:role:view")
    @GetMapping("/{id}/permissionIds")
    public Result<List<Long>> getRolePermissionIds(@PathVariable Long id) {
        List<Long> permissionIds = roleService.getRolePermissionIds(id);
        return Result.success(permissionIds);
    }

    /**
     * 为角色分配菜单权限
     */
    @ApiOperation("分配菜单权限")
    @RequirePermission("system:role:allocation")
    @OperationLog(module = "角色管理", operation = "分配菜单权限")
    @PostMapping("/menu")
    public Result<Void> assignMenus(@RequestBody Map<String, Object> params) {
        Long roleId = Long.valueOf(params.get("roleId").toString());
        @SuppressWarnings("unchecked")
        List<Long> menuIds = (List<Long>) params.get("menuIds");
        roleService.assignMenus(roleId, menuIds);
        return Result.success();
    }

    /**
     * 为角色分配接口权限
     */
    @ApiOperation("分配接口权限")
    @RequirePermission("system:role:allocation")
    @OperationLog(module = "角色管理", operation = "分配接口权限")
    @PostMapping("/permission")
    public Result<Void> assignPermissions(@RequestBody Map<String, Object> params) {
        Long roleId = Long.valueOf(params.get("roleId").toString());
        @SuppressWarnings("unchecked")
        List<Long> permissionIds = (List<Long>) params.get("permissionIds");
        roleService.assignPermissions(roleId, permissionIds);
        return Result.success();
    }
}