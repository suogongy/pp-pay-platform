package com.pp.merchant.controller;

import com.pp.common.core.result.Result;
import com.pp.common.dto.merchant.MerchantDTO;
import com.pp.merchant.service.MerchantService;
import com.pp.merchant.service.ApiKeyService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;
import javax.validation.constraints.Min;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.util.List;

/**
 * 商户管理控制器
 *
 * @author PP Team
 * @version 1.0.0
 */
@Slf4j
@RestController
@RequestMapping("/api/merchant")
@RequiredArgsConstructor
@Validated
public class MerchantController {

    private final MerchantService merchantService;
    private final ApiKeyService apiKeyService;

    /**
     * 根据ID查询商户
     */
    @GetMapping("/{merchantId}")
    @PreAuthorize("hasRole('ADMIN')")
    public Result<MerchantDTO> getMerchant(@PathVariable @NotNull Long merchantId) {
        log.info("查询商户, merchantId: {}", merchantId);
        return merchantService.getMerchantById(merchantId);
    }

    /**
     * 根据商户编号查询商户
     */
    @GetMapping("/no/{merchantNo}")
    @PreAuthorize("hasRole('ADMIN')")
    public Result<MerchantDTO> getMerchantByNo(@PathVariable @NotBlank String merchantNo) {
        log.info("查询商户, merchantNo: {}", merchantNo);
        return merchantService.getMerchantByNo(merchantNo);
    }

    /**
     * 分页查询商户列表
     */
    @GetMapping("/list")
    @PreAuthorize("hasRole('ADMIN')")
    public Result<List<MerchantDTO>> listMerchants(
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "1") @Min(1) Integer pageNum,
            @RequestParam(defaultValue = "20") @Min(1) Integer pageSize) {
        log.info("查询商户列表, status: {}, pageNum: {}, pageSize: {}", status, pageNum, pageSize);
        return merchantService.listMerchants(status, pageNum, pageSize);
    }

    /**
     * 更新商户信息
     */
    @PutMapping("/{merchantId}")
    @PreAuthorize("hasRole('ADMIN')")
    public Result<MerchantDTO> updateMerchant(
            @PathVariable @NotNull Long merchantId,
            @RequestBody @Valid MerchantDTO merchantDTO) {
        log.info("更新商户信息, merchantId: {}, merchantName: {}",
                merchantId, merchantDTO.getMerchantName());
        merchantDTO.setMerchantId(merchantId);
        return merchantService.updateMerchant(merchantId, merchantDTO);
    }

    /**
     * 激活商户
     */
    @PostMapping("/{merchantId}/activate")
    @PreAuthorize("hasRole('ADMIN')")
    public Result<Boolean> activateMerchant(@PathVariable @NotNull Long merchantId) {
        log.info("激活商户, merchantId: {}", merchantId);
        return merchantService.activateMerchant(merchantId, "ADMIN_USER");
    }

    /**
     * 暂停商户
     */
    @PostMapping("/{merchantId}/suspend")
    @PreAuthorize("hasRole('ADMIN')")
    public Result<Boolean> suspendMerchant(
            @PathVariable @NotNull Long merchantId,
            @RequestBody @Valid SuspendMerchantRequest request) {
        log.info("暂停商户, merchantId: {}, reason: {}", merchantId, request.getReason());
        return merchantService.suspendMerchant(merchantId, request.getReason(), "ADMIN_USER");
    }

    /**
     * 调整交易限额
     */
    @PostMapping("/{merchantId}/adjust-limits")
    @PreAuthorize("hasRole('ADMIN')")
    public Result<Boolean> adjustLimits(
            @PathVariable @NotNull Long merchantId,
            @RequestBody @Valid AdjustLimitsRequest request) {
        log.info("调整商户限额, merchantId: {}, dailyLimit: {}, singleLimit: {}",
                merchantId, request.getDailyLimit(), request.getSingleLimit());
        return merchantService.adjustLimits(merchantId, request.getDailyLimit(),
                request.getSingleLimit(), "ADMIN_USER");
    }

    /**
     * 创建API密钥
     */
    @PostMapping("/{merchantId}/api-keys")
    @PreAuthorize("hasRole('ADMIN')")
    public Result<ApiKeyService.ApiKeyInfo> createApiKey(
            @PathVariable @NotNull Long merchantId,
            @RequestBody @Valid CreateApiKeyRequest request) {
        log.info("创建API密钥, merchantId: {}, keyType: {}", merchantId, request.getKeyType());
        return apiKeyService.createApiKey(merchantId, request.getKeyType(),
                request.getPermissions(), request.getRateLimit(),
                request.getIpWhitelist(), request.getExpiresAt());
    }

    /**
     * 查询商户API密钥列表
     */
    @GetMapping("/{merchantId}/api-keys")
    @PreAuthorize("hasRole('ADMIN')")
    public Result<List<ApiKeyService.ApiKeyInfo>> getApiKeys(
            @PathVariable @NotNull Long merchantId,
            @RequestParam(required = false) String status) {
        log.info("查询商户API密钥列表, merchantId: {}, status: {}", merchantId, status);
        // TODO: 实现API密钥列表查询
        return Result.success();
    }

    /**
     * 撤销API密钥
     */
    @DeleteMapping("/api-keys/{apiKey}/revoke")
    @PreAuthorize("hasRole('ADMIN')")
    public Result<Boolean> revokeApiKey(
            @PathVariable @NotBlank String apiKey,
            @RequestBody @Valid RevokeApiKeyRequest request) {
        log.info("撤销API密钥, apiKey: {}, reason: {}", apiKey, request.getReason());
        return apiKeyService.revokeApiKey(apiKey, request.getReason());
    }

    /**
     * 暂停商户请求
     */
    @lombok.Data
    public static class SuspendMerchantRequest {
        @NotBlank(message = "暂停原因不能为空")
        private String reason;
    }

    /**
     * 调整限额请求
     */
    @lombok.Data
    public static class AdjustLimitsRequest {
        @NotNull(message = "日限额不能为空")
        private BigDecimal dailyLimit;

        @NotNull(message = "单笔限额不能为空")
        private BigDecimal singleLimit;
    }

    /**
     * 创建API密钥请求
     */
    @lombok.Data
    public static class CreateApiKeyRequest {
        @NotNull(message = "密钥类型不能为空")
        private ApiKeyService.ApiKeyRepository.KeyType keyType;

        private String permissions;
        private Integer rateLimit;
        private String ipWhitelist;
        private java.time.LocalDateTime expiresAt;
    }

    /**
     * 撤销API密钥请求
     */
    @lombok.Data
    public static class RevokeApiKeyRequest {
        @NotBlank(message = "撤销原因不能为空")
        private String reason;
    }
}