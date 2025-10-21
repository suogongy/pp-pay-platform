package com.pp.user.domain.repository;

import com.pp.user.domain.User;
import com.pp.user.domain.UserStatus;
import com.pp.user.domain.VerificationStatus;

import java.util.List;
import java.util.Optional;

/**
 * 用户仓储接口
 *
 * 仓储职责：用户聚合根的持久化和查询
 * 遵循原则：聚合根完整性，单一入口点
 *
 * @author PP Payment Platform
 */
public interface UserRepository {

    /**
     * 保存用户聚合根
     *
     * @param user 用户聚合根
     * @return 保存后的用户聚合根
     */
    User save(User user);

    /**
     * 根据用户ID查找用户
     *
     * @param userId 用户ID
     * @return 用户聚合根
     */
    Optional<User> findById(String userId);

    /**
     * 根据用户名查找用户
     *
     * @param username 用户名
     * @return 用户聚合根
     */
    Optional<User> findByUsername(String username);

    /**
     * 根据邮箱查找用户
     *
     * @param email 邮箱
     * @return 用户聚合根
     */
    Optional<User> findByEmail(String email);

    /**
     * 根据手机号查找用户
     *
     * @param phone 手机号
     * @return 用户聚合根
     */
    Optional<User> findByPhone(String phone);

    /**
     * 检查用户名是否存在
     *
     * @param username 用户名
     * @return 是否存在
     */
    boolean existsByUsername(String username);

    /**
     * 检查邮箱是否存在
     *
     * @param email 邮箱
     * @return 是否存在
     */
    boolean existsByEmail(String email);

    /**
     * 检查手机号是否存在
     *
     * @param phone 手机号
     * @return 是否存在
     */
    boolean existsByPhone(String phone);

    /**
     * 根据状态查找用户
     *
     * @param status 用户状态
     * @param page 页码
     * @param size 页面大小
     * @return 用户列表
     */
    List<User> findByStatus(UserStatus status, int page, int size);

    /**
     * 根据认证状态查找用户
     *
     * @param verificationStatus 认证状态
     * @param page 页码
     * @param size 页面大小
     * @return 用户列表
     */
    List<User> findByVerificationStatus(VerificationStatus verificationStatus, int page, int size);

    /**
     * 查找被锁定的用户
     *
     * @param page 页码
     * @param size 页面大小
     * @return 被锁定的用户列表
     */
    List<User> findLockedUsers(int page, int size);

    /**
     * 根据创建时间范围查找用户
     *
     * @param startTime 开始时间
     * @param endTime 结束时间
     * @param page 页码
     * @param size 页面大小
     * @return 用户列表
     */
    List<User> findByCreatedAtBetween(java.time.LocalDateTime startTime,
                                    java.time.LocalDateTime endTime,
                                    int page, int size);

    /**
     * 搜索用户
     *
     * @param keyword 关键词（用户名、邮箱、手机号、真实姓名）
     * @param page 页码
     * @param size 页面大小
     * @return 用户列表
     */
    List<User> searchUsers(String keyword, int page, int size);

    /**
     * 统计用户总数
     *
     * @return 用户总数
     */
    long count();

    /**
     * 根据状态统计用户数量
     *
     * @param status 用户状态
     * @return 用户数量
     */
    long countByStatus(UserStatus status);

    /**
     * 根据认证状态统计用户数量
     *
     * @param verificationStatus 认证状态
     * @return 用户数量
     */
    long countByVerificationStatus(VerificationStatus verificationStatus);

    /**
     * 统计今日注册用户数量
     *
     * @return 今日注册用户数量
     */
    long countTodayRegistrations();

    /**
     * 统计活跃用户数量（最近30天登录）
     *
     * @return 活跃用户数量
     */
    long countActiveUsers();

    /**
     * 删除用户
     *
     * @param userId 用户ID
     */
    void deleteById(String userId);

    /**
     * 批量删除用户
     *
     * @param userIds 用户ID列表
     */
    void deleteByIds(List<String> userIds);

    /**
     * 更新用户状态
     *
     * @param userId 用户ID
     * @param status 新状态
     */
    void updateStatus(String userId, UserStatus status);

    /**
     * 批量更新用户状态
     *
     * @param userIds 用户ID列表
     * @param status 新状态
     */
    void updateStatusBatch(List<String> userIds, UserStatus status);

    /**
     * 更新用户认证状态
     *
     * @param userId 用户ID
     * @param verificationStatus 新认证状态
     */
    void updateVerificationStatus(String userId, VerificationStatus verificationStatus);

    /**
     * 查找需要处理的用户（如锁定过期需要解锁）
     *
     * @param limit 限制数量
     * @return 用户列表
     */
    List<User> findUsersToProcess(int limit);
}