package com.pp.risk.service.impl;

import com.pp.risk.domain.RiskContext;
import com.pp.risk.domain.RiskFactor;
import com.pp.risk.service.RiskModelService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 风险模型服务实现
 *
 * @author PP Team
 * @version 1.0.0
 */
@Slf4j
@Service
public class RiskModelServiceImpl implements RiskModelService {

    // 模拟的模型存储
    private final Map<String, ModelInfo> modelStore = new HashMap<>();
    private final Random random = new Random();

    public RiskModelServiceImpl() {
        // 初始化一些默认模型
        initializeDefaultModels();
    }

    /**
     * 预测风险
     */
    @Override
    public RiskModelResult predict(RiskContext context) {
        log.info("开始风险模型预测: transactionId={}", context.getTransactionId());

        long startTime = System.currentTimeMillis();
        String predictionId = "PRED-" + System.currentTimeMillis() + "-" + (int)(Math.random() * 10000);

        try {
            // 获取活跃模型
            ModelInfo activeModel = getActiveModels().stream()
                    .findFirst()
                    .orElseThrow(() -> new IllegalStateException("没有可用的风险模型"));

            // 提取特征
            Map<String, Object> features = extractFeatures(context);

            // 模拟模型预测
            Integer riskScore = simulateModelPrediction(features);
            Double confidence = simulateModelConfidence(features);
            List<RiskFactor> riskFactors = detectModelBasedRiskFactors(context, features);
            List<String> recommendations = generateModelRecommendations(riskScore, riskFactors);

            // 构建预测详情
            Map<String, Object> predictionDetails = buildPredictionDetails(features, riskScore, confidence);

            long predictionDuration = System.currentTimeMillis() - startTime;

            RiskModelResult result = new RiskModelResultImpl(
                    activeModel.getModelId(),
                    activeModel.getModelVersion(),
                    predictionId,
                    riskScore,
                    confidence,
                    riskFactors,
                    recommendations,
                    features,
                    predictionDetails,
                    LocalDateTime.now(),
                    predictionDuration
            );

            log.info("风险模型预测完成: predictionId={}, riskScore={}, confidence={}, duration={}ms",
                    predictionId, riskScore, confidence, predictionDuration);

            return result;

        } catch (Exception e) {
            log.error("风险模型预测失败: predictionId={}", predictionId, e);
            throw e;
        }
    }

    /**
     * 批量预测风险
     */
    @Override
    public List<RiskModelResult> batchPredict(List<RiskContext> contexts) {
        log.info("批量风险模型预测: count={}", contexts.size());

        return contexts.stream()
                .map(this::predict)
                .collect(Collectors.toList());
    }

    /**
     * 训练模型
     */
    @Override
    public TrainingResult trainModel(TrainingData trainingData) {
        log.info("开始训练风险模型: sampleCount={}", trainingData.getData().size());

        String trainingId = "TRAIN-" + System.currentTimeMillis() + "-" + (int)(Math.random() * 10000);
        LocalDateTime startTime = LocalDateTime.now();

        try {
            // 模拟模型训练过程
            Thread.sleep(1000); // 模拟训练时间

            // 生成模型版本
            String modelId = "RISK-MODEL-" + System.currentTimeMillis();
            String modelVersion = "1.0.0";

            // 模拟训练指标
            double accuracy = 0.85 + random.nextDouble() * 0.1; // 85-95%
            double precision = 0.82 + random.nextDouble() * 0.12; // 82-94%
            double recall = 0.78 + random.nextDouble() * 0.15; // 78-93%
            double f1Score = 2 * (precision * recall) / (precision + recall);

            // 创建模型信息
            ModelInfo modelInfo = new ModelInfoImpl(
                    modelId,
                    "风险预测模型",
                    modelVersion,
                    "RANDOM_FOREST",
                    "基于历史交易数据训练的风险预测模型",
                    "ACTIVE",
                    startTime,
                    LocalDateTime.now(),
                    "SYSTEM",
                    Map.of("n_estimators", 100, "max_depth", 10),
                    Map.of("accuracy", accuracy, "precision", precision, "recall", recall, "f1_score", f1Score)
            );

            // 保存模型
            modelStore.put(modelId, modelInfo);

            // 构建训练指标
            Map<String, Object> trainingMetrics = new HashMap<>();
            trainingMetrics.put("accuracy", accuracy);
            trainingMetrics.put("precision", precision);
            trainingMetrics.put("recall", recall);
            trainingMetrics.put("f1_score", f1Score);
            trainingMetrics.put("auc", 0.88 + random.nextDouble() * 0.08); // 88-96%

            LocalDateTime endTime = LocalDateTime.now();
            long duration = java.time.Duration.between(startTime, endTime).toMillis();

            return new TrainingResultImpl(
                    trainingId,
                    modelId,
                    modelVersion,
                    true,
                    accuracy,
                    precision,
                    recall,
                    f1Score,
                    trainingMetrics,
                    startTime,
                    endTime,
                    duration,
                    null
            );

        } catch (Exception e) {
            log.error("模型训练失败: trainingId={}", trainingId, e);
            return new TrainingResultImpl(
                    trainingId,
                    null,
                    null,
                    false,
                    null,
                    null,
                    null,
                    null,
                    null,
                    startTime,
                    LocalDateTime.now(),
                    0L,
                    e.getMessage()
            );
        }
    }

