package com.campus.auth.controller;

import com.campus.auth.annotation.OperationLog;
import com.campus.auth.annotation.RequirePermission;
import com.campus.auth.common.Result;
import com.campus.auth.entity.Menu;
import com.campus.auth.service.MenuService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 菜单控制器
 * 处理菜单的增删改查、树形结构等接口
 * 
 * <p>接口列表：</p>
 * <ul>
 *     <li>GET /api/system/menu/tree - 获取所有菜单树</li>
 *     <li>GET /api/system/menu/user - 获取当前用户菜单树</li>
 *     <li>GET /api/system/menu/list - 查询菜单列表</li>
 *     <li>GET /api/system/menu/{id} - 根据ID查询菜单详情</li>
 *     <li>POST /api/system/menu - 新增菜单</li>
 *     <li>PUT /api/system/menu - 更新菜单</li>
 *     <li>DELETE /api/system/menu/{id} - 删除菜单</li>
 * </ul>
 */
@Api(tags = "菜单管理")
@RestController
@RequestMapping("/system/menu")
public class MenuController {

    @Autowired
    private MenuService menuService;

    /**
     * 获取所有菜单树（树形结构）
     */
    @ApiOperation("获取所有菜单树")
    @RequirePermission("system:menu:list")
    @OperationLog(module = "菜单管理", operation = "获取所有菜单树")
    @GetMapping("/tree")
    public Result<List<Menu>> getAllMenusTree() {
        List<Menu> menus = menuService.getAllMenusTree();
        return Result.success(menus);
    }

    /**
     * 获取当前用户的菜单树
     */
    @ApiOperation("获取当前用户菜单树")
    @GetMapping("/user")
    public Result<List<Menu>> getUserMenusTree() {
        // 获取当前用户ID
        // 这里简化处理，实际项目中应该从SecurityContext或JWT中获取
        Long userId = getCurrentUserId();
        
        List<Menu> menus = menuService.getUserMenusTree(userId);
        return Result.success(menus);
    }

    /**
     * 查询菜单列表（非树形）
     */
    @ApiOperation("查询菜单列表")
    @RequirePermission("system:menu:list")
    @GetMapping("/list")
    public Result<List<Menu>> getMenuList(
            @RequestParam(required = false) String menuName,
            @RequestParam(required = false) Integer status) {
        
        List<Menu> menus = menuService.getMenuList(menuName, status);
        return Result.success(menus);
    }

    /**
     * 根据ID查询菜单详情
     */
    @ApiOperation("根据ID查询菜单详情")
    @RequirePermission("system:menu:get")
    @GetMapping("/{id}")
    public Result<Menu> getMenuById(@PathVariable Long id) {
        Menu menu = menuService.getMenuById(id);
        return Result.success(menu);
    }

    /**
     * 新增菜单
     */
    @ApiOperation("新增菜单")
    @RequirePermission("system:menu:add")
    @OperationLog(module = "菜单管理", operation = "新增菜单")
    @PostMapping
    public Result<Menu> createMenu(@RequestBody Menu menu) {
        Menu createdMenu = menuService.createMenu(menu);
        return Result.success("创建成功", createdMenu);
    }

    /**
     * 更新菜单
     */
    @ApiOperation("更新菜单")
    @RequirePermission("system:menu:edit")
    @OperationLog(module = "菜单管理", operation = "更新菜单")
    @PutMapping
    public Result<Menu> updateMenu(@RequestBody Menu menu) {
        Menu updatedMenu = menuService.updateMenu(menu);
        return Result.success("更新成功", updatedMenu);
    }

    /**
     * 删除菜单
     */
    @ApiOperation("删除菜单")
    @RequirePermission("system:menu:delete")
    @OperationLog(module = "菜单管理", operation = "删除菜单")
    @DeleteMapping("/{id}")
    public Result<Void> deleteMenu(@PathVariable Long id) {
        menuService.deleteMenu(id);
        return Result.success();
    }

    /**
     * 获取当前用户ID
     * 简化实现，实际项目中应该从SecurityContext或JWT中获取
     */
    private Long getCurrentUserId() {
        // 超级管理员ID为1
        // 这里简化处理，实际应该从Authentication中获取
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() != null) {
            // 这里可以根据实际情况解析用户ID
            // 简化返回1（超级管理员）
            return 1L;
        }
        return 1L;
    }
}