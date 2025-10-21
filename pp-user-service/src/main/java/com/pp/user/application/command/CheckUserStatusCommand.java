package com.pp.user.application.command;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import javax.validation.constraints.NotBlank;

/**
 * 检查用户状态命令
 *
 * @author PP Payment Platform
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CheckUserStatusCommand {

    /**
     * 用户ID
     */
    @NotBlank(message = "用户ID不能为空")
    private String userId;
}