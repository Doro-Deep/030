package com.campus.auth.aspect;

import com.alibaba.fastjson.JSON;
import com.campus.auth.annotation.OperationLog;
import com.campus.auth.entity.OperationLog;
import com.campus.auth.mapper.OperationLogMapper;
import com.campus.auth.util.IpUtil;
import eu.bitwalker.useragentutils.Browser;
import eu.bitwalker.useragentutils.OperatingSystem;
import eu.bitwalker.useragentutils.UserAgent;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Async;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import javax.servlet.http.HttpServletRequest;
import java.lang.reflect.Method;
import java.time.LocalDateTime;

/**
 * 操作日志切面
 * 用于处理@OperationLog注解的操作日志记录
 * 
 * <p>工作原理：</p>
 * <ol>
 *     <li>拦截带有@OperationLog注解的方法</li>
 *     <li>记录方法执行前的信息</li>
 *     <li>执行目标方法</li>
 *     <li>记录方法执行结果</li>
 *     <li>异步保存操作日志到数据库</li>
 * </ol>
 */
@Aspect
@Component
public class OperationLogAspect {

    private static final Logger logger = LoggerFactory.getLogger(OperationLogAspect.class);

    @Autowired
    private OperationLogMapper operationLogMapper;

    /**
     * 环绕通知 - 处理操作日志记录
     */
    @Around("@annotation(com.campus.auth.annotation.OperationLog)")
    public Object logOperation(ProceedingJoinPoint joinPoint) throws Throwable {
        long startTime = System.currentTimeMillis();
        Object result = null;
        Throwable exception = null;

        try {
            // 执行目标方法
            result = joinPoint.proceed();
            return result;
        } catch (Throwable e) {
            exception = e;
            throw e;
        } finally {
            // 记录操作日志（无论成功失败）
            long executionTime = System.currentTimeMillis() - startTime;
            saveOperationLog(joinPoint, result, exception, executionTime);
        }
    }

    /**
     * 保存操作日志
     */
    @Async
    public void saveOperationLog(ProceedingJoinPoint joinPoint, Object result, 
                                   Throwable exception, long executionTime) {
        try {
            // 获取方法签名
            MethodSignature signature = (MethodSignature) joinPoint.getSignature();
            Method method = signature.getMethod();
            
            // 获取注解信息
            OperationLog operationLog = method.getAnnotation(OperationLog.class);
            if (operationLog == null) {
                return;
            }

            // 获取当前请求
            ServletRequestAttributes attributes = (ServletRequestAttributes) 
                RequestContextHolder.getRequestAttributes();
            HttpServletRequest request = attributes != null ? attributes.getRequest() : null;

            // 构建日志对象
            OperationLog log = new OperationLog();
            
            // 填充基本信息
            log.setModule(operationLog.module());
            log.setOperation(operationLog.operation());
            log.setMethod(signature.getDeclaringTypeName() + "." + method.getName());
            log.setExecutionTime(executionTime);
            log.setCreateTime(LocalDateTime.now());

            // 填充用户信息
            fillUserInfo(log);

            // 填充请求信息
            if (request != null) {
                fillRequestInfo(log, request);
                
                // 填充请求参数
                if (operationLog.saveRequestParams()) {
                    String requestParams = getRequestParams(joinPoint);
                    log.setRequestParams(requestParams);
                }
                
                // 填充响应结果
                if (operationLog.saveResponseResult()) {
                    if (exception != null) {
                        log.setStatus(0);
                        log.setErrorMsg(exception.getMessage());
                    } else {
                        log.setStatus(1);
                        try {
                            log.setResponseResult(result != null ? JSON.toJSONString(result) : null);
                        } catch (Exception e) {
                            logger.debug("响应结果序列化失败: {}", e.getMessage());
                        }
                    }
                }
            }

            // 保存到数据库
            operationLogMapper.insert(log);

            logger.debug("操作日志记录成功: module={}, operation={}, status={}", 
                log.getModule(), log.getOperation(), log.getStatus());

        } catch (Exception e) {
            logger.error("记录操作日志失败: {}", e.getMessage(), e);
        }
    }

    /**
     * 填充用户信息
     */
    private void fillUserInfo(OperationLog log) {
        try {
            Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
            if (authentication != null && authentication.isAuthenticated()) {
                Object principal = authentication.getPrincipal();
                if (principal instanceof UserDetails) {
                    log.setUsername(((UserDetails) principal).getUsername());
                    // 这里可以扩展为获取用户ID
                    // log.setUserId(userId);
                } else if (principal instanceof String) {
                    log.setUsername((String) principal);
                }
            }
        } catch (Exception e) {
            logger.debug("获取用户信息失败: {}", e.getMessage());
        }
    }

    /**
     * 填充请求信息
     */
    private void fillRequestInfo(OperationLog log, HttpServletRequest request) {
        log.setRequestMethod(request.getMethod());
        log.setRequestUrl(request.getRequestURI());
        
        // 获取客户端IP
        String clientIp = IpUtil.getIpAddr(request);
        log.setOperationIp(clientIp);
        
        // 获取登录地点（简化实现）
        log.setOperationLocation(getLocationByIp(clientIp));
        
        // 解析User-Agent
        String userAgentStr = request.getHeader("User-Agent");
        if (userAgentStr != null) {
            UserAgent userAgent = UserAgent.parseUserAgentString(userAgentStr);
            Browser browser = userAgent.getBrowser();
            OperatingSystem os = userAgent.getOperatingSystem();
            
            log.setBrowser(browser != null ? browser.getName() : "Unknown");
            log.setOs(os != null ? os.getName() : "Unknown");
        }
    }

    /**
     * 获取请求参数
     */
    private String getRequestParams(ProceedingJoinPoint joinPoint) {
        try {
            Object[] args = joinPoint.getArgs();
            if (args == null || args.length == 0) {
                return null;
            }
            
            // 过滤掉HttpServletRequest、HttpServletResponse等不可序列化的参数
            StringBuilder params = new StringBuilder();
            for (int i = 0; i < args.length; i++) {
                Object arg = args[i];
                if (arg != null && !isExcludeType(arg.getClass())) {
                    try {
                        params.append("arg").append(i).append("=")
                              .append(JSON.toJSONString(arg)).append(";");
                    } catch (Exception e) {
                        params.append("arg").append(i).append("=")
                              .append(arg.toString()).append(";");
                    }
                }
            }
            
            return params.length() > 0 ? params.toString() : null;
        } catch (Exception e) {
            logger.debug("获取请求参数失败: {}", e.getMessage());
            return null;
        }
    }

    /**
     * 判断是否是需要排除的类型
     */
    private boolean isExcludeType(Class<?> clazz) {
        String className = clazz.getName();
        return className.startsWith("javax.servlet") 
            || className.startsWith("org.springframework.web")
            || className.startsWith("java.io");
    }

    /**
     * 根据IP获取地理位置（简化实现）
     */
    private String getLocationByIp(String ip) {
        if (IpUtil.isLocalIp(ip)) {
            return "内网IP";
        }
        return "未知地点";
    }
}