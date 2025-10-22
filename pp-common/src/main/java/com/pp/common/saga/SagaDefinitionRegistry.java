package com.pp.common.saga;

import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Saga定义注册表
 * 管理所有Saga定义
 *
 * @author PP Team
 * @version 1.0.0
 */
@Component
public class SagaDefinitionRegistry {

    private final Map<String, SagaDefinition> definitions = new ConcurrentHashMap<>();

    /**
     * 注册Saga定义
     */
    public void register(SagaDefinition definition) {
        if (definition == null) {
            throw new IllegalArgumentException("Saga定义不能为空");
        }

        if (!definition.isValid()) {
            throw new IllegalArgumentException("无效的Saga定义: " + definition.getSagaType());
        }

        definitions.put(definition.getSagaType(), definition);
    }

    /**
     * 获取Saga定义
     */
    public SagaDefinition getDefinition(String sagaType) {
        return definitions.get(sagaType);
    }

    /**
     * 移除Saga定义
     */
    public SagaDefinition remove(String sagaType) {
        return definitions.remove(sagaType);
    }

    /**
     * 获取所有Saga定义
     */
    public List<SagaDefinition> getAllDefinitions() {
        return List.copyOf(definitions.values());
    }

    /**
     * 检查Saga定义是否存在
     */
    public boolean contains(String sagaType) {
        return definitions.containsKey(sagaType);
    }

    /**
     * 清空所有定义
     */
    public void clear() {
        definitions.clear();
    }

    /**
     * 获取定义数量
     */
    public int size() {
        return definitions.size();
    }
}