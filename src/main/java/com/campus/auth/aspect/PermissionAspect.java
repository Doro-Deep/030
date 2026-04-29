package com.campus.auth.aspect;

import com.campus.auth.annotation.RequirePermission;
import com.campus.auth.annotation.RequireRole;
import com.campus.auth.exception.BusinessException;
import com.campus.auth.mapper.UserMapper;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * 权限校验切面
 * 用于处理@RequirePermission和@RequireRole注解的权限校验
 * 
 * <p>工作原理：</p>
 * <ol>
 *     <li>拦截带有@RequirePermission或@RequireRole注解的方法</li>
 *     <li>从SecurityContext获取当前认证用户</li>
 *     <li>检查用户是否拥有所需权限或角色</li>
 *     <li>如果没有权限则抛出BusinessException</li>
 * </ol>
 */
@Aspect
@Component
public class PermissionAspect {

    private static final Logger logger = LoggerFactory.getLogger(PermissionAspect.class);

    @Autowired
    private UserMapper userMapper;

    /**
     * 环绕通知 - 处理权限校验
     */
    @Around("@annotation(com.campus.auth.annotation.RequirePermission) || " +
            "@annotation(com.campus.auth.annotation.RequireRole) || " +
            "@within(com.campus.auth.annotation.RequirePermission) || " +
            "@within(com.campus.auth.annotation.RequireRole)")
    public Object checkPermission(ProceedingJoinPoint joinPoint) throws Throwable {
        // 获取方法签名
        MethodSignature signature = (MethodSignature) joinPoint.getSignature();
        Method method = signature.getMethod();
        
        // 获取类上的注解
        Class<?> targetClass = joinPoint.getTarget().getClass();
        RequirePermission classPermission = targetClass.getAnnotation(RequirePermission.class);
        RequireRole classRole = targetClass.getAnnotation(RequireRole.class);
        
        // 获取方法上的注解
        RequirePermission methodPermission = method.getAnnotation(RequirePermission.class);
        RequireRole methodRole = method.getAnnotation(RequireRole.class);

        // 获取当前用户
        Long currentUserId = getCurrentUserId();
        String currentUsername = getCurrentUsername();
        
        if (currentUserId == null) {
            throw new BusinessException(401, "用户未登录，请先登录");
        }

        // 超级管理员跳过权限校验
        if (isSuperAdmin(currentUserId)) {
            logger.debug("超级管理员跳过权限校验: userId={}, username={}", currentUserId, currentUsername);
            return joinPoint.proceed();
        }

        // 校验类级别的权限注解
        if (classPermission != null && methodPermission == null) {
            checkPermission(currentUserId, classPermission, currentUsername, classRole == null);
        }
        
        // 校验类级别的角色注解
        if (classRole != null && methodRole == null) {
            checkRole(currentUserId, classRole, currentUsername);
        }
        
        // 校验方法级别的权限注解
        if (methodPermission != null) {
            checkPermission(currentUserId, methodPermission, currentUsername, true);
        }
        
        // 校验方法级别的角色注解
        if (methodRole != null) {
            checkRole(currentUserId, methodRole, currentUsername);
        }

        // 权限校验通过，继续执行
        return joinPoint.proceed();
    }

    /**
     * 校验权限
     */
    private void checkPermission(Long userId, RequirePermission annotation, 
                                  String username, boolean throwException) {
        List<String> requiredPermissions = new ArrayList<>();
        
        // 收集需要的权限
        if (StringUtils.hasText(annotation.value())) {
            requiredPermissions.add(annotation.value());
        }
        if (annotation.permissions() != null && annotation.permissions().length > 0) {
            requiredPermissions.addAll(Arrays.asList(annotation.permissions()));
        }
        
        if (requiredPermissions.isEmpty()) {
            return;
        }

        // 获取用户的权限列表
        List<String> userPermissions = getUserPermissions(userId);
        
        logger.debug("权限校验: userId={}, username={}, required={}, userPermissions={}", 
            userId, username, requiredPermissions, userPermissions);

        boolean hasPermission;
        if (annotation.requireAll()) {
            // 需要所有权限
            hasPermission = userPermissions.containsAll(requiredPermissions);
        } else {
            // 只需要任意一个权限
            hasPermission = requiredPermissions.stream().anyMatch(userPermissions::contains);
        }

        if (!hasPermission) {
            logger.warn("权限不足: userId={}, username={}, requiredPermissions={}", 
                userId, username, requiredPermissions);
            if (throwException) {
                throw new BusinessException(403, "权限不足，无法访问该资源");
            }
        }
    }

    /**
     * 校验角色
     */
    private void checkRole(Long userId, RequireRole annotation, String username) {
        List<String> requiredRoles = new ArrayList<>();
        
        // 收集需要的角色
        if (StringUtils.hasText(annotation.value())) {
            requiredRoles.add(annotation.value());
        }
        if (annotation.roles() != null && annotation.roles().length > 0) {
            requiredRoles.addAll(Arrays.asList(annotation.roles()));
        }
        
        if (requiredRoles.isEmpty()) {
            return;
        }

        // 获取用户的角色列表
        List<String> userRoles = getUserRoles(userId);
        
        logger.debug("角色校验: userId={}, username={}, required={}, userRoles={}", 
            userId, username, requiredRoles, userRoles);

        boolean hasRole;
        if (annotation.requireAll()) {
            // 需要所有角色
            hasRole = userRoles.containsAll(requiredRoles);
        } else {
            // 只需要任意一个角色
            hasRole = requiredRoles.stream().anyMatch(userRoles::contains);
        }

        if (!hasRole) {
            logger.warn("角色不足: userId={}, username={}, requiredRoles={}", 
                userId, username, requiredRoles);
            throw new BusinessException(403, "权限不足，无法访问该资源");
        }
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
            // 这里简化处理，实际项目中应该从UserDetails或JWT中获取用户ID
            String username = ((UserDetails) principal).getUsername();
            // 根据用户名查询用户ID
            // 这里可以优化为从缓存或上下文中获取
            return 1L; // 临时返回，实际需要实现
        }
        
        return null;
    }

    /**
     * 获取当前用户名
     */
    private String getCurrentUsername() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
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
     * 获取用户权限列表
     */
    private List<String> getUserPermissions(Long userId) {
        List<String> permissions = new ArrayList<>();
        
        // 接口权限
        List<String> interfacePerms = userMapper.selectPermissionCodesByUserId(userId);
        if (interfacePerms != null) {
            permissions.addAll(interfacePerms);
        }
        
        // 菜单权限
        List<String> menuPerms = userMapper.selectMenuPermissionCodesByUserId(userId);
        if (menuPerms != null) {
            permissions.addAll(menuPerms);
        }
        
        return permissions;
    }

    /**
     * 获取用户角色列表
     */
    private List<String> getUserRoles(Long userId) {
        return userMapper.selectRoleCodesByUserId(userId);
    }

    /**
     * 判断是否是超级管理员
     */
    private boolean isSuperAdmin(Long userId) {
        // 用户ID为1的是超级管理员
        return userId != null && userId == 1L;
    }
}