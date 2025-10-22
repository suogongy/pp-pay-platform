package com.pp.risk.service;

import com.pp.risk.domain.RiskContext;
import com.pp.risk.domain.RiskFactor;

import java.util.List;
import java.util.Map;

/**
 * 风险模型服务接口
 *
 * @author PP Team
 * @version 1.0.0
 */
public interface RiskModelService {

    /**
     * 预测风险
     */
    RiskModelResult predict(RiskContext context);

    /**
     * 批量预测风险
     */
    List<RiskModelResult> batchPredict(List<RiskContext> contexts);

    /**
     * 训练模型
     */
    TrainingResult trainModel(TrainingData trainingData);

    /**
     * 评估模型性能
     */
    ModelPerformance evaluateModel(String modelId, List<LabeledData> testData);

    /**
     * 获取模型信息
     */
    ModelInfo getModelInfo(String modelId);

    /**
     * 获取活跃模型列表
     */
    List<ModelInfo> getActiveModels();

    /**
     * 部署模型
     */
    void deployModel(String modelId);

    /**
     * 停用模型
     */
    void deactivateModel(String modelId);

    /**
     * 更新模型
     */
    void updateModel(String modelId, ModelConfig config);

    /**
     * 获取模型预测统计
     */
    Map<String, Object> getModelStatistics(String modelId, LocalDateTime startTime, LocalDateTime endTime);

    // ========== 内部类定义 ==========

    /**
     * 风险模型结果
     */
    interface RiskModelResult {
        String getModelId();
        String getModelVersion();
        String getPredictionId();
        Integer getRiskScore();
        Double getConfidence();
        List<RiskFactor> getRiskFactors();
        List<String> getRecommendations();
        Map<String, Object> getFeatures();
        Map<String, Object> getPredictionDetails();
        LocalDateTime getPredictionTime();
        Long getPredictionDuration();
    }

    /**
     * 训练结果
     */
    interface TrainingResult {
        String getTrainingId();
        String getModelId();
        String getModelVersion();
        boolean isSuccess();
        Double getAccuracy();
        Double getPrecision();
        Double getRecall();
        Double getF1Score();
        Map<String, Object> getTrainingMetrics();
        LocalDateTime getStartTime();
        LocalDateTime getEndTime();
        Long getTrainingDuration();
        String getErrorMessage();
    }

    /**
     * 模型性能
     */
    interface ModelPerformance {
        String getModelId();
        String getModelVersion();
        Double getAccuracy();
        Double getPrecision();
        Double getRecall();
        Double getF1Score();
        Double getAuc();
        Map<String, Double> getMetricsByClass();
        Integer getTotalSamples();
        LocalDateTime getEvaluationTime();
    }

    /**
     * 模型信息
     */
    interface ModelInfo {
        String getModelId();
        String getModelName();
        String getModelVersion();
        String getModelType();
        String getDescription();
        String getStatus();
        LocalDateTime getCreatedAt();
        LocalDateTime getUpdatedAt();
        String getCreatedBy();
        Map<String, Object> getModelConfig();
        Map<String, Object> getPerformanceMetrics();
    }

    /**
     * 训练数据
     */
    interface TrainingData {
        List<LabeledData> getData();
        String getDataType();
        LocalDateTime getTimeRange();
        Map<String, Object> getDataConfig();
    }

    /**
     * 标记数据
     */
    interface LabeledData {
        Map<String, Object> getFeatures();
        String getLabel();
        Double getWeight();
        LocalDateTime getTimestamp();
    }

    /**
     * 模型配置
     */
    interface ModelConfig {
        Map<String, Object> getHyperParameters();
        Map<String, Object> getFeatureConfig();
        Map<String, Object> getTrainingConfig();
    }
}