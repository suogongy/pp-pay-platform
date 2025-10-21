package com.pp.user.domain;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

/**
 * 认证失败事件
 *
 * @author PP Payment Platform
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
public class AuthenticationFailed extends DomainEvent {

    /**
     * 用户ID
     */
    private String userId;

    /**
     * 失败原因
     */
    private String failureReason;

    /**
     * 客户端IP
     */
    private String clientIp;

    /**
     * 设备ID
     */
    private String deviceId;

    /**
     * 失败时间
     */
    private LocalDateTime failedAt;

    @Override
    public String getEventType() {
        return "AuthenticationFailed";
    }
}