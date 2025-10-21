package com.pp.user.domain.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * 用户审计日志服务
 *
 * 负责记录用户相关的审计日志，包括登录、注册、操作等
 *
 * @author PP Payment Platform
 */
@Slf4j
@Service
public class UserAuditService {

    @Autowired
    private ObjectMapper objectMapper;

    /**
     * 记录用户注册审计日志
     *
     * @param userId 用户ID
     * @param username 用户名
     * @param email 邮箱
     * @param phone 手机号
     * @param clientIp 客户端IP
     * @param userAgent 用户代理
     */
    public void logUserRegistration(String userId, String username, String email,
                                   String phone, String clientIp, String userAgent) {
        try {
            AuditLogEntry auditLog = AuditLogEntry.builder()
                    .logId(UUID.randomUUID().toString())
                    .eventType(AuditEventType.USER_REGISTRATION)
                    .userId(userId)
                    .description(String.format("用户注册: %s (%s)", username, email))
                    .clientIp(clientIp)
                    .userAgent(userAgent)
                    .timestamp(LocalDateTime.now())
                    .build();

            Map<String, Object> details = new HashMap<>();
            details.put("username", username);
            details.put("email", email);
            details.put("phone", phone);
            auditLog.setDetails(details);

            writeAuditLog(auditLog);

        } catch (Exception e) {
            log.error("记录用户注册审计日志失败", e);
        }
    }

    /**
     * 记录用户登录审计日志
     *
     * @param userId 用户ID
     * @param username 用户名
     * @param loginResult 登录结果
     * @param clientIp 客户端IP
     * @param userAgent 用户代理
     * @param failureReason 失败原因（登录失败时）
     */
    public void logUserLogin(String userId, String username, boolean loginResult,
                           String clientIp, String userAgent, String failureReason) {
        try {
            AuditEventType eventType = loginResult ?
                    AuditEventType.USER_LOGIN_SUCCESS : AuditEventType.USER_LOGIN_FAILURE;

            String description = loginResult ?
                    String.format("用户登录成功: %s", username) :
                    String.format("用户登录失败: %s - %s", username, failureReason);

            AuditLogEntry auditLog = AuditLogEntry.builder()
                    .logId(UUID.randomUUID().toString())
                    .eventType(eventType)
                    .userId(userId)
                    .description(description)
                    .clientIp(clientIp)
                    .userAgent(userAgent)
                    .timestamp(LocalDateTime.now())
                    .build();

            Map<String, Object> details = new HashMap<>();
            details.put("username", username);
            details.put("loginResult", loginResult);
            if (!loginResult && failureReason != null) {
                details.put("failureReason", failureReason);
            }
            auditLog.setDetails(details);

            writeAuditLog(auditLog);

        } catch (Exception e) {
            log.error("记录用户登录审计日志失败", e);
        }
    }

    /**
     * 记录用户登出审计日志
     *
     * @param userId 用户ID
     * @param username 用户名
     * @param clientIp 客户端IP
     * @param userAgent 用户代理
     */
    public void logUserLogout(String userId, String username, String clientIp, String userAgent) {
        try {
            AuditLogEntry auditLog = AuditLogEntry.builder()
                    .logId(UUID.randomUUID().toString())
                    .eventType(AuditEventType.USER_LOGOUT)
                    .userId(userId)
                    .description(String.format("用户登出: %s", username))
                    .clientIp(clientIp)
                    .userAgent(userAgent)
                    .timestamp(LocalDateTime.now())
                    .build();

            Map<String, Object> details = new HashMap<>();
            details.put("username", username);
            auditLog.setDetails(details);

            writeAuditLog(auditLog);

        } catch (Exception e) {
            log.error("记录用户登出审计日志失败", e);
        }
    }

    /**
     * 记录用户信息修改审计日志
     *
     * @param userId 用户ID
     * @param username 用户名
     * @param operation 操作类型
     * @param oldValue 旧值
     * @param newValue 新值
     * @param clientIp 客户端IP
     * @param userAgent 用户代理
     */
    public void logUserProfileUpdate(String userId, String username, String operation,
                                    Object oldValue, Object newValue, String clientIp, String userAgent) {
        try {
            AuditLogEntry auditLog = AuditLogEntry.builder()
                    .logId(UUID.randomUUID().toString())
                    .eventType(AuditEventType.USER_PROFILE_UPDATE)
                    .userId(userId)
                    .description(String.format("用户信息修改: %s - %s", username, operation))
                    .clientIp(clientIp)
                    .userAgent(userAgent)
                    .timestamp(LocalDateTime.now())
                    .build();

            Map<String, Object> details = new HashMap<>();
            details.put("username", username);
            details.put("operation", operation);
            if (oldValue != null) {
                details.put("oldValue", oldValue);
            }
            if (newValue != null) {
                details.put("newValue", newValue);
            }
            auditLog.setDetails(details);

            writeAuditLog(auditLog);

        } catch (Exception e) {
            log.error("记录用户信息修改审计日志失败", e);
        }
    }

