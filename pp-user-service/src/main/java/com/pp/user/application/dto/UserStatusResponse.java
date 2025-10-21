package com.pp.user.application.dto;

import com.pp.user.domain.UserStatus;
import com.pp.user.domain.VerificationStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 用户状态响应
 *
 * @author PP Payment Platform
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserStatusResponse {

    /**
     * 响应代码
     */
    private String code;

    /**
     * 响应消息
     */
    private String message;

    /**
     * 用户ID
     */
    private String userId;

    /**
     * 用户状态
     */
    private UserStatus status;

    /**
     * 认证状态
     */
    private VerificationStatus verificationStatus;

    /**
     * 是否锁定
     */
    private Boolean locked;

    /**
     * 锁定原因
     */
    private String lockReason;

    /**
     * 是否活跃（状态为ACTIVE且未锁定）
     */
    private Boolean active;
}