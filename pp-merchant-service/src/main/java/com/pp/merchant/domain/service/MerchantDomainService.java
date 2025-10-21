package com.pp.merchant.domain.service;

import com.pp.merchant.domain.Merchant;
import com.pp.merchant.domain.MerchantApplication;
import com.pp.merchant.domain.ApiKey;
import com.pp.merchant.domain.repository.MerchantRepository;
import com.pp.merchant.domain.repository.MerchantApplicationRepository;
import com.pp.merchant.domain.repository.ApiKeyRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 商户领域服务
 *
 * 处理复杂的商户业务逻辑，包括商户注册、审核、激活等
 *
 * @author PP Payment Platform
 */
@Slf4j
@Service
public class MerchantDomainService {

    @Autowired
    private MerchantRepository merchantRepository;

    @Autowired
    private MerchantApplicationRepository applicationRepository;

    @Autowired
    private ApiKeyRepository apiKeyRepository;

    /**
     * 处理商户申请并创建商户
     *
     * @param application 商户申请
     * @param createdBy 创建人
     * @return 创建的商户
     */
    public Merchant createMerchantFromApplication(MerchantApplication application, String createdBy) {
        log.info("从申请创建商户: applicationId={}, merchantName={}",
                application.getApplicationId(), application.getMerchantName());

        // 检查商户名称是否重复
        if (merchantRepository.existsByMerchantName(application.getMerchantName())) {
            throw new IllegalArgumentException("商户名称已存在");
        }

        // 检查营业执照是否重复
        if (merchantRepository.existsByBusinessLicense(application.getBusinessLicense())) {
            throw new IllegalArgumentException("营业执照号已存在");
        }

        // 创建商户
        Merchant merchant = Merchant.create(
                application.getMerchantName(),
                application.getBusinessLicense(),
                application.getContactPerson(),
                application.getContactPhone(),
                application.getContactEmail(),
                application.getBusinessAddress()
        );

        merchant.setCreatedBy(createdBy);

        // 保存商户
        merchant = merchantRepository.save(merchant);

        log.info("商户创建成功: merchantId={}, merchantNo={}",
                merchant.getMerchantId(), merchant.getMerchantNo());

        return merchant;
    }

    /**
     * 审核商户申请
     *
     * @param applicationId 申请ID
     * @param reviewerId 审核人ID
     * @param approved 是否通过
     * @param comment 审核意见
     * @return 处理结果
     */
    public MerchantApplication reviewApplication(Long applicationId, String reviewerId,
                                               boolean approved, String comment) {
        log.info("审核商户申请: applicationId={}, reviewerId={}, approved={}",
                applicationId, reviewerId, approved);

        MerchantApplication application = applicationRepository.findById(applicationId)
                .orElseThrow(() -> new IllegalArgumentException("商户申请不存在"));

        if (approved) {
            // 审核通过，创建商户
            application.approve(reviewerId, comment);

            // 创建商户
            Merchant merchant = createMerchantFromApplication(application, reviewerId);

            // 激活商户
            merchant.activate(reviewerId);
            merchantRepository.save(merchant);

        } else {
            // 审核拒绝
            application.reject(reviewerId, comment);
        }

        application = applicationRepository.save(application);

        log.info("商户申请审核完成: applicationId={}, status={}",
                applicationId, application.getStatus());

        return application;
    }

    /**
     * 为商户创建API密钥
     *
     * @param merchantId 商户ID
     * @param keyType 密钥类型
     * @param permissions 权限配置
     * @param rateLimit 速率限制
     * @param ipWhitelist IP白名单
     * @param expiresAt 过期时间
     * @param createdBy 创建人
     * @return 创建的API密钥
     */
    public ApiKey createApiKeyForMerchant(Long merchantId, ApiKey.KeyType keyType,
                                         String permissions, Integer rateLimit,
                                         String ipWhitelist, LocalDateTime expiresAt,
                                         String createdBy) {
        log.info("为商户创建API密钥: merchantId={}, keyType={}", merchantId, keyType);

        Merchant merchant = merchantRepository.findById(merchantId)
                .orElseThrow(() -> new IllegalArgumentException("商户不存在"));

        if (!merchant.canProcessPayment()) {
            throw new IllegalStateException("商户状态不支持创建API密钥");
        }

        // 检查API密钥数量限制
        List<ApiKey> existingKeys = apiKeyRepository.findByMerchantId(merchantId);
        long activeKeysCount = existingKeys.stream()
                .filter(ApiKey::isValid)
                .count();

        if (activeKeysCount >= 10) { // 限制每个商户最多10个活跃密钥
            throw new IllegalStateException("API密钥数量已达上限");
        }

        // 创建API密钥
        ApiKey apiKey = ApiKey.create(
                merchantId, keyType, permissions, rateLimit, ipWhitelist, expiresAt
        );

        apiKey = apiKeyRepository.save(apiKey);

        log.info("API密钥创建成功: keyId={}, merchantId={}, apiKey={}",
                apiKey.getKeyId(), merchantId, apiKey.getApiKey());

        return apiKey;
    }

