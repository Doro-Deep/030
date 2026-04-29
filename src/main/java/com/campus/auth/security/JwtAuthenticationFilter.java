package com.campus.auth.security;

import com.campus.auth.util.IpUtil;
import com.campus.auth.util.JwtUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import javax.servlet.FilterChain;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

/**
 * JWT认证过滤器
 * 用于从请求中解析JWT令牌并进行认证
 * 
 * <p>工作流程：</p>
 * <ol>
 *     <li>从请求头中提取JWT令牌</li>
 *     <li>验证令牌是否在黑名单中</li>
 *     <li>解析令牌获取用户名</li>
 *     <li>加载用户详情并设置到SecurityContext</li>
 * </ol>
 */
@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private static final Logger logger = LoggerFactory.getLogger(JwtAuthenticationFilter.class);

    @Autowired
    private JwtUtil jwtUtil;

    @Autowired
    private CustomUserDetailsService userDetailsService;

    @Autowired
    private RedisTemplate<String, Object> redisTemplate;

    @Value("${jwt.header}")
    private String header;

    @Value("${jwt.prefix}")
    private String prefix;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        
        // 1. 从请求头获取JWT令牌
        String jwt = getJwtFromRequest(request);
        
        // 记录请求信息
        String requestUri = request.getRequestURI();
        String requestMethod = request.getMethod();
        String clientIp = IpUtil.getIpAddr(request);

        // 2. 验证令牌
        if (StringUtils.hasText(jwt)) {
            try {
                // 检查令牌是否在黑名单中
                if (isTokenBlacklisted(jwt)) {
                    logger.warn("令牌已被拉黑: {} - IP: {}, URI: {}", jwt.substring(0, Math.min(20, jwt.length())), clientIp, requestUri);
                    response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                    response.setContentType("application/json;charset=UTF-8");
                    response.getWriter().write("{\"code\":401,\"message\":\"令牌已失效，请重新登录\"}");
                    return;
                }

                // 从令牌中获取用户名
                String username = jwtUtil.getUsernameFromToken(jwt);
                
                if (StringUtils.hasText(username) && SecurityContextHolder.getContext().getAuthentication() == null) {
                    // 加载用户详情
                    UserDetails userDetails = userDetailsService.loadUserByUsername(username);
                    
                    // 验证令牌是否有效
                    if (jwtUtil.validateToken(jwt, username)) {
                        // 创建认证对象
                        UsernamePasswordAuthenticationToken authentication = 
                            new UsernamePasswordAuthenticationToken(userDetails, null, userDetails.getAuthorities());
                        authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                        
                        // 设置到SecurityContext
                        SecurityContextHolder.getContext().setAuthentication(authentication);
                        
                        logger.debug("用户 {} 认证成功 - IP: {}, URI: {}", username, clientIp, requestUri);
                    }
                }
            } catch (Exception e) {
                logger.error("JWT认证失败: {} - IP: {}, URI: {}", e.getMessage(), clientIp, requestUri);
                // 不抛出异常，让后续的过滤器处理未认证的请求
            }
        }

        // 继续过滤器链
        filterChain.doFilter(request, response);
    }

    /**
     * 从请求中提取JWT令牌
     */
    private String getJwtFromRequest(HttpServletRequest request) {
        String bearerToken = request.getHeader(header);
        if (StringUtils.hasText(bearerToken) && bearerToken.startsWith(prefix)) {
            return bearerToken.substring(prefix.length());
        }
        return null;
    }

    /**
     * 检查令牌是否在黑名单中
     */
    private boolean isTokenBlacklisted(String token) {
        // 先检查Redis缓存
        String redisKey = "token:blacklist:" + token.hashCode();
        Boolean exists = redisTemplate.hasKey(redisKey);
        if (Boolean.TRUE.equals(exists)) {
            return true;
        }
        
        // Redis中没有，返回false（黑名单同步机制会定期从数据库同步到Redis）
        return false;
    }
}