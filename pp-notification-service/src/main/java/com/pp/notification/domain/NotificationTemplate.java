/**
 * 通知模板实体
 *
 * 管理通知模板的定义、版本控制和变量替换
 */

package com.pp.notification.domain;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 通知模板实体
 */
@Slf4j
@Data
public class NotificationTemplate {

    // 基本信息
    private String templateId;
    private String templateName;
    private String templateCode;
    private NotificationType templateType;
    private TemplateCategory category;

    // 模板内容
    private String subjectTemplate;
    private String contentTemplate;
    private String defaultLocale;

    // 变量定义
    private String variableDefinitions; // JSON格式存储变量定义
    private Map<String, VariableDefinition> variables;

    // 状态信息
    private TemplateStatus status;
    private Integer version;

    // 使用统计
    private Long usageCount;
    private LocalDateTime lastUsedAt;

    // 时间信息
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private LocalDateTime effectiveFrom;
    private LocalDateTime effectiveTo;

    // 扩展信息
    private String description;
    private String creatorId;
    private String tags;

    // JSON处理工具
    private static final ObjectMapper objectMapper = new ObjectMapper();
    private static final Pattern VARIABLE_PATTERN = Pattern.compile("\\{\\{(\\w+)\\}\\}");

    /**
     * 通知类型枚举
     */
    public enum NotificationType {
        PAYMENT_CREATED,
        PAYMENT_COMPLETED,
        PAYMENT_FAILED,
        PAYMENT_CANCELLED,
        REFUND_CREATED,
        REFUND_COMPLETED,
        REFUND_FAILED,
        MERCHANT_ACTIVATED,
        MERCHANT_SUSPENDED,
        RISK_ALERT,
        SETTLEMENT_COMPLETED,
        SYSTEM_ALERT
    }

    /**
     * 模板分类枚举
     */
    public enum TemplateCategory {
        BUSINESS,     // 业务通知
        MARKETING,    // 营销通知
        SYSTEM,       // 系统通知
        SECURITY,     // 安全通知
        FINANCIAL     // 财务通知
    }

    /**
     * 模板状态枚举
     */
    public enum TemplateStatus {
        DRAFT,        // 草稿
        ACTIVE,       // 激活
        INACTIVE,     // 停用
        ARCHIVED      // 归档
    }

    /**
     * 变量定义
     */
    @Data
    public static class VariableDefinition {
        private String name;
        private String type;
        private String description;
        private boolean required;
        private String defaultValue;
        private String validationRule;
    }

    /**
     * 默认构造函数
     */
    public NotificationTemplate() {
        this.createdAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
        this.status = TemplateStatus.DRAFT;
        this.version = 1;
        this.usageCount = 0L;
        this.defaultLocale = "zh_CN";
        this.variables = new HashMap<>();
    }

    /**
     * 创建模板
     */
    public static NotificationTemplate create(
            String templateName,
            String templateCode,
            NotificationType templateType,
            TemplateCategory category,
            String subjectTemplate,
            String contentTemplate,
            String creatorId
    ) {
        NotificationTemplate template = new NotificationTemplate();
        template.templateId = generateTemplateId();
        template.templateName = templateName;
        template.templateCode = templateCode;
        template.templateType = templateType;
        template.category = category;
        template.subjectTemplate = subjectTemplate;
        template.contentTemplate = contentTemplate;
        template.creatorId = creatorId;

        // 自动提取模板中的变量
        template.extractVariables();

        log.info("Created notification template: {} ({})", template.templateId, template.templateName);
        return template;
    }

    /**
     * 提取模板变量
     */
    public void extractVariables() {
        Map<String, VariableDefinition> extractedVariables = new HashMap<>();

        // 从主题模板中提取变量
        if (subjectTemplate != null) {
            extractVariablesFromText(subjectTemplate, extractedVariables);
        }

        // 从内容模板中提取变量
        if (contentTemplate != null) {
            extractVariablesFromText(contentTemplate, extractedVariables);
        }

        this.variables = extractedVariables;
        updateVariableDefinitions();

        log.info("Extracted {} variables from template: {}", extractedVariables.size(), templateId);
    }

