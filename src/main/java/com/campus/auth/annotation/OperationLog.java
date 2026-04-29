package com.campus.auth.annotation;

import java.lang.annotation.*;

/**
 * 操作日志注解
 * 用于标记需要记录操作日志的方法
 * 
 * <p>使用示例：</p>
 * <pre>
 * {@code
 * @OperationLog(module = "用户管理", operation = "新增用户")
 * @PostMapping("/user")
 * public Result<User> addUser(@RequestBody User user) {
 *     // 方法实现
 * }
 * }
 * </pre>
 */
@Target({ElementType.METHOD})
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface OperationLog {

    /**
     * 操作模块
     */
    String module() default "";

    /**
     * 操作类型
     */
    String operation() default "";

    /**
     * 是否保存请求参数
     */
    boolean saveRequestParams() default true;

    /**
     * 是否保存响应结果
     */
    boolean saveResponseResult() default true;
}