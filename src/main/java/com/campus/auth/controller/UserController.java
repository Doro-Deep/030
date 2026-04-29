package com.campus.auth.controller;

import com.campus.auth.annotation.OperationLog;
import com.campus.auth.annotation.RequirePermission;
import com.campus.auth.common.PageResult;
import com.campus.auth.common.Result;
import com.campus.auth.entity.Role;
import com.campus.auth.entity.User;
import com.campus.auth.service.UserService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import io.swagger.annotations.ApiParam;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 用户控制器
 * 处理用户的增删改查、角色分配等接口
 * 
 * <p>接口列表：</p>
 * <ul>
 *     <li>GET /api/system/user/list - 分页查询用户列表</li>
 *     <li>GET /api/system/user/{id} - 根据ID查询用户详情</li>
 *     <li>POST /api/system/user - 新增用户</li>
 *     <li>PUT /api/system/user - 更新用户</li>
 *     <li>DELETE /api/system/user/{id} - 删除用户</li>
 *     <li>DELETE /api/system/user/batch - 批量删除用户</li>
 *     <li>PUT /api/system/user/resetpwd/{id} - 重置用户密码</li>
 *     <li>PUT /api/system/user/status - 修改用户状态</li>
 *     <li>GET /api/system/user/{id}/roles - 获取用户角色</li>
 *     <li>POST /api/system/user/{id}/roles - 分配用户角色</li>
 * </ul>
 */
@Api(tags = "用户管理")
@RestController
@RequestMapping("/system/user")
public class UserController {

    @Autowired
    private UserService userService;

    /**
     * 分页查询用户列表
     */
    @ApiOperation("分页查询用户列表")
    @RequirePermission("system:user:list")
    @OperationLog(module = "用户管理", operation = "查询用户列表")
    @GetMapping("/list")
    public Result<PageResult<User>> getUserList(
            @ApiParam("页码") @RequestParam(defaultValue = "1") Integer pageNum,
            @ApiParam("每页大小") @RequestParam(defaultValue = "10") Integer pageSize,
            @ApiParam("用户名") @RequestParam(required = false) String username,
            @ApiParam("真实姓名") @RequestParam(required = false) String realName,
            @ApiParam("状态") @RequestParam(required = false) Integer status,
            @ApiParam("部门ID") @RequestParam(required = false) Long deptId) {
        
        PageResult<User> result = userService.getUserPage(pageNum, pageSize, username, realName, status, deptId);
        return Result.success(result);
    }

    /**
     * 根据ID查询用户详情
     */
    @ApiOperation("根据ID查询用户详情")
    @RequirePermission("system:user:get")
    @GetMapping("/{id}")
    public Result<User> getUserById(@PathVariable Long id) {
        User user = userService.getUserById(id);
        return Result.success(user);
    }

    /**
     * 新增用户
     */
    @ApiOperation("新增用户")
    @RequirePermission("system:user:add")
    @OperationLog(module = "用户管理", operation = "新增用户")
    @PostMapping
    public Result<User> createUser(@RequestBody Map<String, Object> params) {
        User user = new User();
        user.setUsername((String) params.get("username"));
        user.setPassword((String) params.get("password"));
        user.setRealName((String) params.get("realName"));
        user.setNickname((String) params.get("nickname"));
        user.setEmail((String) params.get("email"));
        user.setPhone((String) params.get("phone"));
        user.setGender(params.get("gender") != null ? (Integer) params.get("gender") : 0);
        user.setStatus(params.get("status") != null ? (Integer) params.get("status") : 1);
        
        @SuppressWarnings("unchecked")
        List<Long> roleIds = (List<Long>) params.get("roleIds");
        
        User createdUser = userService.createUser(user, roleIds);
        return Result.success("创建成功", createdUser);
    }

    /**
     * 更新用户
     */
    @ApiOperation("更新用户")
    @RequirePermission("system:user:edit")
    @OperationLog(module = "用户管理", operation = "更新用户")
    @PutMapping
    public Result<User> updateUser(@RequestBody Map<String, Object> params) {
        User user = new User();
        user.setId(Long.valueOf(params.get("id").toString()));
        user.setRealName((String) params.get("realName"));
        user.setNickname((String) params.get("nickname"));
        user.setEmail((String) params.get("email"));
        user.setPhone((String) params.get("phone"));
        user.setGender(params.get("gender") != null ? (Integer) params.get("gender") : 0);
        
        @SuppressWarnings("unchecked")
        List<Long> roleIds = (List<Long>) params.get("roleIds");
        
        User updatedUser = userService.updateUser(user, roleIds);
        return Result.success("更新成功", updatedUser);
    }

    /**
     * 删除用户
     */
    @ApiOperation("删除用户")
    @RequirePermission("system:user:delete")
    @OperationLog(module = "用户管理", operation = "删除用户")
    @DeleteMapping("/{id}")
    public Result<Void> deleteUser(@PathVariable Long id) {
        userService.deleteUser(id);
        return Result.success();
    }

    /**
     * 批量删除用户
     */
    @ApiOperation("批量删除用户")
    @RequirePermission("system:user:delete")
    @OperationLog(module = "用户管理", operation = "批量删除用户")
    @DeleteMapping("/batch")
    public Result<Void> batchDeleteUsers(@RequestBody List<Long> ids) {
        userService.batchDeleteUsers(ids);
        return Result.success();
    }

    /**
     * 重置用户密码
     */
    @ApiOperation("重置用户密码")
    @RequirePermission("system:user:resetpwd")
    @OperationLog(module = "用户管理", operation = "重置用户密码")
    @PutMapping("/resetpwd/{id}")
    public Result<Void> resetPassword(@PathVariable Long id) {
        userService.resetPassword(id);
        return Result.success();
    }

    /**
     * 修改用户状态
     */
    @ApiOperation("修改用户状态")
    @RequirePermission("system:user:edit")
    @OperationLog(module = "用户管理", operation = "修改用户状态")
    @PutMapping("/status")
    public Result<Void> updateStatus(@RequestBody Map<String, Object> params) {
        Long id = Long.valueOf(params.get("id").toString());
        Integer status = (Integer) params.get("status");
        userService.updateStatus(id, status);
        return Result.success();
    }

    /**
     * 获取用户的角色列表
     */
    @ApiOperation("获取用户角色")
    @RequirePermission("system:user:view")
    @GetMapping("/{id}/roles")
    public Result<List<Role>> getUserRoles(@PathVariable Long id) {
        List<Role> roles = userService.getUserRoles(id);
        return Result.success(roles);
    }

    /**
     * 为用户分配角色
     */
    @ApiOperation("分配用户角色")
    @RequirePermission("system:user:edit")
    @OperationLog(module = "用户管理", operation = "分配用户角色")
    @PostMapping("/{id}/roles")
    public Result<Void> assignRoles(@PathVariable Long id, @RequestBody List<Long> roleIds) {
        userService.assignRoles(id, roleIds);
        return Result.success();
    }
}