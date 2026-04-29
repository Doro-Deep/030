package com.campus.auth.controller;

import com.campus.auth.annotation.OperationLog;
import com.campus.auth.common.Result;
import com.campus.auth.dto.LoginDTO;
import com.campus.auth.dto.LoginResultDTO;
import com.campus.auth.service.AuthService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import java.util.HashMap;
import java.util.Map;

/**
 * 认证控制器
 * 处理登录、登出、令牌刷新等认证相关接口
 * 
 * <p>接口列表：</p>
 * <ul>
 *     <li>POST /api/auth/login - 用户登录</li>
 *     <li>POST /api/auth/logout - 用户登出</li>
 *     <li>POST /api/auth/refresh - 刷新令牌</li>
 *     <li>GET /api/auth/captcha - 获取验证码</li>
 *     <li>GET /api/auth/info - 获取当前用户信息</li>
 * </ul>
 */
@Api(tags = "认证管理")
@RestController
@RequestMapping("/auth")
public class AuthController {

    private static final Logger logger = LoggerFactory.getLogger(AuthController.class);

    @Autowired
    private AuthService authService;

    @Value("${jwt.header}")
    private String header;

    @Value("${jwt.prefix}")
    private String prefix;

    /**
     * 用户登录
     */
    @ApiOperation("用户登录")
    @OperationLog(module = "认证管理", operation = "用户登录")
    @PostMapping("/login")
    public Result<LoginResultDTO> login(@Validated @RequestBody LoginDTO loginDTO, 
                                         HttpServletRequest request) {
        logger.info("用户登录请求: username={}", loginDTO.getUsername());
        
        LoginResultDTO result = authService.login(loginDTO, request);
        return Result.success("登录成功", result);
    }

    /**
     * 用户登出
     */
    @ApiOperation("用户登出")
    @OperationLog(module = "认证管理", operation = "用户登出")
    @PostMapping("/logout")
    public Result<Void> logout(HttpServletRequest request) {
        // 从请求头获取Token
        String token = getTokenFromRequest(request);
        
        if (token != null) {
            authService.logout(token);
        }
        
        // 清除SecurityContext
        SecurityContextHolder.clearContext();
        
        return Result.success();
    }

    /**
     * 刷新令牌
     */
    @ApiOperation("刷新令牌")
    @PostMapping("/refresh")
    public Result<Map<String, Object>> refreshToken(@RequestBody Map<String, String> params) {
        String refreshToken = params.get("refreshToken");
        
        if (refreshToken == null || refreshToken.isEmpty()) {
            return Result.error(400, "刷新令牌不能为空");
        }
        
        String newAccessToken = authService.refreshToken(refreshToken);
        
        Map<String, Object> result = new HashMap<>();
        result.put("accessToken", newAccessToken);
        
        return Result.success(result);
    }

    /**
     * 获取验证码
     * （简化实现，实际项目中应该生成图片验证码）
     */
    @ApiOperation("获取验证码")
    @GetMapping("/captcha")
    public Result<Map<String, String>> getCaptcha() {
        // 简化实现，返回固定验证码
        // 实际项目中应该：
        // 1. 生成随机验证码
        // 2. 生成图片
        // 3. 将验证码存入Redis
        // 4. 返回图片Base64和key
        
        Map<String, String> result = new HashMap<>();
        result.put("captchaKey", "captcha_" + System.currentTimeMillis());
        result.put("captchaCode", "1234");  // 简化，实际应该返回图片
        
        return Result.success(result);
    }

    /**
     * 获取当前用户信息
     */
    @ApiOperation("获取当前用户信息")
    @GetMapping("/info")
    public Result<Map<String, Object>> getCurrentUserInfo() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        
        if (authentication == null || !authentication.isAuthenticated()) {
            return Result.error(401, "用户未登录");
        }
        
        Map<String, Object> result = new HashMap<>();
        result.put("principal", authentication.getPrincipal());
        result.put("authorities", authentication.getAuthorities());
        
        return Result.success(result);
    }

    /**
     * 从请求中提取Token
     */
    private String getTokenFromRequest(HttpServletRequest request) {
        String bearerToken = request.getHeader(header);
        if (bearerToken != null && bearerToken.startsWith(prefix)) {
            return bearerToken.substring(prefix.length());
        }
        return null;
    }
}