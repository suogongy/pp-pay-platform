package com.pp.common.aspect;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Pointcut;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import javax.servlet.http.HttpServletRequest;
import java.util.Arrays;
import java.util.UUID;

/**
 * 日志切面
 * 统一记录方法调用日志和HTTP请求日志
 *
 * @author PP Team
 * @version 1.0.0
 */
@Slf4j
@Aspect
@Component
public class LoggingAspect {

    @Autowired
    private ObjectMapper objectMapper;

    /**
     * 切点：Controller层
     */
    @Pointcut("execution(* com.pp..controller..*.*(..))")
    public void controllerPointcut() {}

    /**
     * 切点：Service层
     */
    @Pointcut("execution(* com.pp..service..*.*(..))")
    public void servicePointcut() {}

    /**
     * 切点：Repository层
     */
    @Pointcut("execution(* com.pp..repository..*.*(..))")
    public void repositoryPointcut() {}

    /**
     * 切点：Saga相关方法
     */
    @Pointcut("execution(* com.pp.common.saga..*.*(..))")
    public void sagaPointcut() {}

    /**
     * 环绕通知：记录Controller层日志
     */
    @Around("controllerPointcut()")
    public Object logController(ProceedingJoinPoint joinPoint) throws Throwable {
        String requestId = generateRequestId();
        long startTime = System.currentTimeMillis();

        // 获取HTTP请求信息
        ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        HttpServletRequest request = attributes != null ? attributes.getRequest() : null;

        try {
            // 记录请求开始
            logRequestStart(requestId, joinPoint, request);

            // 执行方法
            Object result = joinPoint.proceed();

            // 记录请求成功
            logRequestSuccess(requestId, joinPoint, result, startTime);

            return result;

        } catch (Exception e) {
            // 记录请求异常
            logRequestError(requestId, joinPoint, e, startTime);
            throw e;
        }
    }

    /**
     * 环绕通知：记录Service层日志
     */
    @Around("servicePointcut()")
    public Object logService(ProceedingJoinPoint joinPoint) throws Throwable {
        String methodName = joinPoint.getSignature().toShortString();
        String className = joinPoint.getTarget().getClass().getSimpleName();
        String logPrefix = String.format("[%s.%s]", className, methodName);

        long startTime = System.currentTimeMillis();

        try {
            if (log.isDebugEnabled()) {
                log.debug("{} 开始执行，参数: {}", logPrefix, Arrays.toString(joinPoint.getArgs()));
            }

            Object result = joinPoint.proceed();

            if (log.isDebugEnabled()) {
                log.debug("{} 执行成功，耗时: {}ms", logPrefix, System.currentTimeMillis() - startTime);
            }

            return result;

        } catch (Exception e) {
            log.error("{} 执行失败，耗时: {}ms，错误: {}", logPrefix, System.currentTimeMillis() - startTime, e.getMessage(), e);
            throw e;
        }
    }

    /**
     * 环绕通知：记录Repository层日志
     */
    @Around("repositoryPointcut()")
    public Object logRepository(ProceedingJoinPoint joinPoint) throws Throwable {
        String methodName = joinPoint.getSignature().toShortString();
        String className = joinPoint.getTarget().getClass().getSimpleName();
        String logPrefix = String.format("[%s.%s]", className, methodName);

        long startTime = System.currentTimeMillis();

        try {
            if (log.isTraceEnabled()) {
                log.trace("{} 开始执行，参数: {}", logPrefix, Arrays.toString(joinPoint.getArgs()));
            }

            Object result = joinPoint.proceed();

            if (log.isTraceEnabled()) {
                log.trace("{} 执行成功，耗时: {}ms", logPrefix, System.currentTimeMillis() - startTime);
            }

            return result;

        } catch (Exception e) {
            log.warn("{} 执行失败，耗时: {}ms，错误: {}", logPrefix, System.currentTimeMillis() - startTime, e.getMessage());
            throw e;
        }
    }

