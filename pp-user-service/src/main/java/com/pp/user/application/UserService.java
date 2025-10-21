package com.pp.user.application;

import com.pp.user.domain.AuthenticationResult;
import com.pp.user.domain.User;
import com.pp.user.domain.UserStatus;
import com.pp.user.domain.VerificationStatus;
import com.pp.user.domain.service.UserDomainService;
import com.pp.user.domain.repository.UserRepository;

import lombok.extern.slf4j.Slf4j;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * 用户应用服务
 *
 * 应用服务职责：处理用例编排、事务边界、外部接口适配
 * 协调对象：领域服务、仓储、外部系统
 *
 * @author PP Payment Platform
 */
@Slf4j
@Service
@Transactional
public class UserService {

    @Autowired
    private UserDomainService userDomainService;

    @Autowired
    private UserRepository userRepository;

    /**
     * 用户注册
     *
     * @param command 注册命令
     * @return 注册结果
     */
    public UserRegisterResponse registerUser(UserRegisterCommand command) {
        log.info("处理用户注册请求: username={}, email={}", command.getUsername(), command.getEmail());

        try {
            // 委托给领域服务处理注册逻辑
            User user = userDomainService.registerUser(
                    command.getUsername(),
                    command.getEmail(),
                    command.getPhone(),
                    command.getPassword(),
                    command.getRealName(),
                    command.getIdCard(),
                    command.getClientIp()
            );

            // 转换为响应DTO
            return UserRegisterResponse.builder()
                    .code("SUCCESS")
                    .message("注册成功")
                    .userId(user.getUserId())
                    .username(user.getUsername())
                    .email(user.getEmail())
                    .phone(user.getPhone())
                    .status(user.getStatus())
                    .verificationStatus(user.getVerificationStatus())
                    .createdAt(user.getCreatedAt())
                    .build();

        } catch (IllegalArgumentException e) {
            log.warn("用户注册失败，参数错误: {}", e.getMessage());
            return UserRegisterResponse.builder()
                    .code("INVALID_PARAMETER")
                    .message(e.getMessage())
                    .build();

        } catch (Exception e) {
            log.error("用户注册失败，系统错误", e);
            return UserRegisterResponse.builder()
                    .code("SYSTEM_ERROR")
                    .message("系统繁忙，请稍后重试")
                    .build();
        }
    }

    /**
     * 用户认证
     *
     * @param command 认证命令
     * @return 认证结果
     */
    public UserAuthResponse authenticateUser(UserAuthCommand command) {
        log.info("处理用户认证请求: username={}, clientIp={}", command.getUsername(), command.getClientIp());

        try {
            // 委托给领域服务处理认证逻辑
            AuthenticationResult result = userDomainService.authenticateUser(
                    command.getUsername(),
                    command.getPassword(),
                    command.getDeviceId(),
                    command.getDeviceType(),
                    command.getUserAgent(),
                    command.getClientIp()
            );

            if (result.getSuccess()) {
                // 认证成功，生成令牌（这里简化处理）
                String accessToken = generateAccessToken(result.getUserId());
                String refreshToken = generateRefreshToken(result.getUserId());

                return UserAuthResponse.builder()
                        .code("SUCCESS")
                        .message("认证成功")
                        .userId(result.getUserId())
                        .username(result.getUsername())
                        .accessToken(accessToken)
                        .refreshToken(refreshToken)
                        .expiresIn(7200) // 2小时
                        .lastLoginAt(LocalDateTime.now())
                        .build();
            } else {
                return UserAuthResponse.builder()
                        .code("AUTH_FAILED")
                        .message(result.getErrorMessage())
                        .build();
            }

        } catch (Exception e) {
            log.error("用户认证失败，系统错误", e);
            return UserAuthResponse.builder()
                    .code("SYSTEM_ERROR")
                    .message("系统繁忙，请稍后重试")
                    .build();
        }
    }

