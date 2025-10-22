package com.pp.common.saga;

import java.util.Map;

/**
 * Saga步骤处理器接口
 * 定义Saga步骤的执行逻辑
 *
 * @author PP Team
 * @version 1.0.0
 */
public interface SagaStepHandler {

    /**
     * 处理Saga步骤
     *
     * @param context Saga上下文
     * @param parameters 步骤参数
     * @return 步骤执行结果
     */
    SagaStepResult handle(SagaContext context, Map<String, Object> parameters);

    /**
     * 获取处理器类型
     *
     * @return 处理器类型标识
     */
    String getHandlerType();

    /**
     * 是否支持补偿
     *
     * @return true如果支持补偿
     */
    default boolean supportsCompensation() {
        return false;
    }

    /**
     * 获取超时时间（毫秒）
     *
     * @return 超时时间，null表示使用默认超时
     */
    default Long getTimeoutMillis() {
        return null;
    }

    /**
     * 验证参数
     *
     * @param parameters 步骤参数
     * @return true如果参数有效
     */
    default boolean validateParameters(Map<String, Object> parameters) {
        return true;
    }
}