    /**
     * 从文本中提取变量
     */
    private void extractVariablesFromText(String text, Map<String, VariableDefinition> variables) {
        Matcher matcher = VARIABLE_PATTERN.matcher(text);
        while (matcher.find()) {
            String variableName = matcher.group(1);
            if (!variables.containsKey(variableName)) {
                VariableDefinition definition = new VariableDefinition();
                definition.setName(variableName);
                definition.setType("string");
                definition.setRequired(true);
                definition.setDescription("自动提取的变量: " + variableName);
                variables.put(variableName, definition);
            }
        }
    }

    /**
     * 更新变量定义JSON
     */
    public void updateVariableDefinitions() {
        try {
            if (this.variables != null && !this.variables.isEmpty()) {
                this.variableDefinitions = objectMapper.writeValueAsString(this.variables);
            }
        } catch (JsonProcessingException e) {
            log.error("Failed to serialize variable definitions for template: {}", templateId, e);
        }
    }

    /**
     * 加载变量定义JSON
     */
    public void loadVariableDefinitions() {
        try {
            if (this.variableDefinitions != null && !this.variableDefinitions.isEmpty()) {
                this.variables = objectMapper.readValue(this.variableDefinitions,
                        objectMapper.getTypeFactory().constructMapType(Map.class, String.class, VariableDefinition.class));
            }
        } catch (JsonProcessingException e) {
            log.error("Failed to deserialize variable definitions for template: {}", templateId, e);
            this.variables = new HashMap<>();
        }
    }

    /**
     * 渲染主题
     */
    public String renderSubject(Map<String, Object> variables) {
        if (subjectTemplate == null) {
            return "";
        }
        return renderTemplate(subjectTemplate, variables);
    }

    /**
     * 渲染内容
     */
    public String renderContent(Map<String, Object> variables) {
        if (contentTemplate == null) {
            return "";
        }
        return renderTemplate(contentTemplate, variables);
    }

    /**
     * 渲染模板
     */
    public String renderTemplate(String template, Map<String, Object> variables) {
        if (template == null || template.isEmpty()) {
            return template;
        }

        String result = template;

        // 替换变量
        if (variables != null) {
            for (Map.Entry<String, Object> entry : variables.entrySet()) {
                String variable = "{{" + entry.getKey() + "}}";
                String value = entry.getValue() != null ? entry.getValue().toString() : "";
                result = result.replace(variable, value);
            }
        }

        // 替换未定义的变量为空字符串
        Matcher matcher = VARIABLE_PATTERN.matcher(result);
        result = matcher.replaceAll("");

        return result;
    }

    /**
     * 验证模板变量
     */
    public boolean validateVariables(Map<String, Object> variables) {
        if (this.variables == null || this.variables.isEmpty()) {
            return true;
        }

        for (Map.Entry<String, VariableDefinition> entry : this.variables.entrySet()) {
            String varName = entry.getKey();
            VariableDefinition definition = entry.getValue();

            // 检查必需变量
            if (definition.isRequired() && (variables == null || !variables.containsKey(varName))) {
                log.warn("Missing required variable: {} for template: {}", varName, templateId);
                return false;
            }

            // 检查变量类型
            if (variables != null && variables.containsKey(varName)) {
                Object value = variables.get(varName);
                if (!validateVariableType(value, definition.getType())) {
                    log.warn("Invalid type for variable: {} (expected: {}) for template: {}",
                            varName, definition.getType(), templateId);
                    return false;
                }
            }
        }

        return true;
    }

    /**
     * 验证变量类型
     */
    private boolean validateVariableType(Object value, String expectedType) {
        if (value == null) {
            return true;
        }

        switch (expectedType.toLowerCase()) {
            case "string":
                return value instanceof String;
            case "number":
            case "integer":
                return value instanceof Number;
            case "boolean":
                return value instanceof Boolean;
            case "date":
                return value instanceof String || value instanceof java.time.LocalDateTime;
            default:
                return true; // 未知类型默认通过
        }
    }

    /**
     * 添加变量定义
     */
    public void addVariable(String name, String type, String description, boolean required) {
        if (this.variables == null) {
            this.variables = new HashMap<>();
        }

        VariableDefinition definition = new VariableDefinition();
        definition.setName(name);
        definition.setType(type);
        definition.setDescription(description);
        definition.setRequired(required);

        this.variables.put(name, definition);
        updateVariableDefinitions();

        log.info("Added variable definition: {} ({}) to template: {}", name, type, templateId);
    }

