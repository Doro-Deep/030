package com.campus.auth.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 权限实体类
 * 对应数据库表: sys_permission
 * 用于接口访问权限控制
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("sys_permission")
public class Permission extends BaseEntity {

    private static final long serialVersionUID = 1L;

    /**
     * 权限名称
     */
    private String permissionName;

    /**
     * 权限标识
     */
    private String permissionCode;

    /**
     * 请求方式: GET, POST, PUT, DELETE
     */
    private String requestMethod;

    /**
     * 请求URL
     */
    private String requestUrl;

    /**
     * 资源类型: 1-菜单, 2-接口, 3-数据
     */
    private Integer resourceType;

    /**
     * 关联菜单ID
     */
    private Long menuId;

    /**
     * 权限描述
     */
    private String description;

    /**
     * 状态: 0-禁用, 1-正常
     */
    private Integer status;

    /**
     * 是否公开: 0-否, 1-是(无需认证)
     */
    private Integer isPublic;
}