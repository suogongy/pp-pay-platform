package com.pp.common.core.audit;

import lombok.Data;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 审计日志实体
 *
 * @author PP Team
 * @version 1.0.0
 */
@Data
public class AuditLog implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 日志ID
     */
    private String logId;

    /**
     * 链路追踪ID
     */
    private String traceId;

    /**
     * 操作者类型
     */
    private String operatorType;

    /**
     * 操作者ID
     */
    private String operatorId;

    /**
     * 操作者名称
     */
    private String operatorName;

    /**
     * 操作类型
     */
    private String operation;

    /**
     * 资源类型
     */
    private String resourceType;

    /**
     * 资源ID
     */
    private String resourceId;

    /**
     * 操作描述
     */
    private String operationDesc;

    /**
     * 变更前数据
     */
    private String beforeData;

    /**
     * 变更后数据
     */
    private String afterData;

    /**
     * 请求参数
     */
    private String requestParams;

    /**
     * 客户端IP
     */
    private String clientIp;

    /**
     * 用户代理
     */
    private String userAgent;

    /**
     * 服务名称
     */
    private String serviceName;

    /**
     * 方法名称
     */
    private String methodName;

    /**
     * 操作结果
     */
    private String result;

    /**
     * 错误码
     */
    private String errorCode;

    /**
     * 错误信息
     */
    private String errorMessage;

    /**
     * 创建时间
     */
    private LocalDateTime createdAt;

    /**
     * 执行耗时(毫秒)
     */
    private Long durationMs;
}