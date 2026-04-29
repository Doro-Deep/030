package com.campus.auth.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campus.auth.annotation.OperationLog;
import com.campus.auth.annotation.RequirePermission;
import com.campus.auth.common.PageResult;
import com.campus.auth.common.Result;
import com.campus.auth.entity.LoginRecord;
import com.campus.auth.entity.User;
import com.campus.auth.mapper.LoginRecordMapper;
import com.campus.auth.mapper.UserMapper;
import com.campus.auth.service.UserService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * 个人中心控制器
 * 处理用户个人信息、密码修改、登录记录等接口
 * 
 * <p>接口列表：</p>
 * <ul>
 *     <li>GET /api/profile/info - 获取个人信息</li>
 *     <li>PUT /api/profile/info - 修改个人信息</li>
 *     <li>PUT /api/profile/password - 修改密码</li>
 *     <li>GET /api/profile/login/list - 获取登录记录</li>
 * </ul>
 */
@Api(tags = "个人中心")
@RestController
@RequestMapping("/profile")
public class ProfileController {

    @Autowired
    private UserService userService;

    @Autowired
    private UserMapper userMapper;

    @Autowired
    private LoginRecordMapper loginRecordMapper;

    @Autowired
    private PasswordEncoder passwordEncoder;

    /**
     * 获取当前用户信息
     */
    @ApiOperation("获取个人信息")
    @RequirePermission("profile:info:view")
    @GetMapping("/info")
    public Result<User> getProfileInfo() {
        Long userId = getCurrentUserId();
        if (userId == null) {
            return Result.error(401, "用户未登录");
        }
        
        User user = userService.getUserById(userId);
        // 清除密码
        user.setPassword(null);
        return Result.success(user);
    }

    /**
     * 修改当前用户信息
     */
    @ApiOperation("修改个人信息")
    @RequirePermission("profile:info:edit")
    @OperationLog(module = "个人中心", operation = "修改个人信息")
    @PutMapping("/info")
    public Result<User> updateProfileInfo(@RequestBody User user) {
        Long userId = getCurrentUserId();
        if (userId == null) {
            return Result.error(401, "用户未登录");
        }
        
        User updatedUser = userService.updateCurrentUserInfo(userId, user);
        updatedUser.setPassword(null);
        return Result.success("修改成功", updatedUser);
    }

    /**
     * 修改密码
     */
    @ApiOperation("修改密码")
    @RequirePermission("profile:password:edit")
    @OperationLog(module = "个人中心", operation = "修改密码")
    @PutMapping("/password")
    public Result<Void> updatePassword(@RequestBody Map<String, String> params) {
        Long userId = getCurrentUserId();
        if (userId == null) {
            return Result.error(401, "用户未登录");
        }
        
        String oldPassword = params.get("oldPassword");
        String newPassword = params.get("newPassword");
        
        if (oldPassword == null || oldPassword.isEmpty()) {
            return Result.error(400, "原密码不能为空");
        }
        if (newPassword == null || newPassword.isEmpty()) {
            return Result.error(400, "新密码不能为空");
        }
        
        userService.updateCurrentUserPassword(userId, oldPassword, newPassword);
        
        return Result.success();
    }

    /**
     * 获取当前用户的登录记录
     */
    @ApiOperation("获取登录记录")
    @RequirePermission("profile:login:view")
    @OperationLog(module = "个人中心", operation = "获取登录记录")
    @GetMapping("/login/list")
    public Result<PageResult<LoginRecord>> getLoginRecordList(
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize) {
        
        Long userId = getCurrentUserId();
        if (userId == null) {
            return Result.error(401, "用户未登录");
        }
        
        Page<LoginRecord> page = new Page<>(pageNum, pageSize);
        
        LambdaQueryWrapper<LoginRecord> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(LoginRecord::getUserId, userId);
        wrapper.orderByDesc(LoginRecord::getLoginTime);
        
        Page<LoginRecord> result = loginRecordMapper.selectPage(page, wrapper);
        
        return Result.success(PageResult.fromPage(result));
    }

    /**
     * 获取当前用户ID
     */
    private Long getCurrentUserId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            return null;
        }
        
        Object principal = authentication.getPrincipal();
        if (principal instanceof UserDetails) {
            String username = ((UserDetails) principal).getUsername();
            // 根据用户名查询用户ID
            User user = userMapper.selectByUsername(username);
            return user != null ? user.getId() : null;
        }
        
        return null;
    }
}