    /**
     * 评估模型性能
     */
    @Override
    public ModelPerformance evaluateModel(String modelId, List<LabeledData> testData) {
        log.info("评估模型性能: modelId={}, testSampleCount={}", modelId, testData.size());

        ModelInfo modelInfo = getModelInfo(modelId);
        if (modelInfo == null) {
            throw new IllegalArgumentException("模型不存在: " + modelId);
        }

        // 模拟性能评估
        double accuracy = 0.82 + random.nextDouble() * 0.13; // 82-95%
        double precision = 0.79 + random.nextDouble() * 0.16; // 79-95%
        double recall = 0.75 + random.nextDouble() * 0.18; // 75-93%
        double f1Score = 2 * (precision * recall) / (precision + recall);
        double auc = 0.85 + random.nextDouble() * 0.12; // 85-97%

        // 按类别的指标
        Map<String, Double> metricsByClass = new HashMap<>();
        metricsByClass.put("LOW_RISK", 0.90 + random.nextDouble() * 0.08);
        metricsByClass.put("MEDIUM_RISK", 0.75 + random.nextDouble() * 0.20);
        metricsByClass.put("HIGH_RISK", 0.70 + random.nextDouble() * 0.25);

        return new ModelPerformanceImpl(
                modelId,
                modelInfo.getModelVersion(),
                accuracy,
                precision,
                recall,
                f1Score,
                auc,
                metricsByClass,
                testData.size(),
                LocalDateTime.now()
        );
    }

    /**
     * 获取模型信息
     */
    @Override
    public ModelInfo getModelInfo(String modelId) {
        return modelStore.get(modelId);
    }

    /**
     * 获取活跃模型列表
     */
    @Override
    public List<ModelInfo> getActiveModels() {
        return modelStore.values().stream()
                .filter(model -> "ACTIVE".equals(model.getStatus()))
                .collect(Collectors.toList());
    }

    /**
     * 部署模型
     */
    @Override
    public void deployModel(String modelId) {
        ModelInfo modelInfo = modelStore.get(modelId);
        if (modelInfo == null) {
            throw new IllegalArgumentException("模型不存在: " + modelId);
        }

        // 创建更新的模型信息
        ModelInfo updatedModel = new ModelInfoImpl(
                modelInfo.getModelId(),
                modelInfo.getModelName(),
                modelInfo.getModelVersion(),
                modelInfo.getModelType(),
                modelInfo.getDescription(),
                "ACTIVE",
                modelInfo.getCreatedAt(),
                LocalDateTime.now(),
                modelInfo.getCreatedBy(),
                modelInfo.getModelConfig(),
                modelInfo.getPerformanceMetrics()
        );

        modelStore.put(modelId, updatedModel);
        log.info("模型已部署: modelId={}", modelId);
    }

    /**
     * 停用模型
     */
    @Override
    public void deactivateModel(String modelId) {
        ModelInfo modelInfo = modelStore.get(modelId);
        if (modelInfo == null) {
            throw new IllegalArgumentException("模型不存在: " + modelId);
        }

        // 创建更新的模型信息
        ModelInfo updatedModel = new ModelInfoImpl(
                modelInfo.getModelId(),
                modelInfo.getModelName(),
                modelInfo.getModelVersion(),
                modelInfo.getModelType(),
                modelInfo.getDescription(),
                "INACTIVE",
                modelInfo.getCreatedAt(),
                LocalDateTime.now(),
                modelInfo.getCreatedBy(),
                modelInfo.getModelConfig(),
                modelInfo.getPerformanceMetrics()
        );

        modelStore.put(modelId, updatedModel);
        log.info("模型已停用: modelId={}", modelId);
    }

    /**
     * 更新模型
     */
    @Override
    public void updateModel(String modelId, ModelConfig config) {
        ModelInfo modelInfo = modelStore.get(modelId);
        if (modelInfo == null) {
            throw new IllegalArgumentException("模型不存在: " + modelId);
        }

        // 这里可以实现模型配置更新逻辑
        log.info("模型配置已更新: modelId={}", modelId);
    }

