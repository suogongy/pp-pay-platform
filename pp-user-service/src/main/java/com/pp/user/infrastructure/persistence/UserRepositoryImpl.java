package com.pp.user.infrastructure.persistence;

import com.pp.user.domain.User;
import com.pp.user.domain.UserStatus;
import com.pp.user.domain.VerificationStatus;
import com.pp.user.domain.repository.UserRepository;

import lombok.extern.slf4j.Slf4j;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import javax.persistence.EntityManager;
import javax.persistence.PersistenceContext;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * 用户仓储实现
 *
 * @author PP Payment Platform
 */
@Slf4j
@Repository
public class UserRepositoryImpl implements UserRepository {

    @PersistenceContext
    private EntityManager entityManager;

    @Autowired
    private UserJpaRepository jpaRepository;

    @Autowired
    private UserMapper userMapper;

    @Override
    public User save(User user) {
        log.debug("保存用户: userId={}", user.getUserId());

        UserEntity entity = userMapper.toEntity(user);
        UserEntity savedEntity = jpaRepository.save(entity);

        return userMapper.toDomain(savedEntity);
    }

    @Override
    public Optional<User> findById(String userId) {
        log.debug("根据ID查找用户: userId={}", userId);

        Optional<UserEntity> entityOpt = jpaRepository.findById(userId);
        return entityOpt.map(userMapper::toDomain);
    }

    @Override
    public Optional<User> findByUsername(String username) {
        log.debug("根据用户名查找用户: username={}", username);

        Optional<UserEntity> entityOpt = jpaRepository.findByUsername(username);
        return entityOpt.map(userMapper::toDomain);
    }

    @Override
    public Optional<User> findByEmail(String email) {
        log.debug("根据邮箱查找用户: email={}", email);

        Optional<UserEntity> entityOpt = jpaRepository.findByEmail(email);
        return entityOpt.map(userMapper::toDomain);
    }

    @Override
    public Optional<User> findByPhone(String phone) {
        log.debug("根据手机号查找用户: phone={}", phone);

        Optional<UserEntity> entityOpt = jpaRepository.findByPhone(phone);
        return entityOpt.map(userMapper::toDomain);
    }

    @Override
    public boolean existsByUsername(String username) {
        log.debug("检查用户名是否存在: username={}", username);
        return jpaRepository.existsByUsername(username);
    }

    @Override
    public boolean existsByEmail(String email) {
        log.debug("检查邮箱是否存在: email={}", email);
        return jpaRepository.existsByEmail(email);
    }

    @Override
    public boolean existsByPhone(String phone) {
        log.debug("检查手机号是否存在: phone={}", phone);
        return jpaRepository.existsByPhone(phone);
    }

    @Override
    public List<User> findByStatus(UserStatus status, int page, int size) {
        log.debug("根据状态查找用户: status={}, page={}, size={}", status, page, size);

        Pageable pageable = PageRequest.of(page, size);
        List<UserEntity> entities = jpaRepository.findByStatus(status, pageable);
        return entities.stream()
                .map(userMapper::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public List<User> findByVerificationStatus(VerificationStatus verificationStatus, int page, int size) {
        log.debug("根据认证状态查找用户: verificationStatus={}, page={}, size={}", verificationStatus, page, size);

        Pageable pageable = PageRequest.of(page, size);
        List<UserEntity> entities = jpaRepository.findByVerificationStatus(verificationStatus, pageable);
        return entities.stream()
                .map(userMapper::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public List<User> findLockedUsers(int page, int size) {
        log.debug("查找被锁定的用户: page={}, size={}", page, size);

        Pageable pageable = PageRequest.of(page, size);
        List<UserEntity> entities = jpaRepository.findByLockedTrue(pageable);
        return entities.stream()
                .map(userMapper::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public List<User> findByCreatedAtBetween(LocalDateTime startTime, LocalDateTime endTime, int page, int size) {
        log.debug("根据创建时间范围查找用户: startTime={}, endTime={}, page={}, size={}",
                startTime, endTime, page, size);

        Pageable pageable = PageRequest.of(page, size);
        List<UserEntity> entities = jpaRepository.findByCreatedAtBetween(startTime, endTime, pageable);
        return entities.stream()
                .map(userMapper::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public List<User> searchUsers(String keyword, int page, int size) {
        log.debug("搜索用户: keyword={}, page={}, size={}", keyword, page, size);

        Pageable pageable = PageRequest.of(page, size);
        List<UserEntity> entities = jpaRepository.searchUsers(keyword, pageable);
        return entities.stream()
                .map(userMapper::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public long count() {
        log.debug("统计用户总数");
        return jpaRepository.count();
    }

    @Override
    public long countByStatus(UserStatus status) {
        log.debug("根据状态统计用户数量: status={}", status);
        return jpaRepository.countByStatus(status);
    }

    @Override
    public long countByVerificationStatus(VerificationStatus verificationStatus) {
        log.debug("根据认证状态统计用户数量: verificationStatus={}", verificationStatus);
        return jpaRepository.countByVerificationStatus(verificationStatus);
    }

    @Override
    public long countTodayRegistrations() {
        log.debug("统计今日注册用户数量");
        LocalDateTime startOfDay = LocalDateTime.now().withHour(0).withMinute(0).withSecond(0).withNano(0);
        LocalDateTime endOfDay = startOfDay.plusDays(1);
        return jpaRepository.countByCreatedAtBetween(startOfDay, endOfDay);
    }

    @Override
    public long countActiveUsers() {
        log.debug("统计活跃用户数量");
        LocalDateTime thirtyDaysAgo = LocalDateTime.now().minusDays(30);
        return jpaRepository.countByStatusAndLastLoginAfter(UserStatus.ACTIVE, thirtyDaysAgo);
    }

    @Override
    public void deleteById(String userId) {
        log.info("删除用户: userId={}", userId);
        jpaRepository.deleteById(userId);
    }

    @Override
    public void deleteByIds(List<String> userIds) {
        log.info("批量删除用户: userIds={}", userIds);
        jpaRepository.deleteAllById(userIds);
    }

    @Override
    public void updateStatus(String userId, UserStatus status) {
        log.info("更新用户状态: userId={}, status={}", userId, status);
        jpaRepository.updateStatus(userId, status);
    }

    @Override
    public void updateStatusBatch(List<String> userIds, UserStatus status) {
        log.info("批量更新用户状态: userIds={}, status={}", userIds, status);
        jpaRepository.updateStatusBatch(userIds, status);
    }

    @Override
    public void updateVerificationStatus(String userId, VerificationStatus verificationStatus) {
        log.info("更新用户认证状态: userId={}, verificationStatus={}", userId, verificationStatus);
        jpaRepository.updateVerificationStatus(userId, verificationStatus);
    }

    @Override
    public List<User> findUsersToProcess(int limit) {
        log.debug("查找需要处理的用户: limit={}", limit);
        List<UserEntity> entities = jpaRepository.findUsersToProcess(limit);
        return entities.stream()
                .map(userMapper::toDomain)
                .collect(Collectors.toList());
    }

    /**
     * JPA接口
     */
    public interface UserJpaRepository extends JpaRepository<UserEntity, String> {
        Optional<UserEntity> findByUsername(String username);
        Optional<UserEntity> findByEmail(String email);
        Optional<UserEntity> findByPhone(String phone);
        boolean existsByUsername(String username);
        boolean existsByEmail(String email);
        boolean existsByPhone(String phone);
        List<UserEntity> findByStatus(UserStatus status, Pageable pageable);
        List<UserEntity> findByVerificationStatus(VerificationStatus verificationStatus, Pageable pageable);
        List<UserEntity> findByLockedTrue(Pageable pageable);
        List<UserEntity> findByCreatedAtBetween(LocalDateTime startTime, LocalDateTime endTime, Pageable pageable);

        @Query("SELECT u FROM UserEntity u WHERE " +
               "LOWER(u.username) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
               "LOWER(u.email) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
               "u.phone LIKE CONCAT('%', :keyword, '%') OR " +
               "LOWER(u.realName) LIKE LOWER(CONCAT('%', :keyword, '%'))")
        List<UserEntity> searchUsers(@Param("keyword") String keyword, Pageable pageable);

        long countByStatus(UserStatus status);
        long countByVerificationStatus(VerificationStatus verificationStatus);
        long countByCreatedAtBetween(LocalDateTime startTime, LocalDateTime endTime);
        long countByStatusAndLastLoginAfter(UserStatus status, LocalDateTime lastLoginAfter);

        @Modifying
        @Query("UPDATE UserEntity u SET u.status = :status WHERE u.userId = :userId")
        void updateStatus(@Param("userId") String userId, @Param("status") UserStatus status);

        @Modifying
        @Query("UPDATE UserEntity u SET u.status = :status WHERE u.userId IN :userIds")
        void updateStatusBatch(@Param("userIds") List<String> userIds, @Param("status") UserStatus status);

        @Modifying
        @Query("UPDATE UserEntity u SET u.verificationStatus = :verificationStatus WHERE u.userId = :userId")
        void updateVerificationStatus(@Param("userId") String userId, @Param("verificationStatus") VerificationStatus verificationStatus);

        @Query("SELECT u FROM UserEntity u WHERE " +
               "(u.locked = true AND u.lockExpireAt IS NOT NULL AND u.lockExpireAt < :now) OR " +
               "(u.locked = true AND u.lockExpireAt IS NULL)")
        List<UserEntity> findUsersToProcess(@Param("now") LocalDateTime now, Pageable pageable);

        default List<UserEntity> findUsersToProcess(int limit) {
            return findUsersToProcess(LocalDateTime.now(), PageRequest.of(0, limit));
        }
    }
}