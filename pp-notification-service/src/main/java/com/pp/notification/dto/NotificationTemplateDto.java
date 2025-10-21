/**
 * 通知模板数据传输对象
 */

package com.pp.notification.dto;

import lombok.Data;
import lombok.experimental.Accessors;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * 通知模板数据传输对象
 */
@Data
@Accessors(chain = true)
public class NotificationTemplateDto {

    /**
     * 模板ID
     */
    private String templateId;

    /**
     * 模板代码
     */
    @NotBlank(message = "模板代码不能为空")
    @Size(max = 50, message = "模板代码长度不能超过50")
    private String templateCode;

    /**
     * 模板名称
     */
    @NotBlank(message = "模板名称不能为空")
    @Size(max = 100, message = "模板名称长度不能超过100")
    private String templateName;

    /**
     * 模板描述
     */
    @Size(max = 500, message = "模板描述长度不能超过500")
    private String description;

    /**
     * 模板类型
     */
    @NotNull(message = "模板类型不能为空")
    private TemplateTypeDto templateType;

    /**
     * 模板分类
     */
    @NotNull(message = "模板分类不能为空")
    private TemplateCategoryDto category;

    /**
     * 主题模板
     */
    @Size(max = 200, message = "主题模板长度不能超过200")
    private String subjectTemplate;

    /**
     * 内容模板
     */
    @NotBlank(message = "内容模板不能为空")
    @Size(max = 2000, message = "内容模板长度不能超过2000")
    private String contentTemplate;

    /**
     * HTML内容模板
     */
    @Size(max = 5000, message = "HTML内容模板长度不能超过5000")
    private String htmlContentTemplate;

    /**
     * 模板变量定义
     */
    private List<TemplateVariableDto> variables;

    /**
     * 模板状态
     */
    private TemplateStatusDto status;

    /**
     * 版本号
     */
    private Integer version;

    /**
     * 标签
     */
    private List<String> tags;

    /**
     * 创建者ID
     */
    private String creatorId;

    /**
     * 创建者姓名
     */
    private String creatorName;

    /**
     * 生效时间
     */
    private LocalDateTime effectiveFrom;

    /**
     * 失效时间
     */
    private LocalDateTime effectiveTo;

    /**
     * 使用次数
     */
    private Long usageCount;

    /**
     * 最后使用时间
     */
    private LocalDateTime lastUsedAt;

    /**
     * 创建时间
     */
    private LocalDateTime createdAt;

    /**
     * 更新时间
     */
    private LocalDateTime updatedAt;

    /**
     * 模板类型枚举
     */
    public enum TemplateTypeDto {
        EMAIL("email", "邮件模板"),
        SMS("sms", "短信模板"),
        WEBHOOK("webhook", "Webhook模板"),
        DINGTALK("dingtalk", "钉钉模板"),
        WECHAT("wechat", "微信模板"),
        PUSH("push", "推送模板");

        private final String code;
        private final String description;

        TemplateTypeDto(String code, String description) {
            this.code = code;
            this.description = description;
        }

        public String getCode() { return code; }
        public String getDescription() { return description; }
    }

    /**
     * 模板分类枚举
     */
    public enum TemplateCategoryDto {
        PAYMENT("payment", "支付通知"),
        REFUND("refund", "退款通知"),
        ACCOUNT("account", "账户通知"),
        SECURITY("security", "安全通知"),
        MARKETING("marketing", "营销通知"),
        SYSTEM("system", "系统通知"),
        VERIFICATION("verification", "验证码通知");

        private final String code;
        private final String description;

        TemplateCategoryDto(String code, String description) {
            this.code = code;
            this.description = description;
        }

        public String getCode() { return code; }
        public String getDescription() { return description; }
    }

    /**
     * 模板状态枚举
     */
    public enum TemplateStatusDto {
        DRAFT("draft", "草稿"),
        ACTIVE("active", "激活"),
        INACTIVE("inactive", "停用"),
        ARCHIVED("archived", "已归档");

        private final String code;
        private final String description;

        TemplateStatusDto(String code, String description) {
            this.code = code;
            this.description = description;
        }

        public String getCode() { return code; }
        public String getDescription() { return description; }
    }

    /**
     * 模板变量定义
     */
    @Data
    @Accessors(chain = true)
    public static class TemplateVariableDto {
        private String name;
        private String type;
        private String description;
        private String defaultValue;
        private Boolean required = false;
        private String validationRule;
    }

    /**
     * 创建模板请求DTO
     */
    @Data
    @Accessors(chain = true)
    public static class CreateTemplateRequest {
        @NotBlank(message = "模板代码不能为空")
        @Size(max = 50, message = "模板代码长度不能超过50")
        private String templateCode;

        @NotBlank(message = "模板名称不能为空")
        @Size(max = 100, message = "模板名称长度不能超过100")
        private String templateName;

