package com.campus.auth.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.ArrayList;
import java.util.List;

/**
 * 菜单实体类
 * 对应数据库表: sys_menu
 * 支持多级菜单树形结构
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("sys_menu")
public class Menu extends BaseEntity {

    private static final long serialVersionUID = 1L;

    /**
     * 菜单名称
     */
    private String menuName;

    /**
     * 父菜单ID, 0表示顶级菜单
     */
    private Long parentId;

    /**
     * 菜单类型: 1-目录, 2-菜单, 3-按钮
     */
    private Integer menuType;

    /**
     * 路由路径
     */
    private String path;

    /**
     * 组件路径
     */
    private String component;

    /**
     * 菜单图标
     */
    private String icon;

    /**
     * 排序号
     */
    private Integer sort;

    /**
     * 是否可见: 0-隐藏, 1-显示
     */
    private Integer visible;

    /**
     * 状态: 0-禁用, 1-正常
     */
    private Integer status;

    /**
     * 权限标识(如: user:add, role:edit)
     */
    private String permissionCode;

    /**
     * 是否外链: 0-否, 1-是
     */
    private Integer isFrame;

    /**
     * 外链地址
     */
    private String frameUrl;

    /**
     * 是否缓存: 0-否, 1-是
     */
    private Integer isCache;

    /**
     * 子菜单列表（非数据库字段）
     */
    @TableField(exist = false)
    private List<Menu> children = new ArrayList<>();
}