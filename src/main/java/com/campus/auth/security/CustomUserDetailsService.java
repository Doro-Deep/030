package com.campus.auth.security;

import com.campus.auth.entity.User;
import com.campus.auth.mapper.UserMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 自定义用户详情服务
 * 实现Spring Security的UserDetailsService接口
 * 用于从数据库加载用户信息和权限
 */
@Service
public class CustomUserDetailsService implements UserDetailsService {

    private static final Logger logger = LoggerFactory.getLogger(CustomUserDetailsService.class);

    @Autowired
    private UserMapper userMapper;

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        logger.debug("加载用户详情: {}", username);
        
        // 1. 根据用户名查询用户信息
        User user = userMapper.selectByUsername(username);
        
        if (user == null) {
            logger.error("用户不存在: {}", username);
            throw new UsernameNotFoundException("用户不存在: " + username);
        }

        // 2. 获取用户的角色编码列表
        List<String> roleCodes = userMapper.selectRoleCodesByUserId(user.getId());
        
        // 3. 获取用户的权限标识列表
        List<String> permissionCodes = new ArrayList<>();
        // 添加接口权限
        List<String> interfacePermissions = userMapper.selectPermissionCodesByUserId(user.getId());
        if (interfacePermissions != null) {
            permissionCodes.addAll(interfacePermissions);
        }
        // 添加菜单权限
        List<String> menuPermissions = userMapper.selectMenuPermissionCodesByUserId(user.getId());
        if (menuPermissions != null) {
            permissionCodes.addAll(menuPermissions);
        }

        // 4. 构建权限列表
        List<GrantedAuthority> authorities = new ArrayList<>();
        
        // 添加角色权限（格式: ROLE_角色编码）
        authorities.addAll(roleCodes.stream()
                .map(roleCode -> new SimpleGrantedAuthority("ROLE_" + roleCode))
                .collect(Collectors.toList()));
        
        // 添加权限标识
        authorities.addAll(permissionCodes.stream()
                .filter(code -> code != null && !code.isEmpty())
                .distinct()
                .map(SimpleGrantedAuthority::new)
                .collect(Collectors.toList()));

        logger.debug("用户 {} 的权限列表: {}", username, authorities);

        // 5. 构建并返回UserDetails对象
        return new org.springframework.security.core.userdetails.User(
                user.getUsername(),
                user.getPassword(),
                user.getStatus() == 1,  // 是否启用
                true,  // 账号是否未过期
                true,  // 凭证是否未过期
                user.getStatus() != 2,  // 账号是否未锁定
                authorities
        );
    }

    /**
     * 根据用户ID加载用户详情
     */
    public UserDetails loadUserById(Long userId) {
        // 这里可以扩展为根据ID查询用户
        // 暂时返回null，实际使用时可以实现
        return null;
    }
}