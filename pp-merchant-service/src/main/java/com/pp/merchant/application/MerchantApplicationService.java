package com.pp.merchant.application;

import com.pp.common.dto.merchant.*;
import com.pp.merchant.domain.Merchant;
import com.pp.merchant.domain.MerchantApplication;
import com.pp.merchant.domain.ApiKey;
import com.pp.merchant.domain.service.MerchantDomainService;
import com.pp.merchant.domain.repository.MerchantRepository;
import com.pp.merchant.domain.repository.MerchantApplicationRepository;
import com.pp.merchant.domain.repository.ApiKeyRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 商户应用服务
 *
 * 处理商户相关的应用层业务逻辑，协调领域服务和基础设施
 *
 * @author PP Payment Platform
 */
@Slf4j
@Service
@Transactional
public class MerchantApplicationService {

    @Autowired
    private MerchantDomainService merchantDomainService;

    @Autowired
    private MerchantRepository merchantRepository;

    @Autowired
    private MerchantApplicationRepository applicationRepository;

    @Autowired
    private ApiKeyRepository apiKeyRepository;

    /**
     * 提交商户申请
     *
     * @param request 申请请求
     * @return 申请响应
     */
    public MerchantApplicationResponse submitMerchantApplication(MerchantApplicationRequest request) {
        log.info("提交商户申请: merchantName={}, contactEmail={}",
                request.getMerchantName(), request.getContactEmail());

        // 检查是否已有待审核的申请
        List<MerchantApplication> existingApplications = applicationRepository
                .findByContactEmailAndStatus(request.getContactEmail(),
                        MerchantApplication.ApplicationStatus.SUBMITTED);

        if (!existingApplications.isEmpty()) {
            throw new IllegalStateException("该邮箱已有待审核的申请");
        }

        // 创建申请
        MerchantApplication application = MerchantApplication.create(
                request.getMerchantName(),
                request.getBusinessLicense(),
                request.getContactPerson(),
                request.getContactPhone(),
                request.getContactEmail(),
                request.getBusinessAddress(),
                request.getApplicationData()
        );

        application = applicationRepository.save(application);

        log.info("商户申请提交成功: applicationId={}, applicationNo={}",
                application.getApplicationId(), application.getApplicationNo());

        return MerchantApplicationResponse.builder()
                .applicationId(application.getApplicationId())
                .applicationNo(application.getApplicationNo())
                .status(application.getStatus())
                .message("申请提交成功，请等待审核")
                .build();
    }

    /**
     * 审核商户申请
     *
     * @param applicationId 申请ID
     * @param request 审核请求
     * @return 审核结果
     */
    public MerchantApplicationReviewResponse reviewMerchantApplication(
            Long applicationId, MerchantApplicationReviewRequest request) {

        log.info("审核商户申请: applicationId={}, reviewerId={}, approved={}",
                applicationId, request.getReviewerId(), request.getApproved());

        MerchantApplication application = merchantDomainService.reviewApplication(
                applicationId,
                request.getReviewerId(),
                request.getApproved(),
                request.getComment()
        );

        return MerchantApplicationReviewResponse.builder()
                .applicationId(application.getApplicationId())
                .status(application.getStatus())
                .reviewComment(application.getReviewComment())
                .reviewerId(application.getReviewerId())
                .reviewedAt(application.getReviewedAt())
                .message(request.getApproved() ? "审核通过" : "审核拒绝")
                .build();
    }

    /**
     * 获取商户申请详情
     *
     * @param applicationId 申请ID
     * @return 申请详情
     */
    @Transactional(readOnly = true)
    public MerchantApplicationDetailResponse getMerchantApplication(Long applicationId) {
        MerchantApplication application = applicationRepository.findById(applicationId)
                .orElseThrow(() -> new IllegalArgumentException("商户申请不存在"));

        return MerchantApplicationDetailResponse.builder()
                .applicationId(application.getApplicationId())
                .applicationNo(application.getApplicationNo())
                .merchantName(application.getMerchantName())
                .businessLicense(application.getBusinessLicense())
                .contactPerson(application.getContactPerson())
                .contactPhone(application.getContactPhone())
                .contactEmail(application.getContactEmail())
                .businessAddress(application.getBusinessAddress())
                .status(application.getStatus())
                .applicationData(application.getApplicationData())
                .reviewComment(application.getReviewComment())
                .reviewerId(application.getReviewerId())
                .reviewedAt(application.getReviewedAt())
                .createdAt(application.getCreatedAt())
                .updatedAt(application.getUpdatedAt())
                .build();
    }

