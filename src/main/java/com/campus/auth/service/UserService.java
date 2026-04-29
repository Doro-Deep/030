package com.campus.auth.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campus.auth.common.PageResult;
import com.campus.auth.entity.Role;
import com.campus.auth.entity.User;
import com.campus.auth.entity.UserRole;
import com.campus.auth.exception.BusinessException;
import com.campus.auth.mapper.RoleMapper;
import com.campus.auth.mapper.UserMapper;
import com.campus.auth.mapper.UserRoleMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 用户服务类
 * 处理用户的增删改查、角色分配等业务
 */
@Service
public class UserService {

    private static final Logger logger = LoggerFactory.getLogger(UserService.class);

    @Autowired
    private UserMapper userMapper;

    @Autowired
    private RoleMapper roleMapper;

    @Autowired
    private UserRoleMapper userRoleMapper;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Value("${system.default-password:123456}")
    private String defaultPassword;

    /**
     * 分页查询用户列表
     */
    public PageResult<User> getUserPage(Integer pageNum, Integer pageSize, 
                                         String username, String realName, 
                                         Integer status, Long deptId) {
        Page<User> page = new Page<>(pageNum, pageSize);
        
        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<>();
        wrapper.like(StringUtils.hasText(username), User::getUsername, username);
        wrapper.like(StringUtils.hasText(realName), User::getRealName, realName);
        wrapper.eq(status != null, User::getStatus, status);
        wrapper.orderByDesc(User::getCreateTime);
        
        Page<User> result = userMapper.selectPage(page, wrapper);
        
        return PageResult.fromPage(result);
    }

    /**
     * 根据ID查询用户详情
     */
    public User getUserById(Long id) {
        User user = userMapper.selectById(id);
        if (user == null) {
            throw new BusinessException(404, "用户不存在");
        }
        // 清除密码，不返回
        user.setPassword(null);
        return user;
    }

    /**
     * 新增用户
     */
    @Transactional(rollbackFor = Exception.class)
    public User createUser(User user, List<Long> roleIds) {
        // 检查用户名是否已存在
        User existUser = userMapper.selectByUsername(user.getUsername());
        if (existUser != null) {
            throw new BusinessException(400, "用户名已存在");
        }

        // 加密密码
        if (!StringUtils.hasText(user.getPassword())) {
            // 未设置密码，使用默认密码
            user.setPassword(passwordEncoder.encode(defaultPassword));
        } else {
            user.setPassword(passwordEncoder.encode(user.getPassword()));
        }

        // 设置默认状态
        if (user.getStatus() == null) {
            user.setStatus(1);
        }
        if (user.getLoginFailCount() == null) {
            user.setLoginFailCount(0);
        }

        // 插入用户
        userMapper.insert(user);

        // 分配角色
        if (roleIds != null && !roleIds.isEmpty()) {
            assignRoles(user.getId(), roleIds);
        }

        logger.info("创建用户成功: {}", user.getUsername());
        return user;
    }

    /**
     * 更新用户信息
     */
    @Transactional(rollbackFor = Exception.class)
    public User updateUser(User user, List<Long> roleIds) {
        User existUser = userMapper.selectById(user.getId());
        if (existUser == null) {
            throw new BusinessException(404, "用户不存在");
        }

        // 用户名不能修改
        user.setUsername(null);
        // 密码不在这里修改，单独处理
        user.setPassword(null);

        userMapper.updateById(user);

        // 更新角色分配
        if (roleIds != null) {
            // 先删除原有关联
            userRoleMapper.deleteByUserId(user.getId());
            // 再分配新角色
            if (!roleIds.isEmpty()) {
                assignRoles(user.getId(), roleIds);
            }
        }

        logger.info("更新用户成功: {}", existUser.getUsername());
        return userMapper.selectById(user.getId());
    }

    /**
     * 删除用户
     */
    @Transactional(rollbackFor = Exception.class)
    public void deleteUser(Long id) {
        User user = userMapper.selectById(id);
        if (user == null) {
            throw new BusinessException(404, "用户不存在");
        }

        // 检查是否是超级管理员
        if ("admin".equals(user.getUsername())) {
            throw new BusinessException(400, "超级管理员不可删除");
        }

        // 删除用户角色关联
        userRoleMapper.deleteByUserId(id);

        // 逻辑删除用户
        userMapper.deleteById(id);

        logger.info("删除用户成功: {}", user.getUsername());
    }

