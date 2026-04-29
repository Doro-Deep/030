package com.campus.auth.service;

import com.campus.auth.dto.LoginDTO;
import com.campus.auth.dto.LoginResultDTO;
import com.campus.auth.entity.LoginRecord;
import com.campus.auth.entity.TokenBlacklist;
import com.campus.auth.entity.User;
import com.campus.auth.exception.BusinessException;
import com.campus.auth.mapper.LoginRecordMapper;
import com.campus.auth.mapper.TokenBlacklistMapper;
import com.campus.auth.mapper.UserMapper;
import com.campus.auth.util.IpUtil;
import com.campus.auth.util.JwtUtil;
import eu.bitwalker.useragentutils.Browser;
import eu.bitwalker.useragentutils.OperatingSystem;
import eu.bitwalker.useragentutils.UserAgent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.servlet.http.HttpServletRequest;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * 认证服务类
 * 处理用户登录、登出、令牌刷新等认证相关操作
 */
@Service
public class AuthService {

    private static final Logger logger = LoggerFactory.getLogger(AuthService.class);

    @Autowired
    private AuthenticationManager authenticationManager;

    @Autowired
    private UserMapper userMapper;

    @Autowired
    private LoginRecordMapper loginRecordMapper;

    @Autowired
    private TokenBlacklistMapper tokenBlacklistMapper;

    @Autowired
    private JwtUtil jwtUtil;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private RedisTemplate<String, Object> redisTemplate;

    @Value("${system.login-fail-limit:5}")
    private Integer loginFailLimit;

    @Value("${system.lock-time:30}")
    private Integer lockTime;

    @Value("${system.remote-login-detection:true}")
    private Boolean remoteLoginDetection;

    @Value("${jwt.expiration}")
    private Long tokenExpiration;

