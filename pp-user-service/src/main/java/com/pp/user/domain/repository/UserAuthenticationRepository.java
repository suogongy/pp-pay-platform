package com.pp.user.domain.repository;

import com.pp.user.domain.UserAuthentication;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * 用户认证仓储接口
 *
 * 仓储职责：用户认证实体的持久化和查询
 * 遵循原则：认证数据安全，访问控制
 *
 * @author PP Payment Platform
 */
public interface UserAuthenticationRepository {

    /**
     * 保存用户认证信息
     *
     * @param authentication 用户认证实体
     * @return 保存后的用户认证实体
     */
    UserAuthentication save(UserAuthentication authentication);

    /**
     * 根据用户ID查找认证信息
     *
     * @param userId 用户ID
     * @return 用户认证实体
     */
    Optional<UserAuthentication> findByUserId(String userId);

    /**
     * 根据认证ID查找认证信息
     *
     * @param authenticationId 认证ID
     * @return 用户认证实体
     */
    Optional<UserAuthentication> findByAuthenticationId(String authenticationId);

    /**
     * 检查用户认证信息是否存在
     *
     * @param userId 用户ID
     * @return 是否存在
     */
    boolean existsByUserId(String userId);

    /**
     * 查找账户被锁定的用户
     *
     * @param page 页码
     * @param size 页面大小
     * @return 被锁定的用户认证信息列表
     */
    List<UserAuthentication> findLockedAccounts(int page, int size);

    /**
     * 查找需要强制修改密码的用户
     *
     * @param page 页码
     * @param size 页面大小
     * @return 需要强制修改密码的用户认证信息列表
     */
    List<UserAuthentication> findForcePasswordChangeUsers(int page, int size);

    /**
     * 查找启用两步验证的用户
     *
     * @param page 页码
     * @param size 页面大小
     * @return 启用两步验证的用户认证信息列表
     */
    List<UserAuthentication> findTwoFactorEnabledUsers(int page, int size);

    /**
     * 查找密码过期需要更新的用户
     *
     * @param beforeTime 在此时间之前创建的密码
     * @param page 页码
     * @param size 页面大小
     * @return 密码过期用户认证信息列表
     */
    List<UserAuthentication> findPasswordExpiredUsers(LocalDateTime beforeTime, int page, int size);

    /**
     * 查找最近登录失败的用户
     *
     * @param afterTime 在此时间之后失败
     * @param minFailures 最少失败次数
     * @param page 页码
     * @param size 页面大小
     * @return 最近登录失败的用户认证信息列表
     */
    List<UserAuthentication> findRecentLoginFailures(LocalDateTime afterTime,
                                                    int minFailures,
                                                    int page, int size);

    /**
     * 统计账户被锁定的用户数量
     *
     * @return 被锁定用户数量
     */
    long countLockedAccounts();

    /**
     * 统计启用两步验证的用户数量
     *
     * @return 启用两步验证用户数量
     */
    long countTwoFactorEnabledUsers();

    /**
     * 统计需要强制修改密码的用户数量
     *
     * @return 需要强制修改密码用户数量
     */
    long countForcePasswordChangeUsers();

    /**
     * 统计密码过期用户数量
     *
     * @param beforeTime 在此时间之前创建的密码
     * @return 密码过期用户数量
     */
    long countPasswordExpiredUsers(LocalDateTime beforeTime);

    /**
     * 更新密码
     *
     * @param userId 用户ID
     * @param newPassword 新密码（加密后）
     * @param passwordSalt 密码盐值
     */
    void updatePassword(String userId, String newPassword, String passwordSalt);

    /**
     * 重置登录失败计数
     *
     * @param userId 用户ID
     */
    void resetLoginFailureCount(String userId);

    /**
     * 增加登录失败计数
     *
     * @param userId 用户ID
     * @param clientIp 客户端IP
     * @return 更新后的失败次数
     */
    int incrementLoginFailureCount(String userId, String clientIp);

    /**
     * 锁定账户
     *
     * @param userId 用户ID
     * @param lockUntil 锁定到期时间
     */
    void lockAccount(String userId, LocalDateTime lockUntil);

    /**
     * 解锁账户
     *
     * @param userId 用户ID
     */
    void unlockAccount(String userId);

    /**
     * 启用两步验证
     *
     * @param userId 用户ID
     * @param secret 两步验证密钥
     * @param recoveryCodes 恢复码
     */
    void enableTwoFactor(String userId, String secret, String recoveryCodes);

    /**
     * 禁用两步验证
     *
     * @param userId 用户ID
     */
    void disableTwoFactor(String userId);

    /**
     * 设置强制修改密码
     *
     * @param userId 用户ID
     */
    void setForcePasswordChange(String userId);

    /**
     * 取消强制修改密码
     *
     * @param userId 用户ID
     */
    void cancelForcePasswordChange(String userId);

    /**
     * 删除用户认证信息
     *
     * @param userId 用户ID
     */
    void deleteByUserId(String userId);

    /**
     * 查找需要处理的账户（如锁定过期需要解锁）
     *
     * @param limit 限制数量
     * @return 需要处理的用户认证信息列表
     */
    List<UserAuthentication> findAccountsToProcess(int limit);
}