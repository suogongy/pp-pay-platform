package com.pp.gateway.controller;

import com.pp.common.dto.ApiResponse;
import com.pp.common.dto.auth.LoginRequest;
import com.pp.common.dto.auth.LoginResponse;
import com.pp.common.dto.auth.RegisterRequest;
import com.pp.common.dto.auth.RegisterResponse;
import com.pp.common.dto.auth.RefreshTokenRequest;
import com.pp.common.dto.auth.TokenValidationResponse;
import com.pp.common.dto.user.UserInfoResponse;
import com.pp.user.service.UserService;
import com.pp.user.service.TokenService;
import lombok.extern.slf4j.Slf4j;
import org.apache.dubbo.config.annotation.DubboReference;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import javax.validation.Valid;

/**
 * 认证控制器
 *
 * 处理用户注册、登录、令牌刷新等认证相关请求
 *
 * @author PP Payment Platform
 */
@Slf4j
@RestController
@RequestMapping("/api/auth")
@Validated
public class AuthController {

    @DubboReference
    private UserService userService;

    @Autowired
    private TokenService tokenService;

    /**
     * 用户注册
     *
     * @param registerRequest 注册请求
     * @param request HTTP请求
     * @return 注册响应
     */
    @PostMapping("/register")
    public ResponseEntity<ApiResponse<RegisterResponse>> register(
            @Valid @RequestBody RegisterRequest registerRequest,
            HttpServletRequest request) {

        log.info("用户注册请求: username={}, email={}",
                registerRequest.getUsername(), registerRequest.getEmail());

        try {
            String clientIp = getClientIp(request);
            String userAgent = request.getHeader("User-Agent");

            // 调用用户服务进行注册
            RegisterResponse response = userService.register(registerRequest, clientIp, userAgent);

            return ResponseEntity.ok(ApiResponse.success(response));

        } catch (Exception e) {
            log.error("用户注册失败", e);
            return ResponseEntity.badRequest()
                    .body(ApiResponse.error(e.getMessage()));
        }
    }

    /**
     * 用户登录
     *
     * @param loginRequest 登录请求
     * @param request HTTP请求
     * @return 登录响应
     */
    @PostMapping("/login")
    public ResponseEntity<ApiResponse<LoginResponse>> login(
            @Valid @RequestBody LoginRequest loginRequest,
            HttpServletRequest request) {

        log.info("用户登录请求: username={}", loginRequest.getUsername());

        try {
            String clientIp = getClientIp(request);
            String userAgent = request.getHeader("User-Agent");

            // 调用用户服务进行登录认证
            LoginResponse response = userService.login(loginRequest, clientIp, userAgent);

            return ResponseEntity.ok(ApiResponse.success(response));

        } catch (Exception e) {
            log.error("用户登录失败", e);
            return ResponseEntity.badRequest()
                    .body(ApiResponse.error(e.getMessage()));
        }
    }

    /**
     * 刷新访问令牌
     *
     * @param refreshTokenRequest 刷新令牌请求
     * @return 令牌响应
     */
    @PostMapping("/refresh")
    public ResponseEntity<ApiResponse<LoginResponse>> refreshToken(
            @Valid @RequestBody RefreshTokenRequest refreshTokenRequest) {

        log.debug("刷新令牌请求");

        try {
            // 验证刷新令牌并生成新的令牌对
            TokenService.TokenPair newTokenPair = tokenService.refreshAccessToken(
                    refreshTokenRequest.getRefreshToken());

            if (newTokenPair == null) {
                return ResponseEntity.badRequest()
                        .body(ApiResponse.error("刷新令牌无效或已过期"));
            }

            LoginResponse response = LoginResponse.builder()
                    .accessToken(newTokenPair.getAccessToken())
                    .refreshToken(newTokenPair.getRefreshToken())
                    .tokenType(newTokenPair.getTokenType())
                    .expiresIn(newTokenPair.getExpiresIn())
                    .build();

            return ResponseEntity.ok(ApiResponse.success(response));

        } catch (Exception e) {
            log.error("刷新令牌失败", e);
            return ResponseEntity.badRequest()
                    .body(ApiResponse.error("令牌刷新失败"));
        }
    }

    /**
     * 验证令牌
     *
     * @param token 令牌
     * @return 验证结果
     */
    @GetMapping("/validate")
    public ResponseEntity<ApiResponse<TokenValidationResponse>> validateToken(
            @RequestHeader("Authorization") String token) {

        log.debug("令牌验证请求");

        try {
            TokenService.TokenValidationResult result = tokenService.validateToken(token);

            TokenValidationResponse response = TokenValidationResponse.builder()
                    .valid(result.isValid())
                    .userId(result.getUserId())
                    .username(result.getUsername())
                    .tokenType(result.getTokenType())
                    .expired(result.isExpired())
                    .message(result.getMessage())
                    .build();

            return ResponseEntity.ok(ApiResponse.success(response));

        } catch (Exception e) {
            log.error("令牌验证失败", e);
            return ResponseEntity.badRequest()
                    .body(ApiResponse.error("令牌验证失败"));
        }
    }

    /**
     * 用户登出
     *
     * @param request HTTP请求
     * @return 登出响应
     */
    @PostMapping("/logout")
    public ResponseEntity<ApiResponse<String>> logout(HttpServletRequest request) {
        log.debug("用户登出请求");

        try {
            String token = extractTokenFromRequest(request);
            if (token != null) {
                // 验证令牌获取用户信息
                TokenService.TokenValidationResult result = tokenService.validateToken(token);
                if (result.isValid()) {
                    String clientIp = getClientIp(request);
                    String userAgent = request.getHeader("User-Agent");

                    // 调用用户服务记录登出
                    userService.logout(result.getUserId(), clientIp, userAgent);
                }
            }

            return ResponseEntity.ok(ApiResponse.success("登出成功"));

        } catch (Exception e) {
            log.error("用户登出失败", e);
            return ResponseEntity.badRequest()
                    .body(ApiResponse.error("登出失败"));
        }
    }

    /**
     * 获取当前用户信息
     *
     * @param request HTTP请求
     * @return 用户信息
     */
    @GetMapping("/me")
    public ResponseEntity<ApiResponse<UserInfoResponse>> getCurrentUser(
            HttpServletRequest request) {

        log.debug("获取当前用户信息请求");

        try {
            String token = extractTokenFromRequest(request);
            if (token == null) {
                return ResponseEntity.badRequest()
                        .body(ApiResponse.error("缺少认证令牌"));
            }

            String userId = tokenService.extractUserId(token);
            if (userId == null) {
                return ResponseEntity.badRequest()
                        .body(ApiResponse.error("无效的认证令牌"));
            }

            UserInfoResponse userInfo = userService.getUserInfo(userId);

            return ResponseEntity.ok(ApiResponse.success(userInfo));

        } catch (Exception e) {
            log.error("获取用户信息失败", e);
            return ResponseEntity.badRequest()
                    .body(ApiResponse.error("获取用户信息失败"));
        }
    }

    /**
     * 检查用户名是否可用
     *
     * @param username 用户名
     * @return 检查结果
     */
    @GetMapping("/check-username")
    public ResponseEntity<ApiResponse<Boolean>> checkUsernameAvailability(
            @RequestParam String username) {

        log.debug("检查用户名可用性: username={}", username);

        try {
            boolean available = userService.isUsernameAvailable(username);
            return ResponseEntity.ok(ApiResponse.success(available));

        } catch (Exception e) {
            log.error("检查用户名可用性失败", e);
            return ResponseEntity.badRequest()
                    .body(ApiResponse.error("检查用户名失败"));
        }
    }

    /**
     * 检查邮箱是否可用
     *
     * @param email 邮箱
     * @return 检查结果
     */
    @GetMapping("/check-email")
    public ResponseEntity<ApiResponse<Boolean>> checkEmailAvailability(
            @RequestParam String email) {

        log.debug("检查邮箱可用性: email={}", email);

        try {
            boolean available = userService.isEmailAvailable(email);
            return ResponseEntity.ok(ApiResponse.success(available));

        } catch (Exception e) {
            log.error("检查邮箱可用性失败", e);
            return ResponseEntity.badRequest()
                    .body(ApiResponse.error("检查邮箱失败"));
        }
    }

    /**
     * 检查手机号是否可用
     *
     * @param phone 手机号
     * @return 检查结果
     */
    @GetMapping("/check-phone")
    public ResponseEntity<ApiResponse<Boolean>> checkPhoneAvailability(
            @RequestParam String phone) {

        log.debug("检查手机号可用性: phone={}", phone);

        try {
            boolean available = userService.isPhoneAvailable(phone);
            return ResponseEntity.ok(ApiResponse.success(available));

        } catch (Exception e) {
            log.error("检查手机号可用性失败", e);
            return ResponseEntity.badRequest()
                    .body(ApiResponse.error("检查手机号失败"));
        }
    }

    /**
     * 从请求中提取令牌
     *
     * @param request HTTP请求
     * @return 令牌字符串
     */
    private String extractTokenFromRequest(HttpServletRequest request) {
        String bearerToken = request.getHeader("Authorization");
        if (bearerToken != null && bearerToken.startsWith("Bearer ")) {
            return bearerToken.substring(7);
        }
        return null;
    }

    /**
     * 获取客户端IP地址
     *
     * @param request HTTP请求
     * @return 客户端IP
     */
    private String getClientIp(HttpServletRequest request) {
        String xForwardedFor = request.getHeader("X-Forwarded-For");
        if (xForwardedFor != null && !xForwardedFor.isEmpty() && !"unknown".equalsIgnoreCase(xForwardedFor)) {
            return xForwardedFor.split(",")[0].trim();
        }

        String xRealIp = request.getHeader("X-Real-IP");
        if (xRealIp != null && !xRealIp.isEmpty() && !"unknown".equalsIgnoreCase(xRealIp)) {
            return xRealIp;
        }

        return request.getRemoteAddr();
    }
}