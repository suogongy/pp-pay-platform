package com.pp.common.exception;

/**
 * 服务不可用异常
 * 用于处理服务不可用的异常情况
 *
 * @author PP Team
 * @version 1.0.0
 */
public class ServiceUnavailableException extends RuntimeException {

    private final String errorCode;
    private final String serviceName;

    public ServiceUnavailableException(String serviceName) {
        super(String.format("服务不可用: %s", serviceName));
        this.errorCode = "SERVICE_UNAVAILABLE";
        this.serviceName = serviceName;
    }

    public ServiceUnavailableException(String serviceName, String message) {
        super(message);
        this.errorCode = "SERVICE_UNAVAILABLE";
        this.serviceName = serviceName;
    }

    public ServiceUnavailableException(String serviceName, Throwable cause) {
        super(String.format("服务不可用: %s", serviceName), cause);
        this.errorCode = "SERVICE_UNAVAILABLE";
        this.serviceName = serviceName;
    }

    public ServiceUnavailableException(String errorCode, String serviceName, String message) {
        super(message);
        this.errorCode = errorCode;
        this.serviceName = serviceName;
    }

    public ServiceUnavailableException(String errorCode, String serviceName, String message, Throwable cause) {
        super(message, cause);
        this.errorCode = errorCode;
        this.serviceName = serviceName;
    }

    public String getErrorCode() {
        return errorCode;
    }

    public String getServiceName() {
        return serviceName;
    }
}