    /**
     * 移除变量定义
     */
    public void removeVariable(String name) {
        if (this.variables != null) {
            this.variables.remove(name);
            updateVariableDefinitions();
            log.info("Removed variable definition: {} from template: {}", name, templateId);
        }
    }

    /**
     * 激活模板
     */
    public void activate() {
        if (this.status != TemplateStatus.DRAFT) {
            throw new IllegalStateException("Only draft templates can be activated");
        }

        this.status = TemplateStatus.ACTIVE;
        this.updatedAt = LocalDateTime.now();

        log.info("Activated template: {} ({})", templateId, templateName);
    }

    /**
     * 停用模板
     */
    public void deactivate() {
        if (this.status != TemplateStatus.ACTIVE) {
            throw new IllegalStateException("Only active templates can be deactivated");
        }

        this.status = TemplateStatus.INACTIVE;
        this.updatedAt = LocalDateTime.now();

        log.info("Deactivated template: {} ({})", templateId, templateName);
    }

    /**
     * 归档模板
     */
    public void archive() {
        this.status = TemplateStatus.ARCHIVED;
        this.updatedAt = LocalDateTime.now();

        log.info("Archived template: {} ({})", templateId, templateName);
    }

    /**
     * 创建新版本
     */
    public NotificationTemplate createNewVersion() {
        NotificationTemplate newVersion = new NotificationTemplate();
        newVersion.templateId = generateTemplateId();
        newVersion.templateName = this.templateName;
        newVersion.templateCode = this.templateCode;
        newVersion.templateType = this.templateType;
        newVersion.category = this.category;
        newVersion.subjectTemplate = this.subjectTemplate;
        newVersion.contentTemplate = this.contentTemplate;
        newVersion.defaultLocale = this.defaultLocale;
        newVersion.variables = new HashMap<>(this.variables);
        newVersion.variableDefinitions = this.variableDefinitions;
        newVersion.status = TemplateStatus.DRAFT;
        newVersion.version = this.version + 1;
        newVersion.description = "基于版本 " + this.version + " 创建的新版本";
        newVersion.creatorId = this.creatorId;
        newVersion.tags = this.tags;

        log.info("Created new version: {} for template: {} (previous version: {})",
                newVersion.getVersion(), templateId, this.version);

        return newVersion;
    }

    /**
     * 增加使用次数
     */
    public void incrementUsageCount() {
        this.usageCount++;
        this.lastUsedAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
    }

    /**
     * 获取变量列表
     */
    public Map<String, VariableDefinition> getVariables() {
        if (this.variables == null) {
            loadVariableDefinitions();
        }
        return this.variables;
    }

    /**
     * 检查模板是否有效
     */
    public boolean isValid() {
        return this.status == TemplateStatus.ACTIVE &&
               (this.effectiveFrom == null || !this.effectiveFrom.isAfter(LocalDateTime.now())) &&
               (this.effectiveTo == null || !this.effectiveTo.isBefore(LocalDateTime.now()));
    }

    /**
     * 检查模板是否过期
     */
    public boolean isExpired() {
        return this.effectiveTo != null && this.effectiveTo.isBefore(LocalDateTime.now());
    }

    /**
     * 检查模板是否尚未生效
     */
    public boolean isNotYetEffective() {
        return this.effectiveFrom != null && this.effectiveFrom.isAfter(LocalDateTime.now());
    }

    /**
     * 生成模板ID
     */
    private static String generateTemplateId() {
        return "TPL_" + System.currentTimeMillis() + "_" +
               UUID.randomUUID().toString().substring(0, 8).toUpperCase();
    }

    @Override
    public String toString() {
        return "NotificationTemplate{" +
                "templateId='" + templateId + '\'' +
                ", templateName='" + templateName + '\'' +
                ", templateCode='" + templateCode + '\'' +
                ", templateType=" + templateType +
                ", category=" + category +
                ", status=" + status +
                ", version=" + version +
                ", usageCount=" + usageCount +
                ", createdAt=" + createdAt +
                '}';
    }
}