    /**
     * 获取用户信息
     *
     * @param command 查询命令
     * @return 用户信息
     */
    public UserInfoResponse getUserInfo(GetUserInfoCommand command) {
        log.info("处理获取用户信息请求: userId={}", command.getUserId());

        try {
            Optional<User> userOpt = userRepository.findById(command.getUserId());
            if (!userOpt.isPresent()) {
                return UserInfoResponse.builder()
                        .code("USER_NOT_FOUND")
                        .message("用户不存在")
                        .build();
            }

            User user = userOpt.get();

            return UserInfoResponse.builder()
                    .code("SUCCESS")
                    .message("查询成功")
                    .userId(user.getUserId())
                    .username(user.getUsername())
                    .email(user.getEmail())
                    .phone(user.getPhone())
                    .realName(user.getRealName())
                    .status(user.getStatus())
                    .verificationStatus(user.getVerificationStatus())
                    .locked(user.getLocked())
                    .lastLoginAt(user.getLastLoginAt())
                    .createdAt(user.getCreatedAt())
                    .build();

        } catch (Exception e) {
            log.error("获取用户信息失败，系统错误", e);
            return UserInfoResponse.builder()
                    .code("SYSTEM_ERROR")
                    .message("系统繁忙，请稍后重试")
                    .build();
        }
    }

    /**
     * 更新用户信息
     *
     * @param command 更新命令
     * @return 更新结果
     */
    public UpdateUserResponse updateUserInfo(UpdateUserCommand command) {
        log.info("处理更新用户信息请求: userId={}", command.getUserId());

        try {
            Optional<User> userOpt = userRepository.findById(command.getUserId());
            if (!userOpt.isPresent()) {
                return UpdateUserResponse.builder()
                        .code("USER_NOT_FOUND")
                        .message("用户不存在")
                        .build();
            }

            User user = userOpt.get();

            // 验证唯一性约束
            if (command.getEmail() != null && !command.getEmail().equals(user.getEmail())) {
                if (userRepository.existsByEmail(command.getEmail())) {
                    return UpdateUserResponse.builder()
                            .code("EMAIL_EXISTS")
                            .message("邮箱已被使用")
                            .build();
                }
            }

            if (command.getPhone() != null && !command.getPhone().equals(user.getPhone())) {
                if (userRepository.existsByPhone(command.getPhone())) {
                    return UpdateUserResponse.builder()
                            .code("PHONE_EXISTS")
                            .message("手机号已被使用")
                            .build();
                }
            }

            // 更新用户信息
            user.updateProfile(command.getEmail(), command.getPhone(), command.getRealName());
            User savedUser = userRepository.save(user);

            return UpdateUserResponse.builder()
                    .code("SUCCESS")
                    .message("更新成功")
                    .userId(savedUser.getUserId())
                    .email(savedUser.getEmail())
                    .phone(savedUser.getPhone())
                    .realName(savedUser.getRealName())
                    .updatedAt(savedUser.getUpdatedAt())
                    .build();

        } catch (Exception e) {
            log.error("更新用户信息失败，系统错误", e);
            return UpdateUserResponse.builder()
                    .code("SYSTEM_ERROR")
                    .message("系统繁忙，请稍后重试")
                    .build();
        }
    }

    /**
     * 修改密码
     *
     * @param command 修改密码命令
     * @return 修改结果
     */
    public ChangePasswordResponse changePassword(ChangePasswordCommand command) {
        log.info("处理修改密码请求: userId={}", command.getUserId());

        try {
            boolean success = userDomainService.changePassword(
                    command.getUserId(),
                    command.getOldPassword(),
                    command.getNewPassword(),
                    command.getClientIp()
            );

            if (success) {
                return ChangePasswordResponse.builder()
                        .code("SUCCESS")
                        .message("密码修改成功")
                        .build();
            } else {
                return ChangePasswordResponse.builder()
                        .code("INVALID_OLD_PASSWORD")
                        .message("原密码错误")
                        .build();
            }

        } catch (Exception e) {
            log.error("修改密码失败，系统错误", e);
            return ChangePasswordResponse.builder()
                    .code("SYSTEM_ERROR")
                    .message("系统繁忙，请稍后重试")
                    .build();
        }
    }

    /**
     * 检查用户状态
     *
     * @param command 检查命令
     * @return 检查结果
     */
    public UserStatusResponse checkUserStatus(CheckUserStatusCommand command) {
        log.info("处理检查用户状态请求: userId={}", command.getUserId());

        try {
            Optional<User> userOpt = userRepository.findById(command.getUserId());
            if (!userOpt.isPresent()) {
                return UserStatusResponse.builder()
                        .code("USER_NOT_FOUND")
                        .message("用户不存在")
                        .build();
            }

            User user = userOpt.get();

            return UserStatusResponse.builder()
                    .code("SUCCESS")
                    .message("查询成功")
                    .userId(user.getUserId())
                    .status(user.getStatus())
                    .verificationStatus(user.getVerificationStatus())
                    .locked(user.getLocked())
                    .lockReason(user.getLockReason())
                    .active(user.getStatus() == UserStatus.ACTIVE && !user.getLocked())
                    .build();

        } catch (Exception e) {
            log.error("检查用户状态失败，系统错误", e);
            return UserStatusResponse.builder()
                    .code("SYSTEM_ERROR")
                    .message("系统繁忙，请稍后重试")
                    .build();
        }
    }

    /**
     * 获取用户列表
     *
     * @param command 查询命令
     * @return 用户列表
     */
    public Page<UserInfoResponse> getUserList(GetUserListCommand command) {
        log.info("处理获取用户列表请求: status={}, page={}, size={}",
                command.getStatus(), command.getPage(), command.getSize());

        try {
            Pageable pageable = PageRequest.of(command.getPage() - 1, command.getSize());
            List<User> users;

            if (command.getStatus() != null) {
                users = userRepository.findByStatus(command.getStatus(), pageable.getPageNumber(), pageable.getPageSize());
            } else {
                users = userRepository.findByStatus(UserStatus.ACTIVE, pageable.getPageNumber(), pageable.getPageSize());
            }

            List<UserInfoResponse> userInfos = users.stream()
                    .map(this::convertToUserInfoResponse)
                    .collect(Collectors.toList());

            long total = command.getStatus() != null ?
                    userRepository.countByStatus(command.getStatus()) :
                    userRepository.countByStatus(UserStatus.ACTIVE);

            return new PageImpl<>(userInfos, pageable, total);

        } catch (Exception e) {
            log.error("获取用户列表失败，系统错误", e);
            return Page.empty();
        }
    }

    /**
     * 转换为用户信息响应
     */
    private UserInfoResponse convertToUserInfoResponse(User user) {
        return UserInfoResponse.builder()
                .code("SUCCESS")
                .message("")
                .userId(user.getUserId())
                .username(user.getUsername())
                .email(user.getEmail())
                .phone(user.getPhone())
                .realName(user.getRealName())
                .status(user.getStatus())
                .verificationStatus(user.getVerificationStatus())
                .locked(user.getLocked())
                .lastLoginAt(user.getLastLoginAt())
                .createdAt(user.getCreatedAt())
                .build();
    }

    /**
     * 生成访问令牌（简化实现）
     */
    private String generateAccessToken(String userId) {
        // 简化实现，实际应该使用JWT等技术
        return "access_token_" + userId + "_" + System.currentTimeMillis();
    }

    /**
     * 生成刷新令牌（简化实现）
     */
    private String generateRefreshToken(String userId) {
        // 简化实现，实际应该使用JWT等技术
        return "refresh_token_" + userId + "_" + System.currentTimeMillis();
    }
}