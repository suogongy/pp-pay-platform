/**
 * 通知模板DTO
 *
 * 用于传输通知模板数据的对象
 */

package com.pp.notification.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * 通知模板DTO
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class NotificationTemplateDTO {

    /**
     * 模板ID
     */
    private String templateId;

    /**
     * 模板名称
     */
    private String name;

    /**
     * 模板描述
     */
    private String description;

    /**
     * 通知类型
     */
    private String notificationType;

    /**
     * 适用的收件人类型
     */
    private String recipientType;

    /**
     * 模板标题
     */
    private String titleTemplate;

    /**
     * 模板内容
     */
    private String contentTemplate;

    /**
     * 模板变量定义
     */
    private List<TemplateVariableDTO> variables;

    /**
     * 默认投递渠道
     */
    private List<String> defaultDeliveryChannels;

    /**
     * 默认优先级
     */
    private String defaultPriority;

    /**
     * 版本号
     */
    private String version;

    /**
     * 状态
     */
    private String status;

    /**
     * 是否为默认模板
     */
    private Boolean isDefault;

    /**
     * 模板分类
     */
    private String category;

    /**
     * 标签
     */
    private List<String> tags;

    /**
     * 扩展配置
     */
    private Map<String, Object> configuration;

    /**
     * 使用统计
     */
    private TemplateUsageStatisticsDTO usageStatistics;

    /**
     * 创建者
     */
    private String createdBy;

    /**
     * 更新者
     */
    private String updatedBy;

    /**
     * 创建时间
     */
    private LocalDateTime createdAt;

    /**
     * 更新时间
     */
    private LocalDateTime updatedAt;

    /**
     * 创建用于新建模板的DTO
     */
    public static NotificationTemplateDTO forCreation(String name, String description,
                                                     String notificationType, String recipientType,
                                                     String titleTemplate, String contentTemplate,
                                                     List<TemplateVariableDTO> variables,
                                                     List<String> defaultDeliveryChannels,
                                                     String defaultPriority,
                                                     String category,
                                                     List<String> tags,
                                                     Map<String, Object> configuration,
                                                     String createdBy) {
        return NotificationTemplateDTO.builder()
                .templateId(java.util.UUID.randomUUID().toString())
                .name(name)
                .description(description)
                .notificationType(notificationType)
                .recipientType(recipientType)
                .titleTemplate(titleTemplate)
                .contentTemplate(contentTemplate)
                .variables(variables)
                .defaultDeliveryChannels(defaultDeliveryChannels)
                .defaultPriority(defaultPriority != null ? defaultPriority : "NORMAL")
                .version("1.0")
                .status("ACTIVE")
                .isDefault(false)
                .category(category)
                .tags(tags)
                .configuration(configuration)
                .usageStatistics(new TemplateUsageStatisticsDTO())
                .createdBy(createdBy)
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();
    }

    /**
     * 验证DTO
     */
    public boolean isValid() {
        return name != null && !name.trim().isEmpty() &&
               notificationType != null && !notificationType.trim().isEmpty() &&
               recipientType != null && !recipientType.trim().isEmpty() &&
               titleTemplate != null && !titleTemplate.trim().isEmpty() &&
               contentTemplate != null && !contentTemplate.trim().isEmpty() &&
               isValidStatus(status) &&
               isValidPriority(defaultPriority);
    }

    /**
     * 验证状态
     */
    private boolean isValidStatus(String status) {
        return "ACTIVE".equals(status) || "INACTIVE".equals(status) || 
               "DRAFT".equals(status) || "ARCHIVED".equals(status);
    }

    /**
     * 验证优先级
     */
    private boolean isValidPriority(String priority) {
        return "LOW".equals(priority) || "NORMAL".equals(priority) || 
               "HIGH".equals(priority) || "URGENT".equals(priority);
    }

    /**
     * 是否为激活状态
     */
    public boolean isActive() {
        return "ACTIVE".equals(status);
    }

    /**
     * 是否为草稿状态
     */
    public boolean isDraft() {
        return "DRAFT".equals(status);
    }

    /**
     * 是否可以用于通知
     */
    public boolean isUsable() {
        return isActive() && variables != null && !variables.isEmpty();
    }

    /**
     * 渲染标题
     */
    public String renderTitle(Map<String, Object> variables) {
        if (titleTemplate == null || variables == null) {
            return titleTemplate;
        }
        return renderTemplate(titleTemplate, variables);
    }

    /**
     * 渲染内容
     */
    public String renderContent(Map<String, Object> variables) {
        if (contentTemplate == null || variables == null) {
            return contentTemplate;
        }
        return renderTemplate(contentTemplate, variables);
    }

    /**
     * 渲染模板
     */
    private String renderTemplate(String template, Map<String, Object> variables) {
        String result = template;
        for (Map.Entry<String, Object> entry : variables.entrySet()) {
            String placeholder = "{{" + entry.getKey() + "}}";
            String value = entry.getValue() != null ? entry.getValue().toString() : "";
            result = result.replace(placeholder, value);
        }
        return result;
    }

    /**
     * 验证模板变量
     */
    public boolean validateVariables(Map<String, Object> variables) {
        if (this.variables == null || this.variables.isEmpty()) {
            return true;
        }

        for (TemplateVariableDTO templateVar : this.variables) {
            if (templateVar.isRequired() && 
                (variables == null || !variables.containsKey(templateVar.getName()) || 
                 variables.get(templateVar.getName()) == null || 
                 variables.get(templateVar.getName()).toString().trim().isEmpty())) {
                return false;
            }
        }
        return true;
    }

    /**
     * 获取必需变量列表
     */
    public List<String> getRequiredVariables() {
        if (variables == null) {
            return List.of();
        }
        return variables.stream()
                .filter(TemplateVariableDTO::isRequired)
                .map(TemplateVariableDTO::getName)
                .toList();
    }

    /**
     * 获取可选变量列表
     */
    public List<String> getOptionalVariables() {
        if (variables == null) {
            return List.of();
        }
        return variables.stream()
                .filter(var -> !var.isRequired())
                .map(TemplateVariableDTO::getName)
                .toList();
    }

    /**
     * 模板变量DTO
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class TemplateVariableDTO {

        /**
         * 变量名
         */
        private String name;

        /**
         * 变量描述
         */
        private String description;

        /**
         * 变量类型
         */
        private String type;

        /**
         * 是否必需
         */
        private Boolean required;

        /**
         * 默认值
         */
        private Object defaultValue;

        /**
         * 验证规则
         */
        private String validationRule;

        /**
         * 示例值
         */
        private Object exampleValue;
    }

    /**
     * 模板使用统计DTO
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class TemplateUsageStatisticsDTO {

        /**
         * 总使用次数
         */
        private Long totalUsageCount;

        /**
         * 成功使用次数
         */
        private Long successUsageCount;

        /**
         * 最后使用时间
         */
        private LocalDateTime lastUsedAt;

        /**
         * 本月使用次数
         */
        private Long monthlyUsageCount;

        /**
         * 本周使用次数
         */
        private Long weeklyUsageCount;

        /**
         * 今日使用次数
         */
        private Long dailyUsageCount;

        public TemplateUsageStatisticsDTO() {
            this.totalUsageCount = 0L;
            this.successUsageCount = 0L;
            this.monthlyUsageCount = 0L;
            this.weeklyUsageCount = 0L;
            this.dailyUsageCount = 0L;
        }
    }
}