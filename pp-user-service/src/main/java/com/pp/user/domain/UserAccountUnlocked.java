package com.pp.user.domain;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

/**
 * 用户账户已解锁事件
 *
 * @author PP Payment Platform
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
public class UserAccountUnlocked extends DomainEvent {

    /**
     * 用户ID
     */
    private String userId;

    /**
     * 解锁时间
     */
    private LocalDateTime unlockedAt;

    @Override
    public String getEventType() {
        return "UserAccountUnlocked";
    }
}