    /**
     * 记录用户密码修改审计日志
     *
     * @param userId 用户ID
     * @param username 用户名
     * @param changeType 修改类型（USER_INITIATED, ADMIN_RESET, FORCED_CHANGE）
     * @param clientIp 客户端IP
     * @param userAgent 用户代理
     */
    public void logPasswordChange(String userId, String username, String changeType,
                                 String clientIp, String userAgent) {
        try {
            AuditLogEntry auditLog = AuditLogEntry.builder()
                    .logId(UUID.randomUUID().toString())
                    .eventType(AuditEventType.PASSWORD_CHANGE)
                    .userId(userId)
                    .description(String.format("密码修改: %s - %s", username, changeType))
                    .clientIp(clientIp)
                    .userAgent(userAgent)
                    .timestamp(LocalDateTime.now())
                    .build();

            Map<String, Object> details = new HashMap<>();
            details.put("username", username);
            details.put("changeType", changeType);
            auditLog.setDetails(details);

            writeAuditLog(auditLog);

        } catch (Exception e) {
            log.error("记录密码修改审计日志失败", e);
        }
    }

    /**
     * 记录用户状态变更审计日志
     *
     * @param userId 用户ID
     * @param username 用户名
     * @param oldStatus 旧状态
     * @param newStatus 新状态
     * @param reason 变更原因
     * @param operatorId 操作人ID
     * @param clientIp 客户端IP
     * @param userAgent 用户代理
     */
    public void logUserStatusChange(String userId, String username, String oldStatus,
                                   String newStatus, String reason, String operatorId,
                                   String clientIp, String userAgent) {
        try {
            AuditLogEntry auditLog = AuditLogEntry.builder()
                    .logId(UUID.randomUUID().toString())
                    .eventType(AuditEventType.USER_STATUS_CHANGE)
                    .userId(userId)
                    .operatorId(operatorId)
                    .description(String.format("用户状态变更: %s - %s -> %s", username, oldStatus, newStatus))
                    .clientIp(clientIp)
                    .userAgent(userAgent)
                    .timestamp(LocalDateTime.now())
                    .build();

            Map<String, Object> details = new HashMap<>();
            details.put("username", username);
            details.put("oldStatus", oldStatus);
            details.put("newStatus", newStatus);
            if (reason != null) {
                details.put("reason", reason);
            }
            auditLog.setDetails(details);

            writeAuditLog(auditLog);

        } catch (Exception e) {
            log.error("记录用户状态变更审计日志失败", e);
        }
    }

    /**
     * 记录用户安全相关审计日志
     *
     * @param userId 用户ID
     * @param username 用户名
     * @param securityEvent 安全事件类型
     * @param description 描述
     * @param details 详细信息
     * @param clientIp 客户端IP
     * @param userAgent 用户代理
     */
    public void logSecurityEvent(String userId, String username, String securityEvent,
                                String description, Map<String, Object> details,
                                String clientIp, String userAgent) {
        try {
            AuditLogEntry auditLog = AuditLogEntry.builder()
                    .logId(UUID.randomUUID().toString())
                    .eventType(AuditEventType.SECURITY_EVENT)
                    .userId(userId)
                    .description(String.format("安全事件: %s - %s", username, description))
                    .clientIp(clientIp)
                    .userAgent(userAgent)
                    .timestamp(LocalDateTime.now())
                    .severity(AuditSeverity.HIGH)
                    .build();

            Map<String, Object> eventDetails = new HashMap<>();
            eventDetails.put("username", username);
            eventDetails.put("securityEvent", securityEvent);
            if (details != null) {
                eventDetails.putAll(details);
            }
            auditLog.setDetails(eventDetails);

            writeAuditLog(auditLog);

        } catch (Exception e) {
            log.error("记录用户安全审计日志失败", e);
        }
    }

    /**
     * 写入审计日志
     *
     * @param auditLog 审计日志条目
     */
    private void writeAuditLog(AuditLogEntry auditLog) {
        try {
            String logJson = objectMapper.writeValueAsString(auditLog);
            log.info("AUDIT_LOG: {}", logJson);

            // 这里可以扩展为写入数据库、消息队列或其他存储系统
            // 例如：发送到RocketMQ主题用于异步处理
            // 或写入专门的审计日志表

        } catch (JsonProcessingException e) {
            log.error("审计日志序列化失败", e);
        }
    }

    /**
     * 审计事件类型
     */
    public enum AuditEventType {
        USER_REGISTRATION,      // 用户注册
        USER_LOGIN_SUCCESS,     // 用户登录成功
        USER_LOGIN_FAILURE,     // 用户登录失败
        USER_LOGOUT,           // 用户登出
        USER_PROFILE_UPDATE,   // 用户信息修改
        PASSWORD_CHANGE,       // 密码修改
        USER_STATUS_CHANGE,    // 用户状态变更
        SECURITY_EVENT,        // 安全事件
        ADMIN_OPERATION,       // 管理员操作
        DATA_ACCESS,           // 数据访问
        SYSTEM_OPERATION       // 系统操作
    }

    /**
     * 审计严重级别
     */
    public enum AuditSeverity {
        LOW,     // 低
        MEDIUM,  // 中
        HIGH,    // 高
        CRITICAL // 严重
    }

    /**
     * 审计日志条目
     */
    @lombok.Builder
    @lombok.Data
    public static class AuditLogEntry {
        private String logId;                    // 日志ID
        private AuditEventType eventType;        // 事件类型
        private String userId;                   // 用户ID
        private String operatorId;               // 操作人ID
        private String description;              // 描述
        private Map<String, Object> details;     // 详细信息
        private String clientIp;                 // 客户端IP
        private String userAgent;                // 用户代理
        private LocalDateTime timestamp;         // 时间戳
        private AuditSeverity severity;          // 严重级别
        private String sessionId;                // 会话ID
        private String requestId;                // 请求ID
    }
}