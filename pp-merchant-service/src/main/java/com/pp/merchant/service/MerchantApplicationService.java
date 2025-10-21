package com.pp.merchant.service;

import com.pp.common.core.result.Result;
import com.pp.merchant.domain.MerchantApplication;
import com.pp.merchant.repository.MerchantApplicationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

/**
 * 商户申请服务实现
 *
 * @author PP Team
 * @version 1.0.0
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MerchantApplicationService {

    private final MerchantApplicationRepository applicationRepository;

    /**
     * 创建商户申请
     */
    @Transactional
    public Result<Long> createApplication(String merchantName, String businessLicense,
                                          String contactPerson, String contactPhone,
                                          String contactEmail, String businessAddress,
                                          String applicationData) {
        try {
            // 检查是否已有相同的营业执照申请
            Optional<MerchantApplication> existingApp = applicationRepository.findByBusinessLicense(businessLicense);
            if (existingApp.isPresent() && existingApp.get().getStatus() != MerchantApplication.ApplicationStatus.CANCELLED) {
                return Result.failed("该营业执照号已有申请在进行中");
            }

            MerchantApplication application = MerchantApplication.create(
                    merchantName, businessLicense, contactPerson,
                    contactPhone, contactEmail, businessAddress, applicationData
            );

            MerchantApplication savedApplication = applicationRepository.save(application);

            log.info("商户申请创建成功, applicationId: {}, merchantName: {}",
                    savedApplication.getApplicationId(), merchantName);
            return Result.success(savedApplication.getApplicationId());
        } catch (Exception e) {
            log.error("创建商户申请失败, merchantName: {}", merchantName, e);
            return Result.failed("创建商户申请失败");
        }
    }

    /**
     * 根据ID查询申请
     */
    @Cacheable(value = "merchantApplication", key = "#applicationId")
    @Transactional(readOnly = true)
    public Result<MerchantApplication> getApplicationById(Long applicationId) {
        try {
            Optional<MerchantApplication> applicationOpt = applicationRepository.findById(applicationId);
            if (applicationOpt.isEmpty()) {
                return Result.failed("申请不存在");
            }
            return Result.success(applicationOpt.get());
        } catch (Exception e) {
            log.error("查询申请失败, applicationId: {}", applicationId, e);
            return Result.failed("查询申请失败");
        }
    }

    /**
     * 分页查询申请列表
     */
    @Transactional(readOnly = true)
    public Result<List<MerchantApplication>> listApplications(String status, Integer pageNum, Integer pageSize) {
        try {
            List<MerchantApplication> applications;
            if (status != null && !status.isEmpty()) {
                MerchantApplication.ApplicationStatus appStatus = MerchantApplication.ApplicationStatus.valueOf(status.toUpperCase());
                applications = applicationRepository.findByStatus(appStatus, pageNum, pageSize);
            } else {
                applications = applicationRepository.findAll(pageNum, pageSize);
            }
            return Result.success(applications);
        } catch (Exception e) {
            log.error("查询申请列表失败, status: {}, pageNum: {}, pageSize: {}", status, pageNum, pageSize, e);
            return Result.failed("查询申请列表失败");
        }
    }

    /**
     * 开始审核申请
     */
    @CacheEvict(value = "merchantApplication", key = "#applicationId")
    @Transactional
    public Result<Boolean> startReview(Long applicationId, String reviewerId) {
        try {
            Optional<MerchantApplication> applicationOpt = applicationRepository.findById(applicationId);
            if (applicationOpt.isEmpty()) {
                return Result.failed("申请不存在");
            }

            MerchantApplication application = applicationOpt.get();
            application.startReview(reviewerId);
            applicationRepository.save(application);

            log.info("申请开始审核, applicationId: {}, reviewerId: {}", applicationId, reviewerId);
            return Result.success(true);
        } catch (Exception e) {
            log.error("申请开始审核失败, applicationId: {}, reviewerId: {}", applicationId, reviewerId, e);
            return Result.failed("申请开始审核失败");
        }
    }

    /**
     * 审核通过申请
     */
    @CacheEvict(value = "merchantApplication", key = "#applicationId")
    @Transactional
    public Result<Boolean> approveApplication(Long applicationId, String reviewerId, String comment) {
        try {
            Optional<MerchantApplication> applicationOpt = applicationRepository.findById(applicationId);
            if (applicationOpt.isEmpty()) {
                return Result.failed("申请不存在");
            }

            MerchantApplication application = applicationOpt.get();
            application.approve(reviewerId, comment);
            applicationRepository.save(application);

            log.info("申请审核通过, applicationId: {}, reviewerId: {}, comment: {}",
                    applicationId, reviewerId, comment);
            return Result.success(true);
        } catch (Exception e) {
            log.error("申请审核通过失败, applicationId: {}, reviewerId: {}", applicationId, reviewerId, e);
            return Result.failed("申请审核通过失败");
        }
    }

    /**
     * 审核拒绝申请
     */
    @CacheEvict(value = "merchantApplication", key = "#applicationId")
    @Transactional
    public Result<Boolean> rejectApplication(Long applicationId, String reviewerId, String comment) {
        try {
            Optional<MerchantApplication> applicationOpt = applicationRepository.findById(applicationId);
            if (applicationOpt.isEmpty()) {
                return Result.failed("申请不存在");
            }

            MerchantApplication application = applicationOpt.get();
            application.reject(reviewerId, comment);
            applicationRepository.save(application);

            log.info("申请审核拒绝, applicationId: {}, reviewerId: {}, comment: {}",
                    applicationId, reviewerId, comment);
            return Result.success(true);
        } catch (Exception e) {
            log.error("申请审核拒绝失败, applicationId: {}, reviewerId: {}", applicationId, reviewerId, e);
            return Result.failed("申请审核拒绝失败");
        }
    }

    /**
     * 取消申请
     */
    @CacheEvict(value = "merchantApplication", key = "#applicationId")
    @Transactional
    public Result<Boolean> cancelApplication(Long applicationId, String reason) {
        try {
            Optional<MerchantApplication> applicationOpt = applicationRepository.findById(applicationId);
            if (applicationOpt.isEmpty()) {
                return Result.failed("申请不存在");
            }

            MerchantApplication application = applicationOpt.get();
            application.cancel(reason);
            applicationRepository.save(application);

            log.info("申请取消成功, applicationId: {}, reason: {}", applicationId, reason);
            return Result.success(true);
        } catch (Exception e) {
            log.error("申请取消失败, applicationId: {}, reason: {}", applicationId, reason, e);
            return Result.failed("申请取消失败");
        }
    }

    /**
     * 根据审核人查询申请
     */
    @Transactional(readOnly = true)
    public Result<List<MerchantApplication>> listApplicationsByReviewer(String reviewerId, Integer pageNum, Integer pageSize) {
        try {
            List<MerchantApplication> applications = applicationRepository.findByReviewerId(reviewerId, pageNum, pageSize);
            return Result.success(applications);
        } catch (Exception e) {
            log.error("查询审核人申请列表失败, reviewerId: {}, pageNum: {}, pageSize: {}",
                    reviewerId, pageNum, pageSize, e);
            return Result.failed("查询审核人申请列表失败");
        }
    }
}