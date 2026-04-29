package com.campus.auth.dto;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 登录结果DTO
 */
@Data
public class LoginResultDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 用户ID
     */
    private Long userId;

    /**
     * 用户名
     */
    private String username;

    /**
     * 真实姓名
     */
    private String realName;

    /**
     * 昵称
     */
    private String nickname;

    /**
     * 头像
     */
    private String avatar;

    /**
     * 访问令牌
     */
    private String accessToken;

    /**
     * 刷新令牌
     */
    private String refreshToken;

    /**
     * 令牌过期时间（毫秒）
     */
    private Long expiresIn;

    /**
     * 登录时间
     */
    private LocalDateTime loginTime;

    /**
     * 登录IP
     */
    private String loginIp;

    /**
     * 登录地点
     */
    private String loginLocation;

    /**
     * 角色列表
     */
    private List<String> roles;

    /**
     * 权限列表
     */
    private List<String> permissions;

    /**
     * 是否异地登录提醒
     */
    private Boolean remoteLoginWarning;

    /**
     * 异地登录信息
     */
    private RemoteLoginInfo remoteLoginInfo;

    /**
     * 异地登录信息内部类
     */
    @Data
    public static class RemoteLoginInfo implements Serializable {
        private static final long serialVersionUID = 1L;
        private String loginTime;
        private String loginIp;
        private String loginLocation;
        private String device;
        private String browser;
    }
}