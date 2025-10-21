package com.pp.user.interfaces.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 检查可用性响应
 *
 * @author PP Payment Platform
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CheckAvailabilityResponse {

    /**
     * 是否可用
     */
    private Boolean available;

    /**
     * 消息
     */
    private String message;
}