    /**
     * 获取模型预测统计
     */
    @Override
    public Map<String, Object> getModelStatistics(String modelId, LocalDateTime startTime, LocalDateTime endTime) {
        log.info("获取模型统计: modelId={}, startTime={}, endTime={}", modelId, startTime, endTime);

        // 返回模拟统计数据
        Map<String, Object> statistics = new HashMap<>();
        statistics.put("modelId", modelId);
        statistics.put("totalPredictions", 10000);
        statistics.put("successfulPredictions", 9950);
        statistics.put("failedPredictions", 50);
        statistics.put("averageRiskScore", 35.5);
        statistics.put("averageConfidence", 0.87);
        statistics.put("startTime", startTime);
        statistics.put("endTime", endTime);

        return statistics;
    }

    // ========== 私有方法 ==========

    /**
     * 初始化默认模型
     */
    private void initializeDefaultModels() {
        ModelInfo defaultModel = new ModelInfoImpl(
                "DEFAULT-RISK-MODEL",
                "默认风险预测模型",
                "1.0.0",
                "RANDOM_FOREST",
                "系统默认的风险预测模型",
                "ACTIVE",
                LocalDateTime.now().minusDays(30),
                LocalDateTime.now().minusDays(1),
                "SYSTEM",
                Map.of("n_estimators", 100, "max_depth", 10, "random_state", 42),
                Map.of("accuracy", 0.88, "precision", 0.85, "recall", 0.82, "f1_score", 0.83)
        );

        modelStore.put(defaultModel.getModelId(), defaultModel);
    }

    /**
     * 提取特征
     */
    private Map<String, Object> extractFeatures(RiskContext context) {
        Map<String, Object> features = new HashMap<>();

        // 基础特征
        features.put("transaction_amount", context.getTransactionAmount() != null ?
                context.getTransactionAmount().doubleValue() : 0.0);
        features.put("hour_of_day", context.getRequestTime() != null ?
                context.getRequestTime().getHour() : 0);
        features.put("day_of_week", context.getRequestTime() != null ?
                context.getRequestTime().getDayOfWeek().getValue() : 1);

        // 设备特征
        features.put("device_type_hash", context.getDeviceType() != null ?
                context.getDeviceType().hashCode() : 0);
        features.put("has_device_info", context.getDeviceInfo() != null && !context.getDeviceInfo().isEmpty());

        // 地理特征
        features.put("location_hash", context.getLocation() != null ?
                context.getLocation().hashCode() : 0);
        features.put("has_geo_location", context.getGeoLocation() != null);

        // 行为特征
        features.put("transaction_frequency", context.getTransactionFrequency() != null ?
                context.getTransactionFrequency() : 0);
        features.put("velocity", context.getVelocity() != null ? context.getVelocity() : 0);

        // 支付特征
        features.put("payment_method_hash", context.getPaymentMethod() != null ?
                context.getPaymentMethod().hashCode() : 0);
        features.put("payment_channel_hash", context.getPaymentChannel() != null ?
                context.getPaymentChannel().hashCode() : 0);

        return features;
    }

    /**
     * 模拟模型预测
     */
    private Integer simulateModelPrediction(Map<String, Object> features) {
        // 简单的线性组合模拟
        double score = 30.0; // 基础分数

        // 交易金额影响
        Double amount = (Double) features.get("transaction_amount");
        if (amount != null && amount > 10000) {
            score += Math.min(amount / 1000, 40); // 最多加40分
        }

        // 时间影响
        Integer hour = (Integer) features.get("hour_of_day");
        if (hour != null && (hour >= 2 && hour <= 5)) {
            score += 15; // 凌晨时段加15分
        }

        // 频率影响
        Integer frequency = (Integer) features.get("transaction_frequency");
        if (frequency != null && frequency > 10) {
            score += Math.min(frequency, 20); // 最多加20分
        }

        // 添加随机噪声
        score += (random.nextGaussian() * 10);

        return Math.max(0, Math.min(100, (int) Math.round(score)));
    }

    /**
     * 模拟模型置信度
     */
    private Double simulateModelConfidence(Map<String, Object> features) {
        // 基于特征完整性计算置信度
        int featureCount = features.values().stream()
                .mapToInt(value -> value != null ? 1 : 0)
                .sum();

        double baseConfidence = 0.7 + (featureCount * 0.05); // 基础置信度70%+5%*特征数
        baseConfidence += (random.nextGaussian() * 0.1); // 添加随机噪声

        return Math.max(0.5, Math.min(0.99, baseConfidence));
    }

