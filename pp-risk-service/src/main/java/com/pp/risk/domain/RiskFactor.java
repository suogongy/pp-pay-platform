package com.pp.risk.domain;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * 风险因素
 *
 * @author PP Team
 * @version 1.0.0
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "risk_factors")
public class RiskFactor {

    /**
     * 因素ID
     */
    @Id
    private String factorId;

    /**
     * 风险类型
     */
    private RiskType riskType;

    /**
     * 严重程度 (1-5)
     */
    private Integer severity;

    /**
     * 描述
     */
    private String description;

    /**
     * 详细信息
     */
    private Map<String, Object> details;

    /**
     * 检测时间
     */
    private LocalDateTime detectedAt;

    /**
     * 权重
     */
    private Double weight;

    /**
     * 状态
     */
    private FactorStatus status;

    /**
     * 来源
     */
    private String source;

    /**
     * 置信度
     */
    private Double confidence;

    /**
     * 构造方法
     */
    public RiskFactor(String factorId, RiskType riskType, Integer severity, String description,
                     Map<String, Object> details, LocalDateTime detectedAt) {
        this.factorId = factorId;
        this.riskType = riskType;
        this.severity = severity;
        this.description = description;
        this.details = details;
        this.detectedAt = detectedAt;
        this.weight = calculateDefaultWeight(severity);
        this.status = FactorStatus.ACTIVE;
        this.confidence = 1.0;
    }

    /**
     * 计算默认权重
     */
    private Double calculateDefaultWeight(Integer severity) {
        return severity * 0.2; // 1-5 -> 0.2-1.0
    }

    /**
     * 更新严重程度
     */
    public void updateSeverity(Integer newSeverity) {
        this.severity = newSeverity;
        this.weight = calculateDefaultWeight(newSeverity);
    }

    /**
     * 激活因素
     */
    public void activate() {
        this.status = FactorStatus.ACTIVE;
    }

    /**
     * 停用因素
     */
    public void deactivate() {
        this.status = FactorStatus.INACTIVE;
    }

    /**
     * 归档因素
     */
    public void archive() {
        this.status = FactorStatus.ARCHIVED;
    }

    /**
     * 计算风险分数贡献
     */
    public Integer calculateScoreContribution() {
        if (this.status != FactorStatus.ACTIVE) {
            return 0;
        }

        return (int) (this.severity * this.weight * this.confidence * 20);
    }

    // ========== 枚举定义 ==========

    /**
     * 风险类型
     */
    public enum RiskType {
        FRAUD,                  // 欺诈
        MONEY_LAUNDERING,       // 洗钱
        ACCOUNT_TAKEOVER,       // 账户盗用
        CARD_THEFT,             // 盗卡
        IDENTITY_THEFT,         // 身份盗用
        CHARGEBACK_RISK,        // 退单风险
        COMPLIANCE_RISK,        // 合规风险
        CREDIT_RISK,            // 信用风险
        OPERATION_RISK,         // 操作风险
        SECURITY_RISK,          // 安全风险
        UNKNOWN                 // 未知
    }

    /**
     * 因素状态
     */
    public enum FactorStatus {
        ACTIVE,                 // 激活
        INACTIVE,               // 停用
        ARCHIVED,               // 归档
        SUPPRESSED              // 压制
    }
}