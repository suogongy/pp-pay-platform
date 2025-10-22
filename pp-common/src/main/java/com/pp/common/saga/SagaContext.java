package com.pp.common.saga;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Saga上下文
 * 保存Saga执行过程中的上下文数据
 *
 * @author PP Team
 * @version 1.0.0
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SagaContext {

    /**
     * Saga实例ID
     */
    private String sagaId;

    /**
     * Saga类型
     */
    private String sagaType;

    /**
     * 业务ID（如订单ID、支付ID等）
     */
    private String businessId;

    /**
     * 业务类型
     */
    private String businessType;

    /**
     * 租户ID
     */
    private String tenantId;

    /**
     * 用户ID
     */
    private String userId;

    /**
     * 触发者
     */
    private String initiator;

    /**
     * 创建时间
     */
    private LocalDateTime createdAt;

    /**
     * 上下文数据
     */
    private Map<String, Object> data;

    /**
     * 临时数据
     */
    private Map<String, Object> temporaryData;

    /**
     * 步骤结果
     */
    private Map<String, Object> stepResults;

    /**
     * 全局参数
     */
    private Map<String, Object> globalParameters;

    /**
     * 元数据
     */
    private Map<String, Object> metadata;

    /**
     * 构造方法
     */
    public SagaContext(String sagaType, String businessId, String businessType, String initiator) {
        this.sagaId = "SAGA-" + System.currentTimeMillis() + "-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        this.sagaType = sagaType;
        this.businessId = businessId;
        this.businessType = businessType;
        this.initiator = initiator;
        this.createdAt = LocalDateTime.now();
        this.data = new HashMap<>();
        this.temporaryData = new HashMap<>();
        this.stepResults = new HashMap<>();
        this.globalParameters = new HashMap<>();
        this.metadata = new HashMap<>();
    }

    /**
     * 设置上下文数据
     */
    public void setData(String key, Object value) {
        if (this.data == null) {
            this.data = new HashMap<>();
        }
        this.data.put(key, value);
    }

    /**
     * 获取上下文数据
     */
    @SuppressWarnings("unchecked")
    public <T> T getData(String key, Class<T> type) {
        if (this.data == null) {
            return null;
        }
        Object value = this.data.get(key);
        if (value != null && type.isInstance(value)) {
            return (T) value;
        }
        return null;
    }

    /**
     * 设置临时数据
     */
    public void setTemporaryData(String key, Object value) {
        if (this.temporaryData == null) {
            this.temporaryData = new HashMap<>();
        }
        this.temporaryData.put(key, value);
    }

    /**
     * 获取临时数据
     */
    @SuppressWarnings("unchecked")
    public <T> T getTemporaryData(String key, Class<T> type) {
        if (this.temporaryData == null) {
            return null;
        }
        Object value = this.temporaryData.get(key);
        if (value != null && type.isInstance(value)) {
            return (T) value;
        }
        return null;
    }

    /**
     * 设置步骤结果
     */
    public void setStepResult(String stepId, Object result) {
        if (this.stepResults == null) {
            this.stepResults = new HashMap<>();
        }
        this.stepResults.put(stepId, result);
    }

    /**
     * 获取步骤结果
     */
    @SuppressWarnings("unchecked")
    public <T> T getStepResult(String stepId, Class<T> type) {
        if (this.stepResults == null) {
            return null;
        }
        Object value = this.stepResults.get(stepId);
        if (value != null && type.isInstance(value)) {
            return (T) value;
        }
        return null;
    }

    /**
     * 设置全局参数
     */
    public void setGlobalParameter(String key, Object value) {
        if (this.globalParameters == null) {
            this.globalParameters = new HashMap<>();
        }
        this.globalParameters.put(key, value);
    }

    /**
     * 获取全局参数
     */
    @SuppressWarnings("unchecked")
    public <T> T getGlobalParameter(String key, Class<T> type) {
        if (this.globalParameters == null) {
            return null;
        }
        Object value = this.globalParameters.get(key);
        if (value != null && type.isInstance(value)) {
            return (T) value;
        }
        return null;
    }

    /**
     * 设置元数据
     */
    public void setMetadata(String key, Object value) {
        if (this.metadata == null) {
            this.metadata = new HashMap<>();
        }
        this.metadata.put(key, value);
    }

    /**
     * 获取元数据
     */
    @SuppressWarnings("unchecked")
    public <T> T getMetadata(String key, Class<T> type) {
        if (this.metadata == null) {
            return null;
        }
        Object value = this.metadata.get(key);
        if (value != null && type.isInstance(value)) {
            return (T) value;
        }
        return null;
    }

    /**
     * 复制上下文
     */
    public SagaContext copy() {
        SagaContext copy = new SagaContext();
        copy.sagaId = this.sagaId;
        copy.sagaType = this.sagaType;
        copy.businessId = this.businessId;
        copy.businessType = this.businessType;
        copy.tenantId = this.tenantId;
        copy.userId = this.userId;
        copy.initiator = this.initiator;
        copy.createdAt = this.createdAt;

        if (this.data != null) {
            copy.data = new HashMap<>(this.data);
        }
        if (this.temporaryData != null) {
            copy.temporaryData = new HashMap<>(this.temporaryData);
        }
        if (this.stepResults != null) {
            copy.stepResults = new HashMap<>(this.stepResults);
        }
        if (this.globalParameters != null) {
            copy.globalParameters = new HashMap<>(this.globalParameters);
        }
        if (this.metadata != null) {
            copy.metadata = new HashMap<>(this.metadata);
        }

        return copy;
    }

    /**
     * 清理临时数据
     */
    public void clearTemporaryData() {
        if (this.temporaryData != null) {
            this.temporaryData.clear();
        }
    }

    /**
     * 获取所有数据键
     */
    public java.util.Set<String> getAllDataKeys() {
        java.util.Set<String> keys = new java.util.HashSet<>();
        if (this.data != null) {
            keys.addAll(this.data.keySet());
        }
        if (this.temporaryData != null) {
            keys.addAll(this.temporaryData.keySet());
        }
        if (this.stepResults != null) {
            keys.addAll(this.stepResults.keySet());
        }
        if (this.globalParameters != null) {
            keys.addAll(this.globalParameters.keySet());
        }
        return keys;
    }
}