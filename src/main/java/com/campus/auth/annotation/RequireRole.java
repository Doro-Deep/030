package com.campus.auth.annotation;

import java.lang.annotation.*;

/**
 * 角色校验注解
 * 用于标记需要特定角色才能访问的方法
 * 
 * <p>使用示例：</p>
 * <pre>
 * {@code
 * @RequireRole("SUPER_ADMIN")
 * @DeleteMapping("/user/{id}")
 * public Result<Void> deleteUser(@PathVariable Long id) {
 *     // 方法实现
 * }
 * }
 * </pre>
 */
@Target({ElementType.METHOD, ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface RequireRole {

    /**
     * 角色编码
     * 如: "SUPER_ADMIN", "SYSTEM_ADMIN"
     */
    String value() default "";

    /**
     * 角色编码数组
     * 当需要多个角色时使用
     */
    String[] roles() default {};

    /**
     * 逻辑关系
     * true: 需要所有角色（AND）
     * false: 只需要任意一个角色（OR）
     */
    boolean requireAll() default false;
}