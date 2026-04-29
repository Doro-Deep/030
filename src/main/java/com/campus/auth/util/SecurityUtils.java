package com.campus.auth.util;

import com.campus.auth.entity.User;
import com.campus.auth.mapper.UserMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Component;

import javax.annotation.PostConstruct;

/**
 * 安全工具类
 * 用于获取当前登录用户信息
 */
@Component
public class SecurityUtils {

    @Autowired
    private UserMapper userMapper;

    private static UserMapper staticUserMapper;

    @PostConstruct
    public void init() {
        staticUserMapper = this.userMapper;
    }

    /**
     * 获取当前认证对象
     */
    public static Authentication getAuthentication() {
        return SecurityContextHolder.getContext().getAuthentication();
    }

    /**
     * 获取当前用户名
     */
    public static String getCurrentUsername() {
        Authentication authentication = getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            return null;
        }

        Object principal = authentication.getPrincipal();
        if (principal instanceof UserDetails) {
            return ((UserDetails) principal).getUsername();
        } else if (principal instanceof String) {
            return (String) principal;
        }

        return null;
    }

    /**
     * 获取当前用户ID
     */
    public static Long getCurrentUserId() {
        String username = getCurrentUsername();
        if (username == null || staticUserMapper == null) {
            return null;
        }

        User user = staticUserMapper.selectByUsername(username);
        return user != null ? user.getId() : null;
    }

    /**
     * 获取当前用户实体
     */
    public static User getCurrentUser() {
        String username = getCurrentUsername();
        if (username == null || staticUserMapper == null) {
            return null;
        }

        return staticUserMapper.selectByUsername(username);
    }

    /**
     * 判断当前用户是否是超级管理员
     * 超级管理员拥有所有权限
     */
    public static boolean isSuperAdmin() {
        Long userId = getCurrentUserId();
        // 用户ID为1的是超级管理员
        return userId != null && userId == 1L;
    }

    /**
     * 判断当前用户是否已登录
     */
    public static boolean isAuthenticated() {
        Authentication authentication = getAuthentication();
        return authentication != null && authentication.isAuthenticated() 
            && !"anonymousUser".equals(authentication.getPrincipal());
    }
}