    /**
     * 环绕通知：记录Saga相关日志
     */
    @Around("sagaPointcut()")
    public Object logSaga(ProceedingJoinPoint joinPoint) throws Throwable {
        String methodName = joinPoint.getSignature().toShortString();
        String className = joinPoint.getTarget().getClass().getSimpleName();
        String logPrefix = String.format("[SAGA][%s.%s]", className, methodName);

        long startTime = System.currentTimeMillis();

        try {
            log.info("{} 开始执行", logPrefix);

            if (log.isDebugEnabled()) {
                log.debug("{} 参数: {}", logPrefix, Arrays.toString(joinPoint.getArgs()));
            }

            Object result = joinPoint.proceed();

            log.info("{} 执行成功，耗时: {}ms", logPrefix, System.currentTimeMillis() - startTime);

            return result;

        } catch (Exception e) {
            log.error("{} 执行失败，耗时: {}ms，错误: {}", logPrefix, System.currentTimeMillis() - startTime, e.getMessage(), e);
            throw e;
        }
    }

    // ========== 私有方法 ==========

    /**
     * 生成请求ID
     */
    private String generateRequestId() {
        return "REQ-" + System.currentTimeMillis() + "-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
    }

    /**
     * 记录请求开始
     */
    private void logRequestStart(String requestId, ProceedingJoinPoint joinPoint, HttpServletRequest request) {
        if (request == null) {
            return;
        }

        try {
            String method = request.getMethod();
            String uri = request.getRequestURI();
            String queryString = request.getQueryString();
            String remoteAddr = request.getRemoteAddr();
            String userAgent = request.getHeader("User-Agent");

            StringBuilder logMessage = new StringBuilder();
            logMessage.append("请求开始 [").append(requestId).append("] ");
            logMessage.append(method).append(" ").append(uri);
            if (queryString != null) {
                logMessage.append("?").append(queryString);
            }
            logMessage.append(" - IP: ").append(remoteAddr);
            if (userAgent != null) {
                logMessage.append(" - UA: ").append(userAgent);
            }

            log.info(logMessage.toString());

        } catch (Exception e) {
            log.warn("记录请求开始日志失败: {}", e.getMessage());
        }
    }

    /**
     * 记录请求成功
     */
    private void logRequestSuccess(String requestId, ProceedingJoinPoint joinPoint, Object result, long startTime) {
        try {
            long duration = System.currentTimeMillis() - startTime;
            String methodName = joinPoint.getSignature().getName();

            StringBuilder logMessage = new StringBuilder();
            logMessage.append("请求成功 [").append(requestId).append("] ");
            logMessage.append("方法: ").append(methodName);
            logMessage.append(" - 耗时: ").append(duration).append("ms");

            if (log.isDebugEnabled() && result != null) {
                String resultJson = toJsonSafely(result);
                logMessage.append(" - 结果: ").append(resultJson);
            }

            log.info(logMessage.toString());

        } catch (Exception e) {
            log.warn("记录请求成功日志失败: {}", e.getMessage());
        }
    }

    /**
     * 记录请求异常
     */
    private void logRequestError(String requestId, ProceedingJoinPoint joinPoint, Exception e, long startTime) {
        try {
            long duration = System.currentTimeMillis() - startTime;
            String methodName = joinPoint.getSignature().getName();

            StringBuilder logMessage = new StringBuilder();
            logMessage.append("请求异常 [").append(requestId).append("] ");
            logMessage.append("方法: ").append(methodName);
            logMessage.append(" - 耗时: ").append(duration).append("ms");
            logMessage.append(" - 错误: ").append(e.getMessage());

            log.error(logMessage.toString(), e);

        } catch (Exception ex) {
            log.warn("记录请求异常日志失败: {}", ex.getMessage());
        }
    }

    /**
     * 安全地序列化对象为JSON
     */
    private String toJsonSafely(Object obj) {
        try {
            return objectMapper.writeValueAsString(obj);
        } catch (Exception e) {
            return obj.toString();
        }
    }
}