    /**
     * 批量删除用户
     */
    @Transactional(rollbackFor = Exception.class)
    public void batchDeleteUsers(List<Long> ids) {
        for (Long id : ids) {
            deleteUser(id);
        }
    }

    /**
     * 重置用户密码
     */
    @Transactional(rollbackFor = Exception.class)
    public void resetPassword(Long id) {
        User user = userMapper.selectById(id);
        if (user == null) {
            throw new BusinessException(404, "用户不存在");
        }

        user.setPassword(passwordEncoder.encode(defaultPassword));
        userMapper.updateById(user);

        logger.info("重置用户密码成功: {}", user.getUsername());
    }

    /**
     * 修改用户状态
     */
    @Transactional(rollbackFor = Exception.class)
    public void updateStatus(Long id, Integer status) {
        User user = userMapper.selectById(id);
        if (user == null) {
            throw new BusinessException(404, "用户不存在");
        }

        // 超级管理员不能禁用
        if ("admin".equals(user.getUsername()) && status == 0) {
            throw new BusinessException(400, "超级管理员不可禁用");
        }

        user.setStatus(status);
        // 如果是启用状态，重置登录失败次数
        if (status == 1) {
            user.setLoginFailCount(0);
            user.setLockTime(null);
        }
        userMapper.updateById(user);

        logger.info("更新用户状态成功: {}, status={}", user.getUsername(), status);
    }

    /**
     * 获取用户的角色列表
     */
    public List<Role> getUserRoles(Long userId) {
        return roleMapper.selectRolesByUserId(userId);
    }

    /**
     * 获取用户的角色ID列表
     */
    public List<Long> getUserRoleIds(Long userId) {
        List<Role> roles = getUserRoles(userId);
        return roles.stream().map(Role::getId).collect(Collectors.toList());
    }

    /**
     * 分配角色给用户
     */
    @Transactional(rollbackFor = Exception.class)
    public void assignRoles(Long userId, List<Long> roleIds) {
        // 删除原有关联
        userRoleMapper.deleteByUserId(userId);

        // 添加新关联
        if (roleIds != null && !roleIds.isEmpty()) {
            List<UserRole> userRoles = new ArrayList<>();
            for (Long roleId : roleIds) {
                UserRole ur = new UserRole();
                ur.setUserId(userId);
                ur.setRoleId(roleId);
                userRoles.add(ur);
            }
            userRoleMapper.batchInsert(userRoles);
        }

        logger.info("分配角色成功: userId={}, roleIds={}", userId, roleIds);
    }

    /**
     * 修改当前用户密码
     */
    @Transactional(rollbackFor = Exception.class)
    public void updateCurrentUserPassword(Long userId, String oldPassword, String newPassword) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException(404, "用户不存在");
        }

        // 验证旧密码
        if (!passwordEncoder.matches(oldPassword, user.getPassword())) {
            throw new BusinessException(400, "原密码错误");
        }

        // 更新新密码
        user.setPassword(passwordEncoder.encode(newPassword));
        userMapper.updateById(user);

        logger.info("用户修改密码成功: {}", user.getUsername());
    }

    /**
     * 更新当前用户信息
     */
    @Transactional(rollbackFor = Exception.class)
    public User updateCurrentUserInfo(Long userId, User user) {
        User existUser = userMapper.selectById(userId);
        if (existUser == null) {
            throw new BusinessException(404, "用户不存在");
        }

        // 只允许修改部分字段
        existUser.setRealName(user.getRealName());
        existUser.setNickname(user.getNickname());
        existUser.setAvatar(user.getAvatar());
        existUser.setEmail(user.getEmail());
        existUser.setPhone(user.getPhone());
        existUser.setGender(user.getGender());

        userMapper.updateById(existUser);

        logger.info("更新用户信息成功: {}", existUser.getUsername());
        return existUser;
    }
}