    /**
     * 用户登录
     * 
     * @param loginDTO 登录请求参数
     * @param request HttpServletRequest
     * @return 登录结果
     */
    @Transactional(rollbackFor = Exception.class)
    public LoginResultDTO login(LoginDTO loginDTO, HttpServletRequest request) {
        String username = loginDTO.getUsername();
        logger.info("用户开始登录: {}", username);

        // 1. 检查用户是否存在
        User user = userMapper.selectByUsername(username);
        if (user == null) {
            throw new BadCredentialsException("用户名或密码错误");
        }

        // 2. 检查用户状态
        if (user.getStatus() == 0) {
            throw new BusinessException(401, "账户已被禁用，请联系管理员");
        }

        // 3. 检查账户是否被锁定
        if (user.getStatus() == 2) {
            if (user.getLockTime() != null && 
                user.getLockTime().plusMinutes(lockTime).isAfter(LocalDateTime.now())) {
                long remainingMinutes = java.time.Duration.between(
                    LocalDateTime.now(), 
                    user.getLockTime().plusMinutes(lockTime)
                ).toMinutes();
                throw new BusinessException(401, "账户已被锁定，请 " + remainingMinutes + " 分钟后重试");
            } else {
                // 锁定时间已过，解锁账户
                user.setStatus(1);
                user.setLoginFailCount(0);
                user.setLockTime(null);
                userMapper.updateById(user);
            }
        }

        try {
            // 4. 执行认证
            Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(username, loginDTO.getPassword())
            );
            
            SecurityContextHolder.getContext().setAuthentication(authentication);

            // 5. 认证成功，重置登录失败次数
            if (user.getLoginFailCount() != null && user.getLoginFailCount() > 0) {
                user.setLoginFailCount(0);
                userMapper.updateById(user);
            }

            // 6. 生成JWT令牌
            String accessToken = jwtUtil.generateToken(user.getId(), username);
            String refreshToken = jwtUtil.generateRefreshToken(user.getId(), username);

            // 7. 记录登录信息
            LoginRecord loginRecord = createLoginRecord(user, accessToken, request);
            loginRecordMapper.insert(loginRecord);

            // 8. 更新用户最后登录信息
            updateUserLoginInfo(user, loginRecord);

            // 9. 检测异地登录
            LoginResultDTO.RemoteLoginInfo remoteLoginInfo = null;
            Boolean remoteLoginWarning = false;
            if (remoteLoginDetection) {
                remoteLoginInfo = checkRemoteLogin(user, loginRecord);
                remoteLoginWarning = remoteLoginInfo != null;
            }

            // 10. 获取用户角色和权限
            List<String> roles = userMapper.selectRoleCodesByUserId(user.getId());
            List<String> permissions = getAllPermissions(user.getId());

            // 11. 构建登录结果
            LoginResultDTO result = new LoginResultDTO();
            result.setUserId(user.getId());
            result.setUsername(user.getUsername());
            result.setRealName(user.getRealName());
            result.setNickname(user.getNickname());
            result.setAvatar(user.getAvatar());
            result.setAccessToken(accessToken);
            result.setRefreshToken(refreshToken);
            result.setExpiresIn(tokenExpiration);
            result.setLoginTime(loginRecord.getLoginTime());
            result.setLoginIp(loginRecord.getLoginIp());
            result.setLoginLocation(loginRecord.getLoginLocation());
            result.setRoles(roles);
            result.setPermissions(permissions);
            result.setRemoteLoginWarning(remoteLoginWarning);
            result.setRemoteLoginInfo(remoteLoginInfo);

            logger.info("用户登录成功: {}", username);
            return result;

        } catch (BadCredentialsException e) {
            // 登录失败，增加失败次数
            handleLoginFailure(user);
            throw new BadCredentialsException("用户名或密码错误");
        }
    }

    /**
     * 用户登出
     * 
     * @param token JWT令牌
     */
    @Transactional(rollbackFor = Exception.class)
    public void logout(String token) {
        if (token == null || token.isEmpty()) {
            return;
        }

        try {
            String username = jwtUtil.getUsernameFromToken(token);
            Long userId = jwtUtil.getUserIdFromToken(token);
            logger.info("用户登出: {}", username);

            // 1. 将Token加入黑名单
            TokenBlacklist tokenBlacklist = new TokenBlacklist();
            tokenBlacklist.setToken(token);
            tokenBlacklist.setUserId(userId);
            tokenBlacklist.setReason("LOGOUT");
            tokenBlacklist.setExpireTime(LocalDateTime.now().plusSeconds(tokenExpiration / 1000));
            tokenBlacklist.setCreateTime(LocalDateTime.now());
            tokenBlacklistMapper.insert(tokenBlacklist);

            // 2. 同步到Redis缓存
            String redisKey = "token:blacklist:" + token.hashCode();
            redisTemplate.opsForValue().set(redisKey, userId, tokenExpiration, TimeUnit.MILLISECONDS);

            // 3. 更新登录记录状态
            loginRecordMapper.updateLogoutByToken(token);

            logger.info("用户登出成功: {}", username);
        } catch (Exception e) {
            logger.error("登出处理失败: {}", e.getMessage());
        }
    }

    /**
     * 刷新令牌
     * 
     * @param refreshToken 刷新令牌
     * @return 新的访问令牌
     */
    public String refreshToken(String refreshToken) {
        if (refreshToken == null || refreshToken.isEmpty()) {
            throw new BusinessException(401, "刷新令牌不能为空");
        }

        // 检查刷新令牌是否过期
        if (jwtUtil.isTokenExpired(refreshToken)) {
            throw new BusinessException(401, "刷新令牌已过期，请重新登录");
        }

        // 检查刷新令牌是否在黑名单中
        if (isTokenBlacklisted(refreshToken)) {
            throw new BusinessException(401, "刷新令牌已失效，请重新登录");
        }

        try {
            String username = jwtUtil.getUsernameFromToken(refreshToken);
            Long userId = jwtUtil.getUserIdFromToken(refreshToken);
            logger.info("刷新令牌: {}", username);

            // 生成新的访问令牌
            String newAccessToken = jwtUtil.generateToken(userId, username);

            return newAccessToken;
        } catch (Exception e) {
            logger.error("刷新令牌失败: {}", e.getMessage());
            throw new BusinessException(401, "令牌刷新失败");
        }
    }

    /**
     * 创建登录记录
     */
    private LoginRecord createLoginRecord(User user, String token, HttpServletRequest request) {
        LoginRecord record = new LoginRecord();
        record.setUserId(user.getId());
        record.setUsername(user.getUsername());
        record.setToken(token);
        record.setLoginTime(LocalDateTime.now());
        record.setIsActive(1);
        record.setHasReminded(0);

        // 获取客户端IP
        String clientIp = IpUtil.getIpAddr(request);
        record.setLoginIp(clientIp);

        // 获取登录地点（这里简化处理，实际项目中可以调用IP地址库）
        String location = getLocationByIp(clientIp);
        record.setLoginLocation(location);

        // 解析User-Agent
        String userAgentStr = request.getHeader("User-Agent");
        if (userAgentStr != null) {
            UserAgent userAgent = UserAgent.parseUserAgentString(userAgentStr);
            Browser browser = userAgent.getBrowser();
            OperatingSystem os = userAgent.getOperatingSystem();
            
            record.setBrowser(browser != null ? browser.getName() : "Unknown");
            record.setOs(os != null ? os.getName() : "Unknown");
            record.setDeviceType(os != null && os.isMobileDevice() ? "Mobile" : "PC");
        } else {
            record.setBrowser("Unknown");
            record.setOs("Unknown");
            record.setDeviceType("Unknown");
        }

        return record;
    }

    /**
     * 更新用户登录信息
     */
    private void updateUserLoginInfo(User user, LoginRecord loginRecord) {
        user.setLastLoginTime(loginRecord.getLoginTime());
        user.setLastLoginIp(loginRecord.getLoginIp());
        user.setLastLoginLocation(loginRecord.getLoginLocation());
        userMapper.updateById(user);
    }

    /**
     * 检测异地登录
     */
    private LoginResultDTO.RemoteLoginInfo checkRemoteLogin(User user, LoginRecord currentRecord) {
        // 获取用户最近的登录记录（排除当前登录）
        List<LoginRecord> recentRecords = loginRecordMapper.selectRecentActiveRecords(
            user.getId(), currentRecord.getToken()
        );

        if (recentRecords.isEmpty()) {
            // 没有其他登录记录
            currentRecord.setIsRemoteLogin(0);
            return null;
        }

        // 获取最近一次登录的地点
        LoginRecord lastRecord = recentRecords.get(0);
        String lastLocation = lastRecord.getLoginLocation();
        String currentLocation = currentRecord.getLoginLocation();

        // 简单判断：地点不同则视为异地登录
        // 实际项目中可以使用更精确的IP地理位置判断
        boolean isRemote = lastLocation != null && currentLocation != null 
            && !lastLocation.equals(currentLocation)
            && !"内网IP".equals(lastLocation) 
            && !"内网IP".equals(currentLocation);

        if (isRemote) {
            // 标记为异地登录
            currentRecord.setIsRemoteLogin(1);
            loginRecordMapper.updateById(currentRecord);

            // 构建异地登录信息
            LoginResultDTO.RemoteLoginInfo info = new LoginResultDTO.RemoteLoginInfo();
            info.setLoginTime(lastRecord.getLoginTime().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
            info.setLoginIp(lastRecord.getLoginIp());
            info.setLoginLocation(lastRecord.getLoginLocation());
            info.setDevice(lastRecord.getDeviceType());
            info.setBrowser(lastRecord.getBrowser());

            logger.warn("检测到用户 {} 异地登录: 当前地点={}, 上次地点={}", 
                user.getUsername(), currentLocation, lastLocation);

            return info;
        }

        currentRecord.setIsRemoteLogin(0);
        return null;
    }

    /**
     * 根据IP获取地理位置（简化实现）
     */
    private String getLocationByIp(String ip) {
        // 本地IP
        if (IpUtil.isLocalIp(ip)) {
            return "内网IP";
        }
        
        // 实际项目中可以调用第三方IP地址库，如：
        // - 淘宝IP地址库
        // - 高德/百度地图IP定位
        // - IP2Region本地数据库
        
        // 这里简化处理，返回默认值
        return "未知地点";
    }

    /**
     * 处理登录失败
     */
    private void handleLoginFailure(User user) {
        if (user == null) {
            return;
        }

        int failCount = (user.getLoginFailCount() == null ? 0 : user.getLoginFailCount()) + 1;
        user.setLoginFailCount(failCount);

        if (failCount >= loginFailLimit) {
            // 达到失败次数上限，锁定账户
            user.setStatus(2);
            user.setLockTime(LocalDateTime.now());
            logger.warn("用户 {} 登录失败次数过多，账户已锁定", user.getUsername());
        }

        userMapper.updateById(user);
    }

    /**
     * 获取用户所有权限
     */
    private List<String> getAllPermissions(Long userId) {
        List<String> permissions = new ArrayList<>();
        
        // 接口权限
        List<String> interfacePerms = userMapper.selectPermissionCodesByUserId(userId);
        if (interfacePerms != null) {
            permissions.addAll(interfacePerms);
        }
        
        // 菜单权限
        List<String> menuPerms = userMapper.selectMenuPermissionCodesByUserId(userId);
        if (menuPerms != null) {
            permissions.addAll(menuPerms);
        }
        
        // 去重
        return permissions.stream().distinct().toList();
    }

    /**
     * 检查令牌是否在黑名单中
     */
    private boolean isTokenBlacklisted(String token) {
        // 检查Redis
        String redisKey = "token:blacklist:" + token.hashCode();
        Boolean exists = redisTemplate.hasKey(redisKey);
        if (Boolean.TRUE.equals(exists)) {
            return true;
        }
        
        // 检查数据库
        int count = tokenBlacklistMapper.countByToken(token);
        if (count > 0) {
            // 同步到Redis
            try {
                Long userId = jwtUtil.getUserIdFromToken(token);
                redisTemplate.opsForValue().set(redisKey, userId, tokenExpiration, TimeUnit.MILLISECONDS);
            } catch (Exception e) {
                logger.error("同步黑名单到Redis失败: {}", e.getMessage());
            }
            return true;
        }
        
        return false;
    }
}