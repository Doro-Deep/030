package com.campus.auth.annotation;

import java.lang.annotation.*;

/**
 * 权限校验注解
 * 用于标记需要特定权限才能访问的方法
 * 
 * <p>使用示例：</p>
 * <pre>
 * {@code
 * @RequirePermission("system:user:add")
 * @PostMapping("/user")
 * public Result<User> addUser(@RequestBody User user) {
 *     // 方法实现
 * }
 * }
 * </pre>
 */
@Target({ElementType.METHOD, ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface RequirePermission {

    /**
     * 权限标识
     * 如: "system:user:add", "system:role:edit"
     */
    String value() default "";

    /**
     * 权限标识数组
     * 当需要多个权限时使用
     */
    String[] permissions() default {};

    /**
     * 逻辑关系
     * true: 需要所有权限（AND）
     * false: 只需要任意一个权限（OR）
     */
    boolean requireAll() default false;
}