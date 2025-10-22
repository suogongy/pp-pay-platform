package com.pp.risk.repository;

import com.pp.risk.domain.RiskRule;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * 风险规则仓储
 *
 * @author PP Team
 * @version 1.0.0
 */
@Repository
public interface RiskRuleRepository extends MongoRepository<RiskRule, String> {

    /**
     * 根据状态查询
     */
    List<RiskRule> findByStatus(RiskRule.RuleStatus status);

    /**
     * 根据规则类型查询
     */
    List<RiskRule> findByRuleType(RiskRule.RuleType ruleType);

    /**
     * 根据风险类型查询
     */
    List<RiskRule> findByRiskType(RiskRule.RiskType riskType);

    /**
     * 根据规则代码查询
     */
    RiskRule findByRuleCode(String ruleCode);

    /**
     * 根据优先级范围查询
     */
    @Query("{ 'configuration.priority' : { $gte : ?0, $lte : ?1 } }")
    List<RiskRule> findByPriorityRange(Integer minPriority, Integer maxPriority);

    /**
     * 查找激活的规则
     */
    @Query("{ 'status' : 'ACTIVE' }")
    List<RiskRule> findActiveRules();

    /**
     * 根据标签查询
     */
    @Query("{ 'tags' : { $in : ?0 } }")
    List<RiskRule> findByTags(List<String> tags);

    /**
     * 根据创建者查询
     */
    List<RiskRule> findByCreatedBy(String createdBy);

    /**
     * 统计规则数量
     */
    @Query(value = "{ 'status' : ?0 }", count = true)
    Long countByStatus(RiskRule.RuleStatus status);
}