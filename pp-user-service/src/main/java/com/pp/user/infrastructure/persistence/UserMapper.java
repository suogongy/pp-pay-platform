package com.pp.user.infrastructure.persistence;

import com.pp.user.domain.User;
import com.pp.user.domain.UserStatus;
import com.pp.user.domain.VerificationStatus;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import lombok.extern.slf4j.Slf4j;

import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 用户领域对象与数据实体转换器
 *
 * @author PP Payment Platform
 */
@Slf4j
@Component
public class UserMapper {

    private final ObjectMapper objectMapper = new ObjectMapper();

    /**
     * 领域对象转数据实体
     *
     * @param user 领域对象
     * @return 数据实体
     */
    public UserEntity toEntity(User user) {
        if (user == null) {
            return null;
        }

        return UserEntity.builder()
                .userId(user.getUserId())
                .username(user.getUsername())
                .email(user.getEmail())
                .phone(user.getPhone())
                .realName(user.getRealName())
                .idCard(user.getIdCard())
                .status(user.getStatus())
                .verificationStatus(user.getVerificationStatus())
                .locked(user.getLocked())
                .lockReason(user.getLockReason())
                .lockedAt(user.getLockedAt())
                .lockExpireAt(user.getLockExpireAt())
                .lastLoginAt(user.getLastLoginAt())
                .lastLoginIp(user.getLastLoginIp())
                .createdAt(user.getCreatedAt())
                .updatedAt(user.getUpdatedAt())
                .version(user.getVersion())
                .build();
    }

    /**
     * 数据实体转领域对象
     *
     * @param entity 数据实体
     * @return 领域对象
     */
    public User toDomain(UserEntity entity) {
        if (entity == null) {
            return null;
        }

        User user = User.builder()
                .userId(entity.getUserId())
                .username(entity.getUsername())
                .email(entity.getEmail())
                .phone(entity.getPhone())
                .realName(entity.getRealName())
                .idCard(entity.getIdCard())
                .status(entity.getStatus())
                .verificationStatus(entity.getVerificationStatus())
                .locked(entity.getLocked())
                .lockReason(entity.getLockReason())
                .lockedAt(entity.getLockedAt())
                .lockExpireAt(entity.getLockExpireAt())
                .lastLoginAt(entity.getLastLoginAt())
                .lastLoginIp(entity.getLastLoginIp())
                .createdAt(entity.getCreatedAt())
                .updatedAt(entity.getUpdatedAt())
                .version(entity.getVersion())
                .build();

        // 清除未提交的事件，因为从数据库加载的聚合根不应该有待处理的事件
        user.markEventsAsCommitted();

        return user;
    }

    /**
     * 领域对象列表转数据实体列表
     *
     * @param users 领域对象列表
     * @return 数据实体列表
     */
    public List<UserEntity> toEntityList(List<User> users) {
        if (users == null || users.isEmpty()) {
            return List.of();
        }

        return users.stream()
                .map(this::toEntity)
                .collect(java.util.stream.Collectors.toList());
    }

    /**
     * 数据实体列表转领域对象列表
     *
     * @param entities 数据实体列表
     * @return 领域对象列表
     */
    public List<User> toDomainList(List<UserEntity> entities) {
        if (entities == null || entities.isEmpty()) {
            return List.of();
        }

        return entities.stream()
                .map(this::toDomain)
                .collect(java.util.stream.Collectors.toList());
    }

    /**
     * 对象序列化为JSON
     *
     * @param obj 对象
     * @return JSON字符串
     */
    private String toJson(Object obj) {
        try {
            return objectMapper.writeValueAsString(obj);
        } catch (JsonProcessingException e) {
            log.error("对象序列化失败", e);
            return null;
        }
    }

    /**
     * JSON反序列化为对象
     *
     * @param json JSON字符串
     * @param clazz 目标类型
     * @param <T> 泛型类型
     * @return 对象
     */
    private <T> T fromJson(String json, Class<T> clazz) {
        try {
            return objectMapper.readValue(json, clazz);
        } catch (JsonProcessingException e) {
            log.error("JSON反序列化失败", e);
            return null;
        }
    }
}