package com.pp.user.domain;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

/**
 * 用户账户已锁定事件
 *
 * @author PP Payment Platform
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
public class UserAccountLocked extends DomainEvent {

    /**
     * 用户ID
     */
    private String userId;

    /**
     * 锁定原因
     */
    private String reason;

    /**
     * 锁定时间
     */
    private LocalDateTime lockedAt;

    /**
     * 锁定到期时间
     */
    private LocalDateTime lockExpireAt;

    @Override
    public String getEventType() {
        return "UserAccountLocked";
    }
}