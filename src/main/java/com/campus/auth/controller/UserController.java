package com.campus.auth.controller;

import com.campus.auth.annotation.OperationLog;
import com.campus.auth.annotation.RequirePermission;
import com.campus.auth.common.PageResult;
import com.campus.auth.common.Result;
import com.campus.auth.dto.UserBatchDeleteDTO;
import com.campus.auth.dto.UserCreateDTO;
import com.campus.auth.dto.UserResetPasswordDTO;
import com.campus.auth.dto.UserStatusDTO;
import com.campus.auth.dto.UserUpdateDTO;
import com.campus.auth.entity.Role;
import com.campus.auth.entity.User;
import com.campus.auth.exception.BusinessException;
import com.campus.auth.service.UserService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import io.swagger.annotations.ApiParam;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 用户控制器
 * 处理用户的增删改查、角色分配等接口
 * 
 * <p>接口规范说明：</p>
 * <ul>
 *     <li>所有写操作（新增、更新、删除）都使用DTO接收参数，避免Map类型转换问题</li>
 *     <li>批量删除使用POST请求，避免DELETE请求带body的兼容性问题</li>
 *     <li>所有参数使用@Validated进行校验，在Controller层拦截非法参数</li>
 *     <li>Service层进行权限校验，防止越权操作</li>
 * </ul>
 * 
 * <p>接口列表：</p>
 * <ul>
 *     <li>GET /api/system/user/list - 分页查询用户列表</li>
 *     <li>GET /api/system/user/{id} - 根据ID查询用户详情</li>
 *     <li>POST /api/system/user - 新增用户（DTO）</li>
 *     <li>PUT /api/system/user - 更新用户（DTO）</li>
 *     <li>DELETE /api/system/user/{id} - 删除用户</li>
 *     <li>POST /api/system/user/batch/delete - 批量删除用户（POST兼容）</li>
 *     <li>PUT /api/system/user/resetpwd - 重置用户密码（DTO，权限校验）</li>
 *     <li>PUT /api/system/user/status - 修改用户状态（DTO，安全转换）</li>
 *     <li>GET /api/system/user/{id}/roles - 获取用户角色</li>
 *     <li>POST /api/system/user/{id}/roles - 分配用户角色</li>
 * </ul>
 */
@Api(tags = "用户管理")
@RestController
@RequestMapping("/system/user")
public class UserController {

    private static final Logger logger = LoggerFactory.getLogger(UserController.class);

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
     * 
     * <p>改进说明：</p>
     * <ul>
     *     <li>使用UserCreateDTO替代Map，避免类型转换问题</li>
     *     <li>使用@Validated进行参数校验，在Controller层拦截非法参数</li>
     *     <li>Service层进行角色分配权限校验</li>
     * </ul>
     */
    @ApiOperation("新增用户")
    @RequirePermission("system:user:add")
    @OperationLog(module = "用户管理", operation = "新增用户")
    @PostMapping
    public Result<User> createUser(@Validated @RequestBody UserCreateDTO dto) {
        logger.info("收到新增用户请求: username={}", dto.getUsername());
        
        User createdUser = userService.createUser(dto);
        // 清除密码后返回
        createdUser.setPassword(null);
        return Result.success("创建成功", createdUser);
    }

    /**
     * 更新用户
     * 
     * <p>改进说明：</p>
     * <ul>
     *     <li>使用UserUpdateDTO替代Map，避免类型转换问题</li>
     *     <li>使用@Validated进行参数校验</li>
     *     <li>Service层进行操作权限校验</li>
     * </ul>
     */
    @ApiOperation("更新用户")
    @RequirePermission("system:user:edit")
    @OperationLog(module = "用户管理", operation = "更新用户")
    @PutMapping
    public Result<User> updateUser(@Validated @RequestBody UserUpdateDTO dto) {
        logger.info("收到更新用户请求: userId={}", dto.getId());
        
        User updatedUser = userService.updateUser(dto);
        // 清除密码后返回
        updatedUser.setPassword(null);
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
     * 
     * <p>改进说明：</p>
     * <ul>
     *     <li>使用POST请求替代DELETE请求，解决很多服务器不支持DELETE请求带body的问题</li>
     *     <li>使用UserBatchDeleteDTO接收参数，添加参数校验</li>
     *     <li>Service层对每个用户进行权限校验</li>
     * </ul>
     */
    @ApiOperation("批量删除用户")
    @RequirePermission("system:user:delete")
    @OperationLog(module = "用户管理", operation = "批量删除用户")
    @PostMapping("/batch/delete")
    public Result<Void> batchDeleteUsers(@Validated @RequestBody UserBatchDeleteDTO dto) {
        logger.info("收到批量删除用户请求: ids={}", dto.getIds());
        
        userService.batchDeleteUsers(dto.getIds());
        return Result.success();
    }

    /**
     * 重置用户密码
     * 
     * <p>改进说明：</p>
     * <ul>
     *     <li>使用UserResetPasswordDTO替代路径参数，更安全</li>
     *     <li>Service层添加权限校验，防止越权操作</li>
     *     <li>权限规则：只能重置级别低于自己的用户的密码</li>
     * </ul>
     */
    @ApiOperation("重置用户密码")
    @RequirePermission("system:user:resetpwd")
    @OperationLog(module = "用户管理", operation = "重置用户密码")
    @PutMapping("/resetpwd")
    public Result<Void> resetPassword(@Validated @RequestBody UserResetPasswordDTO dto) {
        logger.info("收到重置用户密码请求: userId={}", dto.getId());
        
        userService.resetPassword(dto);
        return Result.success();
    }

    /**
     * 修改用户状态
     * 
     * <p>改进说明：</p>
     * <ul>
     *     <li>使用UserStatusDTO替代Map，避免强转Integer的问题</li>
     *     <li>使用@Validated + @Min/@Max进行参数校验</li>
     *     <li>Service层进行权限校验，防止越权操作</li>
     * </ul>
     */
    @ApiOperation("修改用户状态")
    @RequirePermission("system:user:edit")
    @OperationLog(module = "用户管理", operation = "修改用户状态")
    @PutMapping("/status")
    public Result<Void> updateStatus(@Validated @RequestBody UserStatusDTO dto) {
        logger.info("收到修改用户状态请求: userId={}, status={}", dto.getId(), dto.getStatus());
        
        userService.updateStatus(dto.getId(), dto.getStatus());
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
     * 
     * <p>权限说明：</p>
     * <ul>
     *     <li>Service层会校验当前用户是否有权限分配指定的角色</li>
     *     <li>只能分配级别低于自己的角色</li>
     * </ul>
     */
    @ApiOperation("分配用户角色")
    @RequirePermission("system:user:edit")
    @OperationLog(module = "用户管理", operation = "分配用户角色")
    @PostMapping("/{id}/roles")
    public Result<Void> assignRoles(@PathVariable Long id, @RequestBody List<Long> roleIds) {
        if (roleIds == null || roleIds.isEmpty()) {
            throw new BusinessException(400, "角色ID列表不能为空");
        }
        
        userService.assignRoles(id, roleIds);
        return Result.success();
    }
}