    /**
     * 分页查询商户申请
     *
     * @param request 查询请求
     * @return 分页结果
     */
    @Transactional(readOnly = true)
    public Page<MerchantApplicationSummaryResponse> queryMerchantApplications(
            MerchantApplicationQueryRequest request) {

        Sort sort = Sort.by(Sort.Direction.DESC, "createdAt");
        Pageable pageable = PageRequest.of(request.getPage(), request.getSize(), sort);

        Page<MerchantApplication> page = applicationRepository.findByConditions(
                request.getMerchantName(),
                request.getContactEmail(),
                request.getStatus(),
                pageable
        );

        return page.map(this::convertToSummaryResponse);
    }

    /**
     * 获取商户详情
     *
     * @param merchantId 商户ID
     * @return 商户详情
     */
    @Transactional(readOnly = true)
    public MerchantDetailResponse getMerchant(Long merchantId) {
        Merchant merchant = merchantRepository.findById(merchantId)
                .orElseThrow(() -> new IllegalArgumentException("商户不存在"));

        List<ApiKey> apiKeys = apiKeyRepository.findByMerchantId(merchantId);

        return MerchantDetailResponse.builder()
                .merchantId(merchant.getMerchantId())
                .merchantNo(merchant.getMerchantNo())
                .merchantName(merchant.getMerchantName())
                .businessLicense(merchant.getBusinessLicense())
                .contactPerson(merchant.getContactPerson())
                .contactPhone(merchant.getContactPhone())
                .contactEmail(merchant.getContactEmail())
                .businessAddress(merchant.getBusinessAddress())
                .settlementAccount(merchant.getSettlementAccount())
                .settlementBank(merchant.getSettlementBank())
                .status(merchant.getStatus())
                .riskLevel(merchant.getRiskLevel())
                .feeRate(merchant.getFeeRate())
                .dailyLimit(merchant.getDailyLimit())
                .singleLimit(merchant.getSingleLimit())
                .activatedAt(merchant.getActivatedAt())
                .createdAt(merchant.getCreatedAt())
                .updatedAt(merchant.getUpdatedAt())
                .createdBy(merchant.getCreatedBy())
                .remark(merchant.getRemark())
                .apiKeys(apiKeys.stream()
                        .map(this::convertApiKeyResponse)
                        .collect(Collectors.toList()))
                .build();
    }

    /**
     * 更新商户信息
     *
     * @param merchantId 商户ID
     * @param request 更新请求
     * @return 更新结果
     */
    public MerchantUpdateResponse updateMerchant(Long merchantId, MerchantUpdateRequest request) {
        log.info("更新商户信息: merchantId={}, operatorId={}", merchantId, request.getOperatorId());

        Merchant merchant = merchantRepository.findById(merchantId)
                .orElseThrow(() -> new IllegalArgumentException("商户不存在"));

        merchant.updateInfo(
                request.getMerchantName(),
                request.getContactPerson(),
                request.getContactPhone(),
                request.getContactEmail(),
                request.getBusinessAddress(),
                request.getOperatorId()
        );

        merchant = merchantRepository.save(merchant);

        return MerchantUpdateResponse.builder()
                .merchantId(merchant.getMerchantId())
                .message("商户信息更新成功")
                .updatedAt(merchant.getUpdatedAt())
                .build();
    }

    /**
     * 激活商户
     *
     * @param merchantId 商户ID
     * @param request 激活请求
     * @return 激活结果
     */
    public MerchantActivateResponse activateMerchant(Long merchantId, MerchantActivateRequest request) {
        log.info("激活商户: merchantId={}, operatorId={}", merchantId, request.getOperatorId());

        Merchant merchant = merchantRepository.findById(merchantId)
                .orElseThrow(() -> new IllegalArgumentException("商户不存在"));

        merchant.activate(request.getOperatorId());
        merchant = merchantRepository.save(merchant);

        return MerchantActivateResponse.builder()
                .merchantId(merchant.getMerchantId())
                .activatedAt(merchant.getActivatedAt())
                .message("商户激活成功")
                .build();
    }

    /**
     * 暂停商户
     *
     * @param merchantId 商户ID
     * @param request 暂停请求
     * @return 暂停结果
     */
    public MerchantSuspendResponse suspendMerchant(Long merchantId, MerchantSuspendRequest request) {
        log.info("暂停商户: merchantId={}, operatorId={}", merchantId, request.getOperatorId());

        Merchant merchant = merchantRepository.findById(merchantId)
                .orElseThrow(() -> new IllegalArgumentException("商户不存在"));

        merchant.suspend(request.getReason(), request.getOperatorId());
        merchant = merchantRepository.save(merchant);

        return MerchantSuspendResponse.builder()
                .merchantId(merchant.getMerchantId())
                .message("商户暂停成功")
                .updatedAt(merchant.getUpdatedAt())
                .build();
    }

    /**
     * 创建API密钥
     *
     * @param merchantId 商户ID
     * @param request 创建请求
     * @return API密钥响应
     */
    public ApiKeyResponse createApiKey(Long merchantId, ApiKeyCreateRequest request) {
        log.info("为商户创建API密钥: merchantId={}, keyType={}", merchantId, request.getKeyType());

        ApiKey apiKey = merchantDomainService.createApiKeyForMerchant(
                merchantId,
                request.getKeyType(),
                request.getPermissions(),
                request.getRateLimit(),
                request.getIpWhitelist(),
                request.getExpiresAt(),
                request.getCreatedBy()
        );

        return convertApiKeyResponse(apiKey);
    }

    /**
     * 获取API密钥列表
     *
     * @param merchantId 商户ID
     * @return API密钥列表
     */
    @Transactional(readOnly = true)
    public List<ApiKeyResponse> getApiKeys(Long merchantId) {
        List<ApiKey> apiKeys = apiKeyRepository.findByMerchantId(merchantId);

        return apiKeys.stream()
                .map(this::convertApiKeyResponse)
                .collect(Collectors.toList());
    }

    /**
     * 撤销API密钥
     *
     * @param merchantId 商户ID
     * @param keyId 密钥ID
     * @param request 撤销请求
     * @return 撤销结果
     */
    public ApiKeyRevokeResponse revokeApiKey(Long merchantId, Long keyId, ApiKeyRevokeRequest request) {
        log.info("撤销API密钥: merchantId={}, keyId={}", merchantId, keyId);

        ApiKey apiKey = apiKeyRepository.findById(keyId)
                .orElseThrow(() -> new IllegalArgumentException("API密钥不存在"));

        if (!apiKey.getMerchantId().equals(merchantId)) {
            throw new IllegalArgumentException("API密钥不属于该商户");
        }

        apiKey.revoke(request.getReason());
        apiKeyRepository.save(apiKey);

        return ApiKeyRevokeResponse.builder()
                .keyId(keyId)
                .message("API密钥撤销成功")
                .build();
    }

    /**
     * 获取商户统计信息
     *
     * @param merchantId 商户ID
     * @return 统计信息
     */
    @Transactional(readOnly = true)
    public MerchantStatisticsResponse getMerchantStatistics(Long merchantId) {
        MerchantDomainService.MerchantStatistics statistics =
                merchantDomainService.getMerchantStatistics(merchantId);

        return MerchantStatisticsResponse.builder()
                .merchantId(statistics.getMerchantId())
                .merchantName(statistics.getMerchantName())
                .merchantNo(statistics.getMerchantNo())
                .status(statistics.getStatus())
                .riskLevel(statistics.getRiskLevel())
                .totalApiKeys(statistics.getTotalApiKeys())
                .activeApiKeys(statistics.getActiveApiKeys())
                .canTransact(statistics.getCanTransact())
                .dailyLimit(statistics.getDailyLimit())
                .singleLimit(statistics.getSingleLimit())
                .feeRate(statistics.getFeeRate())
                .createdAt(statistics.getCreatedAt())
                .activatedAt(statistics.getActivatedAt())
                .build();
    }

    /**
     * 转换为申请摘要响应
     */
    private MerchantApplicationSummaryResponse convertToSummaryResponse(MerchantApplication application) {
        return MerchantApplicationSummaryResponse.builder()
                .applicationId(application.getApplicationId())
                .applicationNo(application.getApplicationNo())
                .merchantName(application.getMerchantName())
                .contactPerson(application.getContactPerson())
                .contactEmail(application.getContactEmail())
                .status(application.getStatus())
                .reviewerId(application.getReviewerId())
                .reviewedAt(application.getReviewedAt())
                .createdAt(application.getCreatedAt())
                .build();
    }

    /**
     * 转换为API密钥响应
     */
    private ApiKeyResponse convertApiKeyResponse(ApiKey apiKey) {
        return ApiKeyResponse.builder()
                .keyId(apiKey.getKeyId())
                .merchantId(apiKey.getMerchantId())
                .apiKey(apiKey.getApiKey())
                .keyType(apiKey.getKeyType())
                .status(apiKey.getStatus())
                .permissions(apiKey.getPermissions())
                .rateLimit(apiKey.getRateLimit())
                .ipWhitelist(apiKey.getIpWhitelist())
                .expiresAt(apiKey.getExpiresAt())
                .lastUsedAt(apiKey.getLastUsedAt())
                .createdAt(apiKey.getCreatedAt())
                .updatedAt(apiKey.getUpdatedAt())
                .build();
    }
}