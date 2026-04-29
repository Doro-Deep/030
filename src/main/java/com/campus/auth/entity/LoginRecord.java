package com.campus.auth.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 登录记录实体类
 * 对应数据库表: sys_login_record
 * 用于异地登录检测和登录历史记录
 */
@Data
@TableName("sys_login_record")
public class LoginRecord implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 记录ID
     */
    private Long id;

    /**
     * 用户ID
     */
    private Long userId;

    /**
     * 用户名
     */
    private String username;

    /**
     * 登录令牌
     */
    private String token;

    /**
     * 登录IP
     */
    private String loginIp;

    /**
     * 登录地点
     */
    private String loginLocation;

    /**
     * 浏览器
     */
    private String browser;

    /**
     * 操作系统
     */
    private String os;

    /**
     * 设备类型: PC, Mobile, Tablet
     */
    private String deviceType;

    /**
     * 登录时间
     */
    private LocalDateTime loginTime;

    /**
     * 登出时间
     */
    private LocalDateTime logoutTime;

    /**
     * 是否在线: 0-离线, 1-在线
     */
    private Integer isActive;

    /**
     * 是否异地登录: 0-否, 1-是
     */
    private Integer isRemoteLogin;

    /**
     * 是否已提醒: 0-否, 1-是
     */
    private Integer hasReminded;
}