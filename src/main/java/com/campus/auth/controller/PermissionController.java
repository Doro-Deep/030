package com.campus.auth.controller;

import com.campus.auth.annotation.OperationLog;
import com.campus.auth.annotation.RequirePermission;
import com.campus.auth.common.PageResult;
import com.campus.auth.common.Result;
import com.campus.auth.entity.Permission;
import com.campus.auth.service.PermissionService;
import com.campus.auth.service.RoleService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 权限控制器
 * 处理权限的增删改查、批量配置等接口
 * 
 * <p>接口列表：</p>
 * <ul>
 *     <li>GET /api/permission/list - 分页查询权限列表</li>
 *     <li>GET /api/permission/all - 查询所有权限</li>
 *     <li>GET /api/permission/{id} - 根据ID查询权限详情</li>
 *     <li>POST /api/permission - 新增权限</li>
 *     <li>PUT /api/permission - 更新权限</li>
 *     <li>DELETE /api/permission/{id} - 删除权限</li>
 *     <li>DELETE /api/permission/batch - 批量删除权限</li>
 *     <li>PUT /api/permission/status - 修改权限状态</li>
 *     <li>POST /api/permission/batch/config - 批量配置角色权限</li>
 *     <li>POST /api/permission/batch/import - 批量导入权限</li>
 * </ul>
 */
@Api(tags = "权限管理")
@RestController
@RequestMapping("/permission")
public class PermissionController {

    @Autowired
    private PermissionService permissionService;

    @Autowired
    private RoleService roleService;

    /**
     * 分页查询权限列表
     */
    @ApiOperation("分页查询权限列表")
    @RequirePermission("permission:list")
    @OperationLog(module = "权限管理", operation = "查询权限列表")
    @GetMapping("/list")
    public Result<PageResult<Permission>> getPermissionList(
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize,
            @RequestParam(required = false) String permissionName,
            @RequestParam(required = false) String permissionCode,
            @RequestParam(required = false) Integer resourceType,
            @RequestParam(required = false) Integer status) {
        
        PageResult<Permission> result = permissionService.getPermissionPage(
            pageNum, pageSize, permissionName, permissionCode, resourceType, status);
        return Result.success(result);
    }

    /**
     * 查询所有权限
     */
    @ApiOperation("查询所有权限")
    @RequirePermission("permission:list")
    @GetMapping("/all")
    public Result<List<Permission>> getAllPermissions() {
        List<Permission> permissions = permissionService.getAllPermissions();
        return Result.success(permissions);
    }

    /**
     * 查询公开权限
     */
    @ApiOperation("查询公开权限")
    @GetMapping("/public")
    public Result<List<Permission>> getPublicPermissions() {
        List<Permission> permissions = permissionService.getPublicPermissions();
        return Result.success(permissions);
    }

    /**
     * 根据ID查询权限详情
     */
    @ApiOperation("根据ID查询权限详情")
    @RequirePermission("permission:get")
    @GetMapping("/{id}")
    public Result<Permission> getPermissionById(@PathVariable Long id) {
        Permission permission = permissionService.getPermissionById(id);
        return Result.success(permission);
    }

    /**
     * 新增权限
     */
    @ApiOperation("新增权限")
    @RequirePermission("permission:add")
    @OperationLog(module = "权限管理", operation = "新增权限")
    @PostMapping
    public Result<Permission> createPermission(@RequestBody Permission permission) {
        Permission createdPermission = permissionService.createPermission(permission);
        return Result.success("创建成功", createdPermission);
    }

    /**
     * 更新权限
     */
    @ApiOperation("更新权限")
    @RequirePermission("permission:edit")
    @OperationLog(module = "权限管理", operation = "更新权限")
    @PutMapping
    public Result<Permission> updatePermission(@RequestBody Permission permission) {
        Permission updatedPermission = permissionService.updatePermission(permission);
        return Result.success("更新成功", updatedPermission);
    }

    /**
     * 删除权限
     */
    @ApiOperation("删除权限")
    @RequirePermission("permission:delete")
    @OperationLog(module = "权限管理", operation = "删除权限")
    @DeleteMapping("/{id}")
    public Result<Void> deletePermission(@PathVariable Long id) {
        permissionService.deletePermission(id);
        return Result.success();
    }

    /**
     * 批量删除权限
     */
    @ApiOperation("批量删除权限")
    @RequirePermission("permission:delete")
    @OperationLog(module = "权限管理", operation = "批量删除权限")
    @DeleteMapping("/batch")
    public Result<Void> batchDeletePermissions(@RequestBody List<Long> ids) {
        permissionService.batchDeletePermissions(ids);
        return Result.success();
    }

    /**
     * 修改权限状态
     */
    @ApiOperation("修改权限状态")
    @RequirePermission("permission:edit")
    @OperationLog(module = "权限管理", operation = "修改权限状态")
    @PutMapping("/status")
    public Result<Void> updateStatus(@RequestBody Map<String, Object> params) {
        Long id = Long.valueOf(params.get("id").toString());
        Integer status = (Integer) params.get("status");
        permissionService.updateStatus(id, status);
        return Result.success();
    }

    /**
     * 批量配置角色权限
     * 支持为多个角色批量分配相同的权限
     */
    @ApiOperation("批量配置角色权限")
    @RequirePermission("permission:batch:config")
    @OperationLog(module = "权限管理", operation = "批量配置角色权限")
    @PostMapping("/batch/config")
    public Result<Void> batchAssignPermissions(@RequestBody Map<String, Object> params) {
        @SuppressWarnings("unchecked")
        List<Long> roleIds = (List<Long>) params.get("roleIds");
        @SuppressWarnings("unchecked")
        List<Long> menuIds = (List<Long>) params.get("menuIds");
        @SuppressWarnings("unchecked")
        List<Long> permissionIds = (List<Long>) params.get("permissionIds");
        
        roleService.batchAssignPermissions(roleIds, menuIds, permissionIds);
        return Result.success();
    }

    /**
     * 批量导入权限
     */
    @ApiOperation("批量导入权限")
    @RequirePermission("permission:batch:import")
    @OperationLog(module = "权限管理", operation = "批量导入权限")
    @PostMapping("/batch/import")
    public Result<Void> batchImportPermissions(@RequestBody List<Permission> permissions) {
        permissionService.batchImportPermissions(permissions);
        return Result.success();
    }
}