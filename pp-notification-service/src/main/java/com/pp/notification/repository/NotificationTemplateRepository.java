/**
 * 通知模板仓储接口
 */

package com.pp.notification.repository;

import com.pp.notification.domain.NotificationTemplate;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * 通知模板仓储接口
 */
@Repository
public interface NotificationTemplateRepository extends JpaRepository<NotificationTemplate, String> {

    /**
     * 根据模板代码和状态查询模板
     */
    Optional<NotificationTemplate> findByTemplateCodeAndStatus(
            @Param("templateCode") String templateCode,
            @Param("status") NotificationTemplate.TemplateStatus status
    );

    /**
     * 检查模板代码是否存在
     */
    boolean existsByTemplateCode(String templateCode);

    /**
     * 根据模板类型和状态查询模板
     */
    @Query("SELECT nt FROM NotificationTemplate nt WHERE nt.templateType = :templateType AND nt.status = :status")
    List<NotificationTemplate> findByTemplateTypeAndStatus(
            @Param("templateType") NotificationTemplate.NotificationType templateType,
            @Param("status") NotificationTemplate.TemplateStatus status
    );

    /**
     * 根据分类和状态查询模板
     */
    @Query("SELECT nt FROM NotificationTemplate nt WHERE nt.category = :category AND nt.status = :status")
    List<NotificationTemplate> findByCategoryAndStatus(
            @Param("category") NotificationTemplate.TemplateCategory category,
            @Param("status") NotificationTemplate.TemplateStatus status
    );

    /**
     * 根据创建者ID查询模板
     */
    @Query("SELECT nt FROM NotificationTemplate nt WHERE nt.creatorId = :creatorId ORDER BY nt.createdAt DESC")
    List<NotificationTemplate> findByCreatorIdOrderByCreatedAtDesc(@Param("creatorId") String creatorId);

    /**
     * 根据模板名称查询模板（模糊查询）
     */
    @Query("SELECT nt FROM NotificationTemplate nt WHERE nt.templateName LIKE %:templateName% ORDER BY nt.createdAt DESC")
    List<NotificationTemplate> findByTemplateNameContainingOrderByCreatedAtDesc(@Param("templateName") String templateName);

    /**
     * 查询有效的模板（在有效期内且状态为激活）
     */
    @Query("SELECT nt FROM NotificationTemplate nt WHERE nt.status = 'ACTIVE' AND (nt.effectiveFrom IS NULL OR nt.effectiveFrom <= CURRENT_TIMESTAMP) AND (nt.effectiveTo IS NULL OR nt.effectiveTo > CURRENT_TIMESTAMP)")
    List<NotificationTemplate> findValidTemplates();

    /**
     * 根据模板类型查询有效的模板
     */
    @Query("SELECT nt FROM NotificationTemplate nt WHERE nt.templateType = :templateType AND nt.status = 'ACTIVE' AND (nt.effectiveFrom IS NULL OR nt.effectiveFrom <= CURRENT_TIMESTAMP) AND (nt.effectiveTo IS NULL OR nt.effectiveTo > CURRENT_TIMESTAMP)")
    List<NotificationTemplate> findValidTemplatesByType(@Param("templateType") NotificationTemplate.NotificationType templateType);

    /**
     * 统计模板使用次数
     */
    @Query("SELECT SUM(nt.usageCount) FROM NotificationTemplate nt WHERE nt.templateId = :templateId")
    Long sumUsageCountByTemplateId(@Param("templateId") String templateId);

    /**
     * 根据使用频率排序查询模板
     */
    @Query("SELECT nt FROM NotificationTemplate nt WHERE nt.status = 'ACTIVE' ORDER BY nt.usageCount DESC, nt.lastUsedAt DESC")
    List<NotificationTemplate> findActiveTemplatesOrderByUsageCountDesc();

    /**
     * 查询草稿状态的模板
     */
    List<NotificationTemplate> findByStatus(NotificationTemplate.TemplateStatus.DRAFT);

    /**
     * 查询归档状态的模板
     */
    @Query("SELECT nt FROM NotificationTemplate nt WHERE nt.status = 'ARCHIVED' AND nt.updatedAt < :threshold")
    List<NotificationTemplate> findArchivedTemplatesBefore(@Param("threshold") java.time.LocalDateTime threshold);

    /**
     * 根据标签查询模板
     */
    @Query("SELECT nt FROM NotificationTemplate nt WHERE nt.tags LIKE %:tag% ORDER BY nt.createdAt DESC")
    List<NotificationTemplate> findByTagsContainingOrderByCreatedAtDesc(@Param("tag") String tag);
}