        @Size(max = 500, message = "模板描述长度不能超过500")
        private String description;

        @NotNull(message = "模板类型不能为空")
        private TemplateTypeDto templateType;

        @NotNull(message = "模板分类不能为空")
        private TemplateCategoryDto category;

        @Size(max = 200, message = "主题模板长度不能超过200")
        private String subjectTemplate;

        @NotBlank(message = "内容模板不能为空")
        private String contentTemplate;

        @Size(max = 5000, message = "HTML内容模板长度不能超过5000")
        private String htmlContentTemplate;

        private List<TemplateVariableDto> variables;

        private List<String> tags;

        private LocalDateTime effectiveFrom;

        private LocalDateTime effectiveTo;
    }

    /**
     * 更新模板请求DTO
     */
    @Data
    @Accessors(chain = true)
    public static class UpdateTemplateRequest {
        @Size(max = 100, message = "模板名称长度不能超过100")
        private String templateName;

        @Size(max = 500, message = "模板描述长度不能超过500")
        private String description;

        @Size(max = 200, message = "主题模板长度不能超过200")
        private String subjectTemplate;

        private String contentTemplate;

        @Size(max = 5000, message = "HTML内容模板长度不能超过5000")
        private String htmlContentTemplate;

        private List<TemplateVariableDto> variables;

        private TemplateStatusDto status;

        private List<String> tags;

        private LocalDateTime effectiveFrom;

        private LocalDateTime effectiveTo;
    }

    /**
     * 模板查询请求DTO
     */
    @Data
    @Accessors(chain = true)
    public static class TemplateQueryRequest {
        private String templateCode;
        private String templateName;
        private TemplateTypeDto templateType;
        private TemplateCategoryDto category;
        private TemplateStatusDto status;
        private String creatorId;
        private String tag;
        private Boolean includeInactive = false;
        private LocalDateTime effectiveFrom;
        private LocalDateTime effectiveTo;
        private Integer page = 0;
        private Integer size = 20;
        private String sortBy = "createdAt";
        private String sortDirection = "DESC";
    }

    /**
     * 模板响应DTO
     */
    @Data
    @Accessors(chain = true)
    public static class TemplateResponse {
        private String templateId;
        private String templateCode;
        private String templateName;
        private String description;
        private TemplateTypeDto templateType;
        private TemplateCategoryDto category;
        private String subjectTemplate;
        private String contentTemplate;
        private String htmlContentTemplate;
        private List<TemplateVariableDto> variables;
        private TemplateStatusDto status;
        private Integer version;
        private List<String> tags;
        private String creatorId;
        private String creatorName;
        private LocalDateTime effectiveFrom;
        private LocalDateTime effectiveTo;
        private Long usageCount;
        private LocalDateTime lastUsedAt;
        private LocalDateTime createdAt;
        private LocalDateTime updatedAt;
    }

    /**
     * 模板渲染请求DTO
     */
    @Data
    @Accessors(chain = true)
    public static class RenderTemplateRequest {
        @NotBlank(message = "模板ID不能为空")
        private String templateId;

        private Map<String, Object> variables;

        private Boolean useHtml = false;
    }

    /**
     * 模板渲染响应DTO
     */
    @Data
    @Accessors(chain = true)
    public static class RenderTemplateResponse {
        private String templateId;
        private String templateCode;
        private String renderedSubject;
        private String renderedContent;
        private String renderedHtmlContent;
        private Map<String, Object> usedVariables;
        private List<String> missingVariables;
        private LocalDateTime renderedAt;
    }

    /**
     * 模板预览请求DTO
     */
    @Data
    @Accessors(chain = true)
    public static class PreviewTemplateRequest {
        private String templateCode;

        private TemplateTypeDto templateType;

        private String subjectTemplate;

        @NotBlank(message = "内容模板不能为空")
        private String contentTemplate;

        private Map<String, Object> variables;

        private Boolean useHtml = false;
    }

    /**
     * 模板统计响应DTO
     */
    @Data
    @Accessors(chain = true)
    public static class TemplateStatisticsResponse {
        private Long totalTemplates;
        private Long activeTemplates;
        private Long draftTemplates;
        private Long inactiveTemplates;
        private Long archivedTemplates;
        private Map<String, Long> typeStatistics;
        private Map<String, Long> categoryStatistics;
        private List<TemplateUsageStatistics> mostUsedTemplates;
        private List<TemplateUsageStatistics> recentlyUsedTemplates;
        private LocalDateTime statisticsGeneratedAt;
    }

    /**
     * 模板使用统计
     */
    @Data
    @Accessors(chain = true)
    public static class TemplateUsageStatistics {
        private String templateId;
        private String templateCode;
        private String templateName;
        private Long usageCount;
        private LocalDateTime lastUsedAt;
    }
}