package com.campus.auth.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.campus.auth.entity.Menu;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 菜单Mapper接口
 */
@Mapper
public interface MenuMapper extends BaseMapper<Menu> {

    /**
     * 查询所有菜单（树形结构）
     */
    @Select("SELECT * FROM sys_menu WHERE deleted = 0 ORDER BY sort, id")
    List<Menu> selectAllMenus();

    /**
     * 根据用户ID查询菜单列表
     */
    @Select("SELECT DISTINCT m.* FROM sys_user_role ur " +
            "INNER JOIN sys_role_menu rm ON ur.role_id = rm.role_id " +
            "INNER JOIN sys_menu m ON rm.menu_id = m.id " +
            "WHERE ur.user_id = #{userId} AND m.status = 1 AND m.deleted = 0 " +
            "ORDER BY m.sort, m.id")
    List<Menu> selectMenusByUserId(@Param("userId") Long userId);

    /**
     * 根据父ID查询子菜单
     */
    @Select("SELECT * FROM sys_menu WHERE parent_id = #{parentId} AND deleted = 0 ORDER BY sort, id")
    List<Menu> selectMenusByParentId(@Param("parentId") Long parentId);

    /**
     * 根据角色ID列表查询菜单列表
     */
    @Select("<script>" +
            "SELECT DISTINCT m.* FROM sys_role_menu rm " +
            "INNER JOIN sys_menu m ON rm.menu_id = m.id " +
            "WHERE rm.role_id IN " +
            "<foreach collection='roleIds' item='roleId' open='(' separator=',' close=')'>" +
            "#{roleId}" +
            "</foreach>" +
            " AND m.status = 1 AND m.deleted = 0 " +
            "ORDER BY m.sort, m.id" +
            "</script>")
    List<Menu> selectMenusByRoleIds(@Param("roleIds") List<Long> roleIds);
}