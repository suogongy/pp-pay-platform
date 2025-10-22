package com.pp.common.exception;

/**
 * 资源未找到异常
 * 用于处理资源不存在的异常情况
 *
 * @author PP Team
 * @version 1.0.0
 */
public class ResourceNotFoundException extends RuntimeException {

    private final String errorCode;
    private final String resourceType;
    private final Object resourceId;

    public ResourceNotFoundException(String resourceType, Object resourceId) {
        super(String.format("%s不存在: %s", resourceType, resourceId));
        this.errorCode = "RESOURCE_NOT_FOUND";
        this.resourceType = resourceType;
        this.resourceId = resourceId;
    }

    public ResourceNotFoundException(String resourceType, Object resourceId, String message) {
        super(message);
        this.errorCode = "RESOURCE_NOT_FOUND";
        this.resourceType = resourceType;
        this.resourceId = resourceId;
    }

    public ResourceNotFoundException(String resourceType, Object resourceId, Throwable cause) {
        super(String.format("%s不存在: %s", resourceType, resourceId), cause);
        this.errorCode = "RESOURCE_NOT_FOUND";
        this.resourceType = resourceType;
        this.resourceId = resourceId;
    }

    public ResourceNotFoundException(String errorCode, String resourceType, Object resourceId, String message) {
        super(message);
        this.errorCode = errorCode;
        this.resourceType = resourceType;
        this.resourceId = resourceId;
    }

    public String getErrorCode() {
        return errorCode;
    }

    public String getResourceType() {
        return resourceType;
    }

    public Object getResourceId() {
        return resourceId;
    }
}