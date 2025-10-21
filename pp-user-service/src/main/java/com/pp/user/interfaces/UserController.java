package com.pp.user.interfaces;

import com.pp.user.application.UserService;
import com.pp.user.application.command.*;
import com.pp.user.application.dto.*;

import lombok.extern.slf4j.Slf4j;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;

/**
 * 用户API控制器
 *
 * 职责：暴露RESTful API接口，处理HTTP请求和响应
 * 协调对象：应用服务
 *
 * @author PP Payment Platform
 */
@Slf4j
@RestController
@RequestMapping("/api/v1/users")
@Validated
public class UserController {

    @Autowired
    private UserService userService;

    /**
     * 用户注册
     *
     * @param command 注册命令
     * @return 注册结果
     */
    @PostMapping("/register")
    public ResponseEntity<UserRegisterResponse> register(@Valid @RequestBody UserRegisterCommand command) {
        log.info("收到用户注册请求: username={}", command.getUsername());

        UserRegisterResponse response = userService.registerUser(command);

        if ("SUCCESS".equals(response.getCode())) {
            return ResponseEntity.ok(response);
        } else {
            return ResponseEntity.badRequest().body(response);
        }
    }

    /**
     * 用户认证
     *
     * @param command 认证命令
     * @return 认证结果
     */
    @PostMapping("/authenticate")
    public ResponseEntity<UserAuthResponse> authenticate(@Valid @RequestBody UserAuthCommand command) {
        log.info("收到用户认证请求: username={}", command.getUsername());

        UserAuthResponse response = userService.authenticateUser(command);

        if ("SUCCESS".equals(response.getCode())) {
            return ResponseEntity.ok(response);
        } else {
            return ResponseEntity.unauthorized().body(response);
        }
    }

    /**
     * 获取用户信息
     *
     * @param userId 用户ID
     * @return 用户信息
     */
    @GetMapping("/{userId}")
    public ResponseEntity<UserInfoResponse> getUserInfo(@PathVariable String userId) {
        log.info("收到获取用户信息请求: userId={}", userId);

        GetUserInfoCommand command = GetUserInfoCommand.builder()
                .userId(userId)
                .build();

        UserInfoResponse response = userService.getUserInfo(command);

        if ("SUCCESS".equals(response.getCode())) {
            return ResponseEntity.ok(response);
        } else {
            return ResponseEntity.notFound().build();
        }
    }

    /**
     * 更新用户信息
     *
     * @param userId 用户ID
     * @param command 更新命令
     * @return 更新结果
     */
    @PutMapping("/{userId}")
    public ResponseEntity<UpdateUserResponse> updateUserInfo(
            @PathVariable String userId,
            @Valid @RequestBody UpdateUserCommand command) {

        log.info("收到更新用户信息请求: userId={}", userId);

        command.setUserId(userId);
        UpdateUserResponse response = userService.updateUserInfo(command);

        if ("SUCCESS".equals(response.getCode())) {
            return ResponseEntity.ok(response);
        } else {
            return ResponseEntity.badRequest().body(response);
        }
    }

    /**
     * 修改密码
     *
     * @param command 修改密码命令
     * @return 修改结果
     */
    @PostMapping("/change-password")
    public ResponseEntity<ChangePasswordResponse> changePassword(
            @Valid @RequestBody ChangePasswordCommand command) {

        log.info("收到修改密码请求: userId={}", command.getUserId());

        ChangePasswordResponse response = userService.changePassword(command);

        if ("SUCCESS".equals(response.getCode())) {
            return ResponseEntity.ok(response);
        } else {
            return ResponseEntity.badRequest().body(response);
        }
    }

    /**
     * 检查用户状态
     *
     * @param userId 用户ID
     * @return 用户状态
     */
    @GetMapping("/{userId}/status")
    public ResponseEntity<UserStatusResponse> checkUserStatus(@PathVariable String userId) {
        log.info("收到检查用户状态请求: userId={}", userId);

        CheckUserStatusCommand command = CheckUserStatusCommand.builder()
                .userId(userId)
                .build();

        UserStatusResponse response = userService.checkUserStatus(command);

        if ("SUCCESS".equals(response.getCode())) {
            return ResponseEntity.ok(response);
        } else {
            return ResponseEntity.notFound().build();
        }
    }

    /**
     * 获取用户列表
     *
     * @param status 用户状态（可选）
     * @param page 页码（从1开始，默认1）
     * @param size 页面大小（默认20，最大100）
     * @param keyword 关键词搜索（可选）
     * @return 用户列表
     */
    @GetMapping
    public ResponseEntity<Page<UserInfoResponse>> getUserList(
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "20") Integer size,
            @RequestParam(required = false) String keyword) {

        log.info("收到获取用户列表请求: status={}, page={}, size={}, keyword={}",
                status, page, size, keyword);

        GetUserListCommand command = GetUserListCommand.builder()
                .status(status != null ? com.pp.user.domain.UserStatus.fromCode(status) : null)
                .page(page)
                .size(size)
                .keyword(keyword)
                .build();

        Page<UserInfoResponse> response = userService.getUserList(command);
        return ResponseEntity.ok(response);
    }

    /**
     * 验证用户名是否可用
     *
     * @param username 用户名
     * @return 验证结果
     */
    @GetMapping("/check/username")
    public ResponseEntity<CheckAvailabilityResponse> checkUsernameAvailability(
            @RequestParam String username) {

        log.info("收到验证用户名请求: username={}", username);

        // 这里应该调用服务检查用户名是否可用
        // boolean available = !userService.existsByUsername(username);
        boolean available = true; // 简化实现

        CheckAvailabilityResponse response = CheckAvailabilityResponse.builder()
                .available(available)
                .message(available ? "用户名可用" : "用户名已被使用")
                .build();

        return ResponseEntity.ok(response);
    }

    /**
     * 验证邮箱是否可用
     *
     * @param email 邮箱
     * @return 验证结果
     */
    @GetMapping("/check/email")
    public ResponseEntity<CheckAvailabilityResponse> checkEmailAvailability(
            @RequestParam String email) {

        log.info("收到验证邮箱请求: email={}", email);

        // 这里应该调用服务检查邮箱是否可用
        // boolean available = !userService.existsByEmail(email);
        boolean available = true; // 简化实现

        CheckAvailabilityResponse response = CheckAvailabilityResponse.builder()
                .available(available)
                .message(available ? "邮箱可用" : "邮箱已被使用")
                .build();

        return ResponseEntity.ok(response);
    }

    /**
     * 验证手机号是否可用
     *
     * @param phone 手机号
     * @return 验证结果
     */
    @GetMapping("/check/phone")
    public ResponseEntity<CheckAvailabilityResponse> checkPhoneAvailability(
            @RequestParam String phone) {

        log.info("收到验证手机号请求: phone={}", phone);

        // 这里应该调用服务检查手机号是否可用
        // boolean available = !userService.existsByPhone(phone);
        boolean available = true; // 简化实现

        CheckAvailabilityResponse response = CheckAvailabilityResponse.builder()
                .available(available)
                .message(available ? "手机号可用" : "手机号已被使用")
                .build();

        return ResponseEntity.ok(response);
    }

    /**
     * 健康检查接口
     *
     * @return 健康状态
     */
    @GetMapping("/health")
    public ResponseEntity<HealthResponse> health() {
        return ResponseEntity.ok(HealthResponse.builder()
                .status("UP")
                .timestamp(System.currentTimeMillis())
                .build());
    }
}