    /**
     * 检测基于模型的风险因素
     */
    private List<RiskFactor> detectModelBasedRiskFactors(RiskContext context, Map<String, Object> features) {
        List<RiskFactor> riskFactors = new ArrayList<>();

        // 高金额风险
        Double amount = (Double) features.get("transaction_amount");
        if (amount != null && amount > 50000) {
            riskFactors.add(new RiskFactor(
                    "MODEL-FACTOR-HIGH-AMOUNT-" + System.currentTimeMillis(),
                    RiskFactor.RiskType.FRAUD,
                    4,
                    "模型检测到高金额交易风险",
                    Map.of("amount", amount, "threshold", 50000),
                    LocalDateTime.now()
            ));
        }

        // 异常时间风险
        Integer hour = (Integer) features.get("hour_of_day");
        if (hour != null && (hour >= 2 && hour <= 5)) {
            riskFactors.add(new RiskFactor(
                    "MODEL-FACTOR-UNUSUAL-TIME-" + System.currentTimeMillis(),
                    RiskFactor.RiskType.FRAUD,
                    2,
                    "模型检测到异常交易时间",
                    Map.of("hour", hour, "time_range", "LATE_NIGHT"),
                    LocalDateTime.now()
            ));
        }

        // 高频交易风险
        Integer frequency = (Integer) features.get("transaction_frequency");
        if (frequency != null && frequency > 20) {
            riskFactors.add(new RiskFactor(
                    "MODEL-FACTOR-HIGH-FREQUENCY-" + System.currentTimeMillis(),
                    RiskFactor.RiskType.FRAUD,
                    3,
                    "模型检测到高频交易风险",
                    Map.of("frequency", frequency, "threshold", 20),
                    LocalDateTime.now()
            ));
        }

        return riskFactors;
    }

    /**
     * 生成模型建议
     */
    private List<String> generateModelRecommendations(Integer riskScore, List<RiskFactor> riskFactors) {
        List<String> recommendations = new ArrayList<>();

        if (riskScore >= 80) {
            recommendations.add("模型建议拒绝此交易");
            recommendations.add("建议进行人工审核");
        } else if (riskScore >= 60) {
            recommendations.add("模型建议要求额外验证");
            recommendations.add("建议加强监控");
        } else if (riskScore >= 40) {
            recommendations.add("模型建议正常处理，但保持关注");
        } else {
            recommendations.add("模型建议正常处理");
        }

        // 基于风险因素的建议
        for (RiskFactor factor : riskFactors) {
            switch (factor.getRiskType()) {
                case FRAUD -> recommendations.add("建议检查交易真实性");
                case ACCOUNT_TAKEOVER -> recommendations.add("建议验证用户身份");
                case MONEY_LAUNDERING -> recommendations.add("建议上报合规部门");
            }
        }

        return recommendations.stream().distinct().collect(Collectors.toList());
    }

    /**
     * 构建预测详情
     */
    private Map<String, Object> buildPredictionDetails(Map<String, Object> features, Integer riskScore, Double confidence) {
        Map<String, Object> details = new HashMap<>();
        details.put("feature_count", features.size());
        details.put("risk_score", riskScore);
        details.put("confidence", confidence);
        details.put("model_type", "RANDOM_FOREST");
        details.put("prediction_method", "ENSEMBLE");
        return details;
    }

    // ========== 内部类实现 ==========

    record RiskModelResultImpl(
            String modelId,
            String modelVersion,
            String predictionId,
            Integer riskScore,
            Double confidence,
            List<RiskFactor> riskFactors,
            List<String> recommendations,
            Map<String, Object> features,
            Map<String, Object> predictionDetails,
            LocalDateTime predictionTime,
            Long predictionDuration
    ) implements RiskModelResult {}

    record TrainingResultImpl(
            String trainingId,
            String modelId,
            String modelVersion,
            boolean isSuccess,
            Double accuracy,
            Double precision,
            Double recall,
            Double f1Score,
            Map<String, Object> trainingMetrics,
            LocalDateTime startTime,
            LocalDateTime endTime,
            Long trainingDuration,
            String errorMessage
    ) implements TrainingResult {}

    record ModelPerformanceImpl(
            String modelId,
            String modelVersion,
            Double accuracy,
            Double precision,
            Double recall,
            Double f1Score,
            Double auc,
            Map<String, Double> metricsByClass,
            Integer totalSamples,
            LocalDateTime evaluationTime
    ) implements ModelPerformance {}

    record ModelInfoImpl(
            String modelId,
            String modelName,
            String modelVersion,
            String modelType,
            String description,
            String status,
            LocalDateTime createdAt,
            LocalDateTime updatedAt,
            String createdBy,
            Map<String, Object> modelConfig,
            Map<String, Object> performanceMetrics
    ) implements ModelInfo {}
}