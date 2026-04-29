package com.campus.auth.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campus.auth.common.PageResult;
import com.campus.auth.dto.UserCreateDTO;
import com.campus.auth.dto.UserResetPasswordDTO;
import com.campus.auth.dto.UserUpdateDTO;
import com.campus.auth.entity.Role;
import com.campus.auth.entity.User;
import com.campus.auth.entity.UserRole;
import com.campus.auth.exception.BusinessException;
import com.campus.auth.mapper.RoleMapper;
import com.campus.auth.mapper.UserMapper;
import com.campus.auth.mapper.UserRoleMapper;
import com.campus.auth.util.SecurityUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 用户服务类
 * 处理用户的增删改查、角色分配等业务
 * 
 * <p>权限控制说明：</p>
 * <ul>
 *     <li>超级管理员（role_level=0）：拥有所有权限，可以操作任何用户</li>
 *     <li>其他管理员：只能操作角色级别高于自己的用户（role_level数值更大）</li>
 *     <li>禁止低级管理员修改高级管理员的信息</li>
 *     <li>禁止修改超级管理员的状态</li>
 * </ul>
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

    @Autowired
    private RoleService roleService;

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
        
        // 清除密码
        result.getRecords().forEach(u -> u.setPassword(null));
        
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
     * 
     * @param dto 用户创建DTO
     * @return 创建的用户
     */
    @Transactional(rollbackFor = Exception.class)
    public User createUser(UserCreateDTO dto) {
        // 1. 校验参数
        if (dto == null) {
            throw new BusinessException(400, "参数不能为空");
        }

        // 2. 检查用户名是否已存在
        User existUser = userMapper.selectByUsername(dto.getUsername());
        if (existUser != null) {
            throw new BusinessException(400, "用户名已存在");
        }

        // 3. 权限校验：检查当前用户是否有权限分配指定的角色
        checkRoleAssignPermission(dto.getRoleIds());

        // 4. 构建用户实体
        User user = new User();
        user.setUsername(dto.getUsername());
        user.setRealName(dto.getRealName());
        user.setNickname(dto.getNickname());
        user.setAvatar(dto.getAvatar());
        user.setEmail(dto.getEmail());
        user.setPhone(dto.getPhone());
        user.setGender(dto.getGender() != null ? dto.getGender() : 0);
        user.setStatus(dto.getStatus() != null ? dto.getStatus() : 1);
        user.setLoginFailCount(0);

        // 5. 处理密码
        if (StringUtils.hasText(dto.getPassword())) {
            user.setPassword(passwordEncoder.encode(dto.getPassword()));
        } else {
            // 未设置密码，使用默认密码
            user.setPassword(passwordEncoder.encode(defaultPassword));
        }

        // 6. 插入用户
        userMapper.insert(user);

        // 7. 分配角色
        if (!CollectionUtils.isEmpty(dto.getRoleIds())) {
            assignRoles(user.getId(), dto.getRoleIds());
        }

        logger.info("创建用户成功: {}，创建者: {}", user.getUsername(), SecurityUtils.getCurrentUsername());
        return user;
    }

    /**
     * 更新用户信息
     * 
     * @param dto 用户更新DTO
     * @return 更新后的用户
     */
    @Transactional(rollbackFor = Exception.class)
    public User updateUser(UserUpdateDTO dto) {
        // 1. 校验参数
        if (dto == null || dto.getId() == null) {
            throw new BusinessException(400, "用户ID不能为空");
        }

        // 2. 检查用户是否存在
        User targetUser = userMapper.selectById(dto.getId());
        if (targetUser == null) {
            throw new BusinessException(404, "用户不存在");
        }

        // 3. 权限校验：检查当前用户是否有权限修改目标用户
        checkUserOperatePermission(targetUser.getId(), "修改");

        // 4. 权限校验：检查当前用户是否有权限分配指定的角色
        if (dto.getRoleIds() != null) {
            checkRoleAssignPermission(dto.getRoleIds());
        }

        // 5. 构建更新实体（只更新非空字段）
        User user = new User();
        user.setId(dto.getId());
        
        if (dto.getRealName() != null) {
            user.setRealName(dto.getRealName());
        }
        if (dto.getNickname() != null) {
            user.setNickname(dto.getNickname());
        }
        if (dto.getAvatar() != null) {
            user.setAvatar(dto.getAvatar());
        }
        if (dto.getEmail() != null) {
            user.setEmail(dto.getEmail());
        }
        if (dto.getPhone() != null) {
            user.setPhone(dto.getPhone());
        }
        if (dto.getGender() != null) {
            user.setGender(dto.getGender());
        }

        // 6. 更新用户信息
        userMapper.updateById(user);

        // 7. 更新角色分配（如果传了roleIds参数）
        if (dto.getRoleIds() != null) {
            // 先删除原有关联
            userRoleMapper.deleteByUserId(dto.getId());
            // 再分配新角色
            if (!dto.getRoleIds().isEmpty()) {
                assignRoles(dto.getId(), dto.getRoleIds());
            }
        }

        logger.info("更新用户成功: {}，操作者: {}", targetUser.getUsername(), SecurityUtils.getCurrentUsername());
        return userMapper.selectById(dto.getId());
    }

    /**
     * 删除用户
     * 
     * @param id 目标用户ID
     */
    @Transactional(rollbackFor = Exception.class)
    public void deleteUser(Long id) {
        // 1. 检查用户是否存在
        User user = userMapper.selectById(id);
        if (user == null) {
            throw new BusinessException(404, "用户不存在");
        }

        // 2. 检查是否是超级管理员
        if ("admin".equals(user.getUsername())) {
            throw new BusinessException(400, "超级管理员不可删除");
        }

        // 3. 权限校验
        checkUserOperatePermission(id, "删除");

        // 4. 删除用户角色关联
        userRoleMapper.deleteByUserId(id);

        // 5. 逻辑删除用户
        userMapper.deleteById(id);

        logger.info("删除用户成功: {}，操作者: {}", user.getUsername(), SecurityUtils.getCurrentUsername());
    }

    /**
     * 批量删除用户
     * 
     * @param ids 目标用户ID列表
     */
    @Transactional(rollbackFor = Exception.class)
    public void batchDeleteUsers(List<Long> ids) {
        if (CollectionUtils.isEmpty(ids)) {
            throw new BusinessException(400, "用户ID列表不能为空");
        }

        for (Long id : ids) {
            deleteUser(id);
        }
    }

    /**
     * 重置用户密码
     * 管理员重置其他用户密码
     * 
     * @param dto 重置密码DTO
     */
    @Transactional(rollbackFor = Exception.class)
    public void resetPassword(UserResetPasswordDTO dto) {
        // 1. 校验参数
        if (dto == null || dto.getId() == null) {
            throw new BusinessException(400, "用户ID不能为空");
        }

        // 2. 检查用户是否存在
        User targetUser = userMapper.selectById(dto.getId());
        if (targetUser == null) {
            throw new BusinessException(404, "用户不存在");
        }

        // 3. 权限校验
        checkUserOperatePermission(dto.getId(), "重置密码");

        // 4. 设置新密码
        String newPassword;
        if (StringUtils.hasText(dto.getNewPassword())) {
            newPassword = dto.getNewPassword();
        } else {
            newPassword = defaultPassword;
        }

        // 5. 更新密码
        targetUser.setPassword(passwordEncoder.encode(newPassword));
        userMapper.updateById(targetUser);

        logger.info("重置用户密码成功: {}，操作者: {}", targetUser.getUsername(), SecurityUtils.getCurrentUsername());
    }

    /**
     * 修改用户状态
     * 
     * @param id 目标用户ID
     * @param status 新状态
     */
    @Transactional(rollbackFor = Exception.class)
    public void updateStatus(Long id, Integer status) {
        // 1. 校验参数
        if (id == null) {
            throw new BusinessException(400, "用户ID不能为空");
        }
        if (status == null || status < 0 || status > 2) {
            throw new BusinessException(400, "状态值无效，有效值：0-禁用, 1-正常, 2-锁定");
        }

        // 2. 检查用户是否存在
        User user = userMapper.selectById(id);
        if (user == null) {
            throw new BusinessException(404, "用户不存在");
        }

        // 3. 超级管理员不能禁用
        if ("admin".equals(user.getUsername()) && status == 0) {
            throw new BusinessException(400, "超级管理员不可禁用");
        }

        // 4. 权限校验
        checkUserOperatePermission(id, "修改状态");

        // 5. 更新状态
        user.setStatus(status);
        // 如果是启用状态，重置登录失败次数
        if (status == 1) {
            user.setLoginFailCount(0);
            user.setLockTime(null);
        }
        userMapper.updateById(user);

        logger.info("更新用户状态成功: {}, status={}，操作者: {}", user.getUsername(), status, SecurityUtils.getCurrentUsername());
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
        // 1. 检查用户是否存在
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException(404, "用户不存在");
        }

        // 2. 删除原有关联
        userRoleMapper.deleteByUserId(userId);

        // 3. 添加新关联
        if (!CollectionUtils.isEmpty(roleIds)) {
            List<UserRole> userRoles = new ArrayList<>();
            for (Long roleId : roleIds) {
                UserRole ur = new UserRole();
                ur.setUserId(userId);
                ur.setRoleId(roleId);
                userRoles.add(ur);
            }
            userRoleMapper.batchInsert(userRoles);
        }

        logger.info("分配角色成功: userId={}, roleIds={}，操作者: {}", userId, roleIds, SecurityUtils.getCurrentUsername());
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

    // ==================== 权限校验方法 ====================

    /**
     * 校验当前用户是否有权限操作目标用户
     * 
     * 权限规则：
     * 1. 超级管理员（role_level=0）可以操作任何用户
     * 2. 其他管理员只能操作角色级别高于自己的用户（role_level数值更大）
     * 3. 禁止修改超级管理员的信息
     * 
     * @param targetUserId 目标用户ID
     * @param operation 操作类型（用于错误提示）
     */
    private void checkUserOperatePermission(Long targetUserId, String operation) {
        // 1. 获取当前用户信息
        Long currentUserId = SecurityUtils.getCurrentUserId();
        if (currentUserId == null) {
            throw new BusinessException(401, "用户未登录");
        }

        // 2. 超级管理员可以操作任何人
        if (SecurityUtils.isSuperAdmin()) {
            return;
        }

        // 3. 禁止操作超级管理员
        User targetUser = userMapper.selectById(targetUserId);
        if (targetUser != null && "admin".equals(targetUser.getUsername())) {
            throw new BusinessException(403, "无权" + operation + "超级管理员");
        }

        // 4. 获取当前用户的最低角色级别（最小的role_level值）
        Integer currentUserMinLevel = getMinRoleLevel(currentUserId);
        if (currentUserMinLevel == null) {
            throw new BusinessException(403, "您没有用户管理权限");
        }

        // 5. 获取目标用户的最低角色级别
        Integer targetUserMinLevel = getMinRoleLevel(targetUserId);
        
        // 6. 如果目标用户没有角色，允许操作
        if (targetUserMinLevel == null) {
            return;
        }

        // 7. 权限比较：只能操作级别高于自己的用户（role_level数值更大）
        // 注意：role_level越小级别越高
        if (targetUserMinLevel <= currentUserMinLevel) {
            throw new BusinessException(403, "无权" + operation + "级别高于或等于您的用户");
        }
    }

    /**
     * 校验当前用户是否有权限分配指定的角色
     * 
     * 权限规则：
     * 1. 超级管理员可以分配任何角色
     * 2. 其他管理员只能分配级别低于自己的角色（role_level数值更大）
     * 
     * @param roleIds 要分配的角色ID列表
     */
    private void checkRoleAssignPermission(List<Long> roleIds) {
        if (CollectionUtils.isEmpty(roleIds)) {
            return;
        }

        // 1. 超级管理员可以分配任何角色
        if (SecurityUtils.isSuperAdmin()) {
            return;
        }

        // 2. 获取当前用户的最低角色级别
        Long currentUserId = SecurityUtils.getCurrentUserId();
        if (currentUserId == null) {
            throw new BusinessException(401, "用户未登录");
        }

        Integer currentUserMinLevel = getMinRoleLevel(currentUserId);
        if (currentUserMinLevel == null) {
            throw new BusinessException(403, "您没有角色分配权限");
        }

        // 3. 检查每个要分配的角色
        for (Long roleId : roleIds) {
            Role role = roleMapper.selectById(roleId);
            if (role == null) {
                throw new BusinessException(400, "角色不存在: " + roleId);
            }

            // 不能分配超级管理员角色
            if ("SUPER_ADMIN".equals(role.getRoleCode())) {
                throw new BusinessException(403, "无权分配超级管理员角色");
            }

            // 只能分配级别低于自己的角色
            if (role.getRoleLevel() <= currentUserMinLevel) {
                throw new BusinessException(403, "无权分配级别高于或等于您的角色: " + role.getRoleName());
            }
        }
    }

    /**
     * 获取用户的最低角色级别（最小的role_level值，即最高级别）
     * 
     * @param userId 用户ID
     * @return 最低角色级别，如果没有角色返回null
     */
    private Integer getMinRoleLevel(Long userId) {
        List<Role> roles = roleMapper.selectRolesByUserId(userId);
        if (CollectionUtils.isEmpty(roles)) {
            return null;
        }
        
        return roles.stream()
                .map(Role::getRoleLevel)
                .filter(Objects::nonNull)
                .min(Integer::compareTo)
                .orElse(null);
    }
}