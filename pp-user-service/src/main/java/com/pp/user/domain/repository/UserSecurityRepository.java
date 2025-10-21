package com.pp.user.domain.repository;

import com.pp.user.domain.UserSecurity;
import com.pp.user.domain.RiskLevel;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * 用户安全仓储接口
 *
 * 仓储职责：用户安全实体的持久化和查询
 * 遵循原则：安全数据保护，审计完整性
 *
 * @author PP Payment Platform
 */
public interface UserSecurityRepository {

    /**
     * 保存用户安全信息
     *
     * @param security 用户安全实体
     * @return 保存后的用户安全实体
     */
    UserSecurity save(UserSecurity security);

    /**
     * 根据用户ID查找安全信息
     *
     * @param userId 用户ID
     * @return 用户安全实体
     */
    Optional<UserSecurity> findByUserId(String userId);

    /**
     * 根据安全ID查找安全信息
     *
     * @param securityId 安全ID
     * @return 用户安全实体
     */
    Optional<UserSecurity> findBySecurityId(String securityId);

    /**
     * 检查用户安全信息是否存在
     *
     * @param userId 用户ID
     * @return 是否存在
     */
    boolean existsByUserId(String userId);

    /**
     * 根据风险等级查找用户
     *
     * @param riskLevel 风险等级
     * @param page 页码
     * @param size 页面大小
     * @return 用户安全信息列表
     */
    List<UserSecurity> findByRiskLevel(RiskLevel riskLevel, int page, int size);

    /**
     * 查找高风险用户
     *
     * @param page 页码
     * @param size 页面大小
     * @return 高风险用户安全信息列表
     */
    List<UserSecurity> findHighRiskUsers(int page, int size);

    /**
     * 查找启用生物识别的用户
     *
     * @param page 页码
     * @param size 页面大小
     * @return 启用生物识别的用户安全信息列表
     */
    List<UserSecurity> findBiometricEnabledUsers(int page, int size);

    /**
     * 查找安全评分低于阈值的用户
     *
     * @param threshold 阈值
     * @param page 页码
     * @param size 页面大小
     * @return 低安全评分用户安全信息列表
     */
    List<UserSecurity> findLowSecurityScoreUsers(int threshold, int page, int size);

    /**
     * 查找最近有安全事件的用户
     *
     * @param afterTime 在此时间之后有事件
     * @param page 页码
     * @param size 页面大小
     * @return 最近有安全事件的用户安全信息列表
     */
    List<UserSecurity> findUsersWithRecentSecurityEvents(LocalDateTime afterTime, int page, int size);

    /**
     * 查找长期未进行安全检查的用户
     *
     * @param beforeTime 在此时间之前检查
     * @param page 页码
     * @param size 页面大小
     * @return 长期未安全检查的用户安全信息列表
     */
    List<UserSecurity> findUsersWithoutRecentSecurityCheck(LocalDateTime beforeTime, int page, int size);

    /**
     * 统计各风险等级的用户数量
     *
     * @return 风险等级统计结果
     */
    java.util.Map<RiskLevel, Long> countByRiskLevels();

    /**
     * 统计启用生物识别的用户数量
     *
     * @return 启用生物识别用户数量
     */
    long countBiometricEnabledUsers();

    /**
     * 统计安全评分分布
     *
     * @return 安全评分分布统计
     */
    java.util.Map<String, Long> countBySecurityScoreRanges();

    /**
     * 统计平均安全评分
     *
     * @return 平均安全评分
     */
    double getAverageSecurityScore();

    /**
     * 更新风险等级
     *
     * @param userId 用户ID
     * @param riskLevel 新风险等级
     */
    void updateRiskLevel(String userId, RiskLevel riskLevel);

    /**
     * 更新安全评分
     *
     * @param userId 用户ID
     * @param securityScore 新安全评分
     */
    void updateSecurityScore(String userId, Integer securityScore);

    /**
     * 启用生物识别
     *
     * @param userId 用户ID
     * @param biometricType 生物识别类型
     */
    void enableBiometric(String userId, String biometricType);

    /**
     * 禁用生物识别
     *
     * @param userId 用户ID
     */
    void disableBiometric(String userId);

    /**
     * 添加受信任设备
     *
     * @param userId 用户ID
     * @param deviceId 设备ID
     * @param deviceName 设备名称
     * @param deviceType 设备类型
     * @param clientIp 客户端IP
     */
    void addTrustedDevice(String userId, String deviceId, String deviceName,
                         String deviceType, String clientIp);

    /**
     * 移除受信任设备
     *
     * @param userId 用户ID
     * @param deviceId 设备ID
     */
    void removeTrustedDevice(String userId, String deviceId);

    /**
     * 添加白名单IP
     *
     * @param userId 用户ID
     * @param ip IP地址
     */
    void addWhitelistIp(String userId, String ip);

    /**
     * 移除白名单IP
     *
     * @param userId 用户ID
     * @param ip IP地址
     */
    void removeWhitelistIp(String userId, String ip);

    /**
     * 更新最后安全检查时间
     *
     * @param userId 用户ID
     * @param checkTime 检查时间
     */
    void updateLastSecurityCheckTime(String userId, LocalDateTime checkTime);

    /**
     * 更新最后风险评估时间
     *
     * @param userId 用户ID
     * @param assessmentTime 评估时间
     */
    void updateLastRiskAssessmentTime(String userId, LocalDateTime assessmentTime);

    /**
     * 删除用户安全信息
     *
     * @param userId 用户ID
     */
    void deleteByUserId(String userId);

    /**
     * 查找需要进行风险评估的用户
     *
     * @param limit 限制数量
     * @return 需要评估的用户安全信息列表
     */
    List<UserSecurity> findUsersNeedingRiskAssessment(int limit);

    /**
     * 批量更新风险等级
     *
     * @param userIds 用户ID列表
     * @param riskLevel 新风险等级
     */
    void updateRiskLevelBatch(List<String> userIds, RiskLevel riskLevel);

    /**
     * 查找有特定数量受信任设备的用户
     *
     * @param deviceCount 设备数量
     * @param operator 比较操作符 (>, >=, <, <=, =)
     * @param page 页码
     * @param size 页面大小
     * @return 用户安全信息列表
     */
    List<UserSecurity> findUsersByTrustedDeviceCount(int deviceCount, String operator, int page, int size);
}