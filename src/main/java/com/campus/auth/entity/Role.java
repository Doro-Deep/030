package com.campus.auth.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 角色实体类
 * 对应数据库表: sys_role
 * 采用分级设计，role_level越小级别越高
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("sys_role")
public class Role extends BaseEntity {

    private static final long serialVersionUID = 1L;

    /**
     * 角色名称
     */
    private String roleName;

    /**
     * 角色编码
     */
    private String roleCode;

    /**
     * 角色级别: 数值越小级别越高
     */
    private Integer roleLevel;

    /**
     * 角色描述
     */
    private String description;

    /**
     * 状态: 0-禁用, 1-正常
     */
    private Integer status;

    /**
     * 数据权限范围: 
     * 1-全部数据
     * 2-自定义数据
     * 3-本部门数据
     * 4-本部门及以下
     * 5-仅本人数据
     */
    private Integer dataScope;
}