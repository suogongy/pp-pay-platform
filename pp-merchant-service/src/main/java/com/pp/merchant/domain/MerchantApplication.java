package com.pp.merchant.domain;

import com.pp.common.data.entity.AggregateRoot;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 商户申请实体
 *
 * @author PP Team
 * @version 1.0.0
 */
@Data
@EqualsAndHashCode(callSuper = false)
public class MerchantApplication extends AggregateRoot {

    /**
     * 申请ID
     */
    private Long applicationId;

    /**
     * 申请编号
     */
    private String applicationNo;

    /**
     * 商户名称
     */
    private String merchantName;

    /**
     * 营业执照号
     */
    private String businessLicense;

    /**
     * 联系人
     */
    private String contactPerson;

    /**
     * 联系电话
     */
    private String contactPhone;

    /**
     * 联系邮箱
     */
    private String contactEmail;

    /**
     * 经营地址
     */
    private String businessAddress;

    /**
     * 申请状态
     */
    private ApplicationStatus status;

    /**
     * 申请资料（JSON格式）
     */
    private String applicationData;

    /**
     * 审核意见
     */
    private String reviewComment;

    /**
     * 审核人
     */
    private String reviewerId;

    /**
     * 审核时间
     */
    private LocalDateTime reviewedAt;

    /**
     * 创建时间
     */
    private LocalDateTime createdAt;

    /**
     * 更新时间
     */
    private LocalDateTime updatedAt;

    /**
     * 申请状态枚举
     */
    public enum ApplicationStatus {
        SUBMITTED("已提交"),
        UNDER_REVIEW("审核中"),
        APPROVED("已通过"),
        REJECTED("已拒绝"),
        CANCELLED("已取消");

        private final String description;

        ApplicationStatus(String description) {
            this.description = description;
        }

        public String getDescription() {
            return description;
        }
    }

    /**
     * 创建商户申请
     */
    public static MerchantApplication create(String merchantName, String businessLicense,
                                            String contactPerson, String contactPhone,
                                            String contactEmail, String businessAddress,
                                            String applicationData) {
        MerchantApplication application = new MerchantApplication();
        application.applicationNo = generateApplicationNo();
        application.merchantName = merchantName;
        application.businessLicense = businessLicense;
        application.contactPerson = contactPerson;
        application.contactPhone = contactPhone;
        application.contactEmail = contactEmail;
        application.businessAddress = businessAddress;
        application.applicationData = applicationData;
        application.status = ApplicationStatus.SUBMITTED;
        application.createdAt = LocalDateTime.now();
        application.updatedAt = LocalDateTime.now();

        // 发布申请提交事件
        application.addDomainEvent(new MerchantApplicationSubmittedEvent(application.applicationId));

        return application;
    }

    /**
     * 开始审核
     */
    public void startReview(String reviewerId) {
        if (this.status != ApplicationStatus.SUBMITTED) {
            throw new IllegalStateException("只有已提交的申请才能开始审核");
        }

        this.status = ApplicationStatus.UNDER_REVIEW;
        this.reviewerId = reviewerId;
        this.updatedAt = LocalDateTime.now();

        // 发布审核开始事件
        addDomainEvent(new MerchantApplicationUnderReviewEvent(this.applicationId, reviewerId));
    }

    /**
     * 审核通过
     */
    public void approve(String reviewerId, String comment) {
        if (this.status != ApplicationStatus.UNDER_REVIEW) {
            throw new IllegalStateException("只有审核中的申请才能通过");
        }

        this.status = ApplicationStatus.APPROVED;
        this.reviewerId = reviewerId;
        this.reviewComment = comment;
        this.reviewedAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();

        // 发布审核通过事件
        addDomainEvent(new MerchantApplicationApprovedEvent(this.applicationId, reviewerId, comment));
    }

    /**
     * 审核拒绝
     */
    public void reject(String reviewerId, String comment) {
        if (this.status != ApplicationStatus.UNDER_REVIEW) {
            throw new IllegalStateException("只有审核中的申请才能拒绝");
        }

        this.status = ApplicationStatus.REJECTED;
        this.reviewerId = reviewerId;
        this.reviewComment = comment;
        this.reviewedAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();

        // 发布审核拒绝事件
        addDomainEvent(new MerchantApplicationRejectedEvent(this.applicationId, reviewerId, comment));
    }

    /**
     * 取消申请
     */
    public void cancel(String reason) {
        if (this.status == ApplicationStatus.APPROVED || this.status == ApplicationStatus.CANCELLED) {
            throw new IllegalStateException("已通过或已取消的申请不能取消");
        }

        this.status = ApplicationStatus.CANCELLED;
        this.reviewComment = reason;
        this.updatedAt = LocalDateTime.now();

        // 发布申请取消事件
        addDomainEvent(new MerchantApplicationCancelledEvent(this.applicationId, reason));
    }

    /**
     * 生成申请编号
     */
    private static String generateApplicationNo() {
        return "APP" + System.currentTimeMillis() + String.format("%04d", (int)(Math.random() * 10000));
    }

    @Override
    public String getAggregateId() {
        return applicationId != null ? applicationId.toString() : null;
    }
}