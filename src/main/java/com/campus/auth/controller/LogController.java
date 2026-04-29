package com.campus.auth.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campus.auth.annotation.OperationLog;
import com.campus.auth.annotation.RequirePermission;
import com.campus.auth.common.PageResult;
import com.campus.auth.common.Result;
import com.campus.auth.entity.LoginRecord;
import com.campus.auth.entity.OperationLog;
import com.campus.auth.mapper.LoginRecordMapper;
import com.campus.auth.mapper.OperationLogMapper;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 日志控制器
 * 处理操作日志、登录日志的查询和管理
 * 
 * <p>接口列表：</p>
 * <ul>
 *     <li>GET /api/log/operation/list - 分页查询操作日志</li>
 *     <li>GET /api/log/operation/{id} - 根据ID查询操作日志详情</li>
 *     <li>DELETE /api/log/operation/clear - 清空操作日志</li>
 *     <li>GET /api/log/login/list - 分页查询登录日志</li>
 *     <li>GET /api/log/remote/list - 分页查询异地登录记录</li>
 *     <li>PUT /api/log/remote/read/{id} - 标记异地登录提醒已读</li>
 * </ul>
 */
@Api(tags = "日志管理")
@RestController
@RequestMapping("/log")
public class LogController {

    @Autowired
    private OperationLogMapper operationLogMapper;

    @Autowired
    private LoginRecordMapper loginRecordMapper;

    /**
     * 分页查询操作日志
     */
    @ApiOperation("分页查询操作日志")
    @RequirePermission("log:operation:list")
    @OperationLog(module = "日志管理", operation = "查询操作日志")
    @GetMapping("/operation/list")
    public Result<PageResult<OperationLog>> getOperationLogList(
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize,
            @RequestParam(required = false) String module,
            @RequestParam(required = false) String operation,
            @RequestParam(required = false) Integer status,
            @RequestParam(required = false) String username) {
        
        Page<OperationLog> page = new Page<>(pageNum, pageSize);
        
        LambdaQueryWrapper<OperationLog> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(module != null && !module.isEmpty(), OperationLog::getModule, module);
        wrapper.like(operation != null && !operation.isEmpty(), OperationLog::getOperation, operation);
        wrapper.eq(status != null, OperationLog::getStatus, status);
        wrapper.like(username != null && !username.isEmpty(), OperationLog::getUsername, username);
        wrapper.orderByDesc(OperationLog::getCreateTime);
        
        Page<OperationLog> result = operationLogMapper.selectPage(page, wrapper);
        
        return Result.success(PageResult.fromPage(result));
    }

    /**
     * 根据ID查询操作日志详情
     */
    @ApiOperation("根据ID查询操作日志详情")
    @RequirePermission("log:operation:get")
    @GetMapping("/operation/{id}")
    public Result<OperationLog> getOperationLogById(@PathVariable Long id) {
        OperationLog log = operationLogMapper.selectById(id);
        if (log == null) {
            return Result.error(404, "日志不存在");
        }
        return Result.success(log);
    }

    /**
     * 清空操作日志
     */
    @ApiOperation("清空操作日志")
    @RequirePermission("log:operation:clear")
    @OperationLog(module = "日志管理", operation = "清空操作日志")
    @DeleteMapping("/operation/clear")
    @Transactional(rollbackFor = Exception.class)
    public Result<Void> clearOperationLog() {
        operationLogMapper.clearAll();
        return Result.success();
    }

    /**
     * 分页查询登录日志
     */
    @ApiOperation("分页查询登录日志")
    @RequirePermission("log:login:list")
    @OperationLog(module = "日志管理", operation = "查询登录日志")
    @GetMapping("/login/list")
    public Result<PageResult<LoginRecord>> getLoginLogList(
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize,
            @RequestParam(required = false) String username,
            @RequestParam(required = false) Integer isActive,
            @RequestParam(required = false) String loginIp) {
        
        Page<LoginRecord> page = new Page<>(pageNum, pageSize);
        
        LambdaQueryWrapper<LoginRecord> wrapper = new LambdaQueryWrapper<>();
        wrapper.like(username != null && !username.isEmpty(), LoginRecord::getUsername, username);
        wrapper.eq(isActive != null, LoginRecord::getIsActive, isActive);
        wrapper.like(loginIp != null && !loginIp.isEmpty(), LoginRecord::getLoginIp, loginIp);
        wrapper.orderByDesc(LoginRecord::getLoginTime);
        
        Page<LoginRecord> result = loginRecordMapper.selectPage(page, wrapper);
        
        return Result.success(PageResult.fromPage(result));
    }

    /**
     * 分页查询异地登录记录
     */
    @ApiOperation("分页查询异地登录记录")
    @RequirePermission("log:remote:list")
    @OperationLog(module = "日志管理", operation = "查询异地登录记录")
    @GetMapping("/remote/list")
    public Result<PageResult<LoginRecord>> getRemoteLoginList(
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize,
            @RequestParam(required = false) String username,
            @RequestParam(required = false) Integer hasReminded) {
        
        Page<LoginRecord> page = new Page<>(pageNum, pageSize);
        
        LambdaQueryWrapper<LoginRecord> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(LoginRecord::getIsRemoteLogin, 1);
        wrapper.like(username != null && !username.isEmpty(), LoginRecord::getUsername, username);
        wrapper.eq(hasReminded != null, LoginRecord::getHasReminded, hasReminded);
        wrapper.orderByDesc(LoginRecord::getLoginTime);
        
        Page<LoginRecord> result = loginRecordMapper.selectPage(page, wrapper);
        
        return Result.success(PageResult.fromPage(result));
    }

    /**
     * 标记异地登录提醒已读
     */
    @ApiOperation("标记异地登录提醒已读")
    @RequirePermission("log:remote:read")
    @OperationLog(module = "日志管理", operation = "标记异地登录提醒已读")
    @PutMapping("/remote/read/{id}")
    public Result<Void> markRemoteLoginAsRead(@PathVariable Long id) {
        LoginRecord record = loginRecordMapper.selectById(id);
        if (record == null) {
            return Result.error(404, "记录不存在");
        }
        
        record.setHasReminded(1);
        loginRecordMapper.updateById(record);
        
        return Result.success();
    }
}