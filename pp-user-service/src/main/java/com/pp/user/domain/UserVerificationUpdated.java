package com.pp.user.domain;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

/**
 * 用户认证状态已更新事件
 *
 * @author PP Payment Platform
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
public class UserVerificationUpdated extends DomainEvent {

    /**
     * 用户ID
     */
    private String userId;

    /**
     * 认证状态
     */
    private VerificationStatus verificationStatus;

    /**
     * 更新时间
     */
    private LocalDateTime updatedAt;

    @Override
    public String getEventType() {
        return "UserVerificationUpdated";
    }
}