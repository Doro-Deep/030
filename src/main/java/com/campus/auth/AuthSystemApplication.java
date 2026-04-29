package com.campus.auth;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * 校园资源权限统一认证授权系统主启动类
 * 
 * <p>该系统实现了以下核心功能：</p>
 * <ul>
 *     <li>统一登录认证 - 基于JWT的无状态认证机制</li>
 *     <li>角色权限分配 - 基于RBAC模型的角色管理</li>
 *     <li>菜单资源管控 - 动态菜单权限控制</li>
 *     <li>接口访问权限校验 - 基于注解的接口权限控制</li>
 *     <li>登录令牌管理 - Token黑名单、过期管理</li>
 *     <li>异地登录提醒 - 检测异常登录地点</li>
 *     <li>操作行为日志留存 - 完整记录用户操作</li>
 *     <li>权限批量配置 - 支持角色权限批量分配</li>
 * </ul>
 * 
 * @author campus-auth-system
 * @version 1.0.0
 */
@SpringBootApplication
@MapperScan("com.campus.auth.mapper")
public class AuthSystemApplication {

    public static void main(String[] args) {
        SpringApplication.run(AuthSystemApplication.class, args);
        System.out.println("========================================");
        System.out.println("  校园资源权限统一认证授权系统启动成功！");
        System.out.println("  访问地址: http://localhost:8080");
        System.out.println("========================================");
    }
}