    /**
     * 调整商户交易限额
     *
     * @param merchantId 商户ID
     * @param dailyLimit 日交易限额
     * @param singleLimit 单笔交易限额
     * @param operatorId 操作人ID
     */
    public void adjustMerchantLimits(Long merchantId, BigDecimal dailyLimit,
                                   BigDecimal singleLimit, String operatorId) {
        log.info("调整商户交易限额: merchantId={}, dailyLimit={}, singleLimit={}",
                merchantId, dailyLimit, singleLimit);

        Merchant merchant = merchantRepository.findById(merchantId)
                .orElseThrow(() -> new IllegalArgumentException("商户不存在"));

        // 验证限额值
        if (dailyLimit != null && dailyLimit.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("日交易限额必须大于0");
        }

        if (singleLimit != null && singleLimit.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("单笔交易限额必须大于0");
        }

        if (dailyLimit != null && singleLimit != null &&
                dailyLimit.compareTo(singleLimit) < 0) {
            throw new IllegalArgumentException("日交易限额不能小于单笔交易限额");
        }

        // 调整限额
        merchant.adjustLimits(dailyLimit, singleLimit, operatorId);
        merchantRepository.save(merchant);

        log.info("商户交易限额调整成功: merchantId={}", merchantId);
    }

    /**
     * 更新商户风险等级
     *
     * @param merchantId 商户ID
     * @param riskLevel 风险等级
     * @param operatorId 操作人ID
     */
    public void updateMerchantRiskLevel(Long merchantId, Merchant.RiskLevel riskLevel,
                                      String operatorId) {
        log.info("更新商户风险等级: merchantId={}, riskLevel={}", merchantId, riskLevel);

        Merchant merchant = merchantRepository.findById(merchantId)
                .orElseThrow(() -> new IllegalArgumentException("商户不存在"));

        merchant.updateRiskLevel(riskLevel, operatorId);
        merchantRepository.save(merchant);

        log.info("商户风险等级更新成功: merchantId={}", merchantId);
    }

    /**
     * 验证商户是否可以进行交易
     *
     * @param merchantId 商户ID
     * @param amount 交易金额
     * @return 验证结果
     */
    public boolean validateMerchantForTransaction(Long merchantId, BigDecimal amount) {
        log.debug("验证商户交易资格: merchantId={}, amount={}", merchantId, amount);

        Merchant merchant = merchantRepository.findById(merchantId)
                .orElse(null);

        if (merchant == null) {
            log.warn("商户不存在: merchantId={}", merchantId);
            return false;
        }

        // 检查商户状态
        if (!merchant.canProcessPayment()) {
            log.warn("商户状态不支持交易: merchantId={}, status={}",
                    merchantId, merchant.getStatus());
            return false;
        }

        // 检查交易限额
        if (merchant.isAmountExceedLimit(amount)) {
            log.warn("交易金额超过限额: merchantId={}, amount={}, singleLimit={}",
                    merchantId, amount, merchant.getSingleLimit());
            return false;
        }

        return true;
    }

    /**
     * 获取商户统计信息
     *
     * @param merchantId 商户ID
     * @return 统计信息
     */
    public MerchantStatistics getMerchantStatistics(Long merchantId) {
        log.debug("获取商户统计信息: merchantId={}", merchantId);

        Merchant merchant = merchantRepository.findById(merchantId)
                .orElseThrow(() -> new IllegalArgumentException("商户不存在"));

        List<ApiKey> apiKeys = apiKeyRepository.findByMerchantId(merchantId);

        long activeKeysCount = apiKeys.stream()
                .filter(ApiKey::isValid)
                .count();

        return MerchantStatistics.builder()
                .merchantId(merchantId)
                .merchantName(merchant.getMerchantName())
                .merchantNo(merchant.getMerchantNo())
                .status(merchant.getStatus())
                .riskLevel(merchant.getRiskLevel())
                .totalApiKeys(apiKeys.size())
                .activeApiKeys((int) activeKeysCount)
                .canTransact(merchant.canProcessPayment())
                .dailyLimit(merchant.getDailyLimit())
                .singleLimit(merchant.getSingleLimit())
                .feeRate(merchant.getFeeRate())
                .createdAt(merchant.getCreatedAt())
                .activatedAt(merchant.getActivatedAt())
                .build();
    }

    /**
     * 商户统计信息
     */
    @lombok.Builder
    @lombok.Data
    public static class MerchantStatistics {
        private Long merchantId;
        private String merchantName;
        private String merchantNo;
        private Merchant.MerchantStatus status;
        private Merchant.RiskLevel riskLevel;
        private Integer totalApiKeys;
        private Integer activeApiKeys;
        private Boolean canTransact;
        private BigDecimal dailyLimit;
        private BigDecimal singleLimit;
        private BigDecimal feeRate;
        private LocalDateTime createdAt;
        private LocalDateTime activatedAt;
    }
}