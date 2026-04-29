package com.campus.auth.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 令牌黑名单实体类
 * 对应数据库表: sys_token_blacklist
 * 用于存储已失效的Token，如登出、Token刷新等场景
 */
@Data
@TableName("sys_token_blacklist")
public class TokenBlacklist implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键ID
     */
    private Long id;

    /**
     * 令牌
     */
    private String token;

    /**
     * 用户ID
     */
    private Long userId;

    /**
     * 失效原因: LOGOUT, REFRESH, LOGIN_ELSEWHERE
     */
    private String reason;

    /**
     * 过期时间
     */
    private LocalDateTime expireTime;

    /**
     * 创建时间
     */
    private LocalDateTime createTime;
}