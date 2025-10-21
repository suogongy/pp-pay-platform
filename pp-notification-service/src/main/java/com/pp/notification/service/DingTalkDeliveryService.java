/**
 * 钉钉投递服务
 *
 * 负责通过钉钉渠道发送通知，支持消息推送、工作通知、机器人等多种形式
 */

package com.pp.notification.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.pp.notification.domain.DeliveryRecord;
import com.pp.notification.domain.Notification;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.InvalidKeyException;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDateTime;
import java.util.*;

/**
 * 钉钉投递服务
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DingTalkDeliveryService {

    private final ObjectMapper objectMapper;
    private final RestTemplate restTemplate;

    @Value("${notification.dingtalk.app-key:}")
    private String appKey;

    @Value("${notification.dingtalk.app-secret:}")
    private String appSecret;

    @Value("${notification.dingtalk.robot-webhook:}")
    private String robotWebhook;

    @Value("${notification.dingtalk.robot-secret:}")
    private String robotSecret;

    @Value("${notification.dingtalk.timeout:30000}")
    private long dingtalkTimeout;

    /**
     * 发送钉钉通知
     */
    public CompletableFuture<DeliveryResult> sendDingTalk(Notification notification, DeliveryRecord deliveryRecord) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                log.info("Sending DingTalk notification to: {}, type: {}",
                        notification.getRecipientAddress(), notification.getType());

                // 根据通知类型和收件人类型选择发送方式
                DingTalkMessageType messageType = determineMessageType(notification);

                DingTalkResponse response;
                switch (messageType) {
                    case ROBOT_TEXT:
                        response = sendRobotTextMessage(notification);
                        break;
                    case ROBOT_MARKDOWN:
                        response = sendRobotMarkdownMessage(notification);
                        break;
                    case WORK_NOTICE:
                        response = sendWorkNoticeMessage(notification);
                        break;
                    case APP_MESSAGE:
                        response = sendAppMessage(notification);
                        break;
                    default:
                        throw new IllegalArgumentException("Unsupported DingTalk message type: " + messageType);
                }

                // 处理响应
                return processDingTalkResponse(response, notification, deliveryRecord, messageType);

            } catch (Exception e) {
                log.error("Failed to send DingTalk notification to: {}", notification.getRecipientAddress(), e);
                return DeliveryResult.failure("DINGTALK_SEND_ERROR",
                        "钉钉通知发送失败: " + e.getMessage());
            }
        }).orTimeout(dingtalkTimeout, TimeUnit.MILLISECONDS);
    }

    /**
     * 确定消息类型
     */
    private DingTalkMessageType determineMessageType(Notification notification) {
        // 根据收件人地址判断
        String recipientAddress = notification.getRecipientAddress();

        if (recipientAddress.startsWith("robot:")) {
            // 机器人消息
            if (notification.getContent().contains("**") || notification.getContent().contains("#")) {
                return DingTalkMessageType.ROBOT_MARKDOWN;
            } else {
                return DingTalkMessageType.ROBOT_TEXT;
            }
        } else if (recipientAddress.startsWith("work:")) {
            // 工作通知
            return DingTalkMessageType.WORK_NOTICE;
        } else if (recipientAddress.startsWith("app:")) {
            // 应用消息
            return DingTalkMessageType.APP_MESSAGE;
        } else {
            // 默认使用机器人文本消息
            return DingTalkMessageType.ROBOT_TEXT;
        }
    }

    /**
     * 发送机器人文本消息
     */
    private DingTalkResponse sendRobotTextMessage(Notification notification) {
        try {
            String webhookUrl = buildRobotWebhookUrl();
            
            Map<String, Object> message = new HashMap<>();
            message.put("msgtype", "text");
            
            Map<String, String> textContent = new HashMap<>();
            textContent.put("content", buildTextContent(notification));
            message.put("text", textContent);

            // 添加@用户信息
            if (notification.getMetadata() != null && notification.getMetadata().containsKey("atUsers")) {
                List<String> atUsers = (List<String>) notification.getMetadata().get("atUsers");
                Map<String, Object> at = new HashMap<>();
                at.put("atMobiles", atUsers);
                at.put("isAtAll", false);
                message.put("at", at);
            }

            return sendDingTalkRequest(webhookUrl, message);

        } catch (Exception e) {
            log.error("Failed to send DingTalk robot text message", e);
            return createErrorResponse("ROBOT_TEXT_ERROR", e.getMessage());
        }
    }

    /**
     * 发送机器人Markdown消息
     */
    private DingTalkResponse sendRobotMarkdownMessage(Notification notification) {
        try {
            String webhookUrl = buildRobotWebhookUrl();
            
            Map<String, Object> message = new HashMap<>();
            message.put("msgtype", "markdown");
            
            Map<String, String> markdownContent = new HashMap<>();
            markdownContent.put("title", notification.getTitle());
            markdownContent.put("text", buildMarkdownContent(notification));
            message.put("markdown", markdownContent);

            return sendDingTalkRequest(webhookUrl, message);

        } catch (Exception e) {
            log.error("Failed to send DingTalk robot markdown message", e);
            return createErrorResponse("ROBOT_MARKDOWN_ERROR", e.getMessage());
        }
    }

    /**
     * 发送工作通知消息
     */
    private DingTalkResponse sendWorkNoticeMessage(Notification notification) {
        try {
            // 获取访问令牌
            String accessToken = getAccessToken();
            
            String url = "https://oapi.dingtalk.com/topapi/message/corpconversation/asyncsend_v2?access_token=" + accessToken;
            
            Map<String, Object> message = new HashMap<>();
            
            // 接收者信息
            String recipientAddress = notification.getRecipientAddress();
            if (recipientAddress.startsWith("work:")) {
                recipientAddress = recipientAddress.substring(5);
            }
            
            if (recipientAddress.contains("@")) {
                message.put("userid_list", recipientAddress);
            } else {
                message.put("dept_id_list", recipientAddress);
            }
            
            message.put("agent_id", getAgentId());
            message.put("msg", buildWorkNoticeContent(notification));
            
            Map<String, Object> request = new HashMap<>();
            request.put("parameters", message);

            ResponseEntity<String> response = restTemplate.postForEntity(url, request, String.class);
            return parseDingTalkResponse(response.getBody());

        } catch (Exception e) {
            log.error("Failed to send DingTalk work notice message", e);
            return createErrorResponse("WORK_NOTICE_ERROR", e.getMessage());
        }
    }

    /**
     * 发送应用消息
     */
    private DingTalkResponse sendAppMessage(Notification notification) {
        try {
            // 获取访问令牌
            String accessToken = getAccessToken();
            
            String url = "https://oapi.dingtalk.com/topapi/message/corpconversation/asyncsend_v2?access_token=" + accessToken;
            
            Map<String, Object> message = new HashMap<>();
            
            // 接收者信息
            String recipientAddress = notification.getRecipientAddress();
            if (recipientAddress.startsWith("app:")) {
                recipientAddress = recipientAddress.substring(4);
            }
            
            message.put("userid_list", recipientAddress);
            message.put("agent_id", getAgentId());
            message.put("msg", buildAppMessageContent(notification));
            
            Map<String, Object> request = new HashMap<>();
            request.put("parameters", message);

            ResponseEntity<String> response = restTemplate.postForEntity(url, request, String.class);
            return parseDingTalkResponse(response.getBody());

        } catch (Exception e) {
            log.error("Failed to send DingTalk app message", e);
            return createErrorResponse("APP_MESSAGE_ERROR", e.getMessage());
        }
    }

    /**
     * 构建机器人Webhook URL
     */
    private String buildRobotWebhookUrl() {
        String webhookUrl = robotWebhook;
        
        if (robotSecret != null && !robotSecret.isEmpty()) {
            // 添加签名
            long timestamp = System.currentTimeMillis();
            String sign = generateSign(timestamp, robotSecret);
            webhookUrl += "&timestamp=" + timestamp + "&sign=" + sign;
        }
        
        return webhookUrl;
    }

    /**
     * 生成签名
     */
    private String generateSign(long timestamp, String secret) {
        try {
            String stringToSign = timestamp + "\n" + secret;
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] signData = mac.doFinal(stringToSign.getBytes(StandardCharsets.UTF_8));
            String sign = java.util.Base64.getEncoder().encodeToString(signData);
            return java.net.URLEncoder.encode(sign, StandardCharsets.UTF_8.name());
        } catch (Exception e) {
            log.error("Failed to generate DingTalk sign", e);
            throw new RuntimeException("签名生成失败", e);
        }
    }

    /**
     * 构建文本内容
     */
    private String buildTextContent(Notification notification) {
        StringBuilder content = new StringBuilder();
        content.append("【").append(notification.getTitle()).append("】\n\n");
        content.append(notification.getContent());
        
        // 添加时间戳
        content.append("\n\n时间: ").append(LocalDateTime.now());
        
        return content.toString();
    }

    /**
     * 构建Markdown内容
     */
    private String buildMarkdownContent(Notification notification) {
        StringBuilder content = new StringBuilder();
        content.append("## ").append(notification.getTitle()).append("\n\n");
        content.append(notification.getContent()).append("\n\n");
        
        if (notification.getMetadata() != null) {
            content.append("### 详细信息\n\n");
            notification.getMetadata().forEach((key, value) -> 
                content.append("- **").append(key).append("**: ").append(value).append("\n"));
        }
        
        content.append("\n---\n");
        content.append("*时间: ").append(LocalDateTime.now()).append("*");
        
        return content.toString();
    }

    /**
     * 构建工作通知内容
     */
    private Map<String, Object> buildWorkNoticeContent(Notification notification) {
        Map<String, Object> msgContent = new HashMap<>();
        msgContent.put("msgtype", "text");
        
        Map<String, String> text = new HashMap<>();
        text.put("content", buildTextContent(notification));
        msgContent.put("text", text);
        
        return msgContent;
    }

    /**
     * 构建应用消息内容
     */
    private Map<String, Object> buildAppMessageContent(Notification notification) {
        Map<String, Object> msgContent = new HashMap<>();
        msgContent.put("msgtype", "markdown");
        
        Map<String, String> markdown = new HashMap<>();
        markdown.put("title", notification.getTitle());
        markdown.put("text", buildMarkdownContent(notification));
        msgContent.put("markdown", markdown);
        
        return msgContent;
    }

    /**
     * 获取访问令牌
     */
    private String getAccessToken() {
        try {
            String url = "https://oapi.dingtalk.com/gettoken?appkey=" + appKey + "&appsecret=" + appSecret;
            ResponseEntity<String> response = restTemplate.getForEntity(url, String.class);
            
            Map<String, Object> result = objectMapper.readValue(response.getBody(), Map.class);
            if ((Integer) result.get("errcode") == 0) {
                return (String) result.get("access_token");
            } else {
                throw new RuntimeException("获取访问令牌失败: " + result.get("errmsg"));
            }
        } catch (Exception e) {
            log.error("Failed to get DingTalk access token", e);
            throw new RuntimeException("获取访问令牌失败", e);
        }
    }

    /**
     * 获取应用ID
     */
    private Long getAgentId() {
        // TODO: 从配置获取或通过API查询
        return 123456789L;
    }

    /**
     * 发送钉钉请求
     */
    private DingTalkResponse sendDingTalkRequest(String url, Map<String, Object> message) {
        try {
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            
            HttpEntity<Map<String, Object>> request = new HttpEntity<>(message, headers);
            ResponseEntity<String> response = restTemplate.postForEntity(url, request, String.class);
            
            return parseDingTalkResponse(response.getBody());
        } catch (Exception e) {
            log.error("Failed to send DingTalk request", e);
            return createErrorResponse("REQUEST_ERROR", e.getMessage());
        }
    }

    /**
     * 解析钉钉响应
     */
    private DingTalkResponse parseDingTalkResponse(String responseBody) {
        try {
            Map<String, Object> response = objectMapper.readValue(responseBody, Map.class);
            
            DingTalkResponse dingTalkResponse = new DingTalkResponse();
            dingTalkResponse.setErrcode((Integer) response.get("errcode"));
            dingTalkResponse.setErrmsg((String) response.get("errmsg"));
            dingTalkResponse.setSuccess(dingTalkResponse.getErrcode() == 0);
            
            if (response.containsKey("task_id")) {
                dingTalkResponse.setTaskId((String) response.get("task_id"));
            }
            
            return dingTalkResponse;
        } catch (Exception e) {
            log.error("Failed to parse DingTalk response", e);
            return createErrorResponse("PARSE_ERROR", e.getMessage());
        }
    }

    /**
     * 创建错误响应
     */
    private DingTalkResponse createErrorResponse(String errorCode, String errorMessage) {
        DingTalkResponse response = new DingTalkResponse();
        response.setSuccess(false);
        response.setErrcode(-1);
        response.setErrmsg(errorCode + ": " + errorMessage);
        return response;
    }

    /**
     * 处理钉钉响应
     */
    private DeliveryResult processDingTalkResponse(DingTalkResponse response, 
                                                   Notification notification, 
                                                   DeliveryRecord deliveryRecord,
                                                   DingTalkMessageType messageType) {
        if (response.isSuccess()) {
            // 更新投递记录
            String messageId = response.getTaskId() != null ? 
                    response.getTaskId() : 
                    "DINGTALK_" + System.currentTimeMillis();
            
            deliveryRecord.markAsSuccess(messageId,
                    "钉钉通知发送成功，消息类型: " + messageType);

            // 记录发送统计
            Map<String, Object> metadata = new HashMap<>();
            metadata.put("messageType", messageType);
            metadata.put("errcode", response.getErrcode());
            metadata.put("taskId", response.getTaskId());

            return DeliveryResult.success(messageId,
                    "钉钉通知发送成功", metadata);
        } else {
            // 更新投递记录
            deliveryRecord.markAsFailed("DINGTALK_API_ERROR",
                    "钉钉通知发送失败: " + response.getErrmsg());

            return DeliveryResult.failure("DINGTALK_API_ERROR",
                    "钉钉通知发送失败: " + response.getErrmsg());
        }
    }

    /**
     * 钉钉消息类型枚举
     */
    public enum DingTalkMessageType {
        ROBOT_TEXT("机器人文本消息"),
        ROBOT_MARKDOWN("机器人Markdown消息"),
        WORK_NOTICE("工作通知"),
        APP_MESSAGE("应用消息");

        private final String description;

        DingTalkMessageType(String description) {
            this.description = description;
        }

        public String getDescription() {
            return description;
        }
    }

    /**
     * 钉钉响应
     */
    public static class DingTalkResponse {
        private boolean success;
        private Integer errcode;
        private String errmsg;
        private String taskId;

        // Getters and Setters
        public boolean isSuccess() { return success; }
        public void setSuccess(boolean success) { this.success = success; }

        public Integer getErrcode() { return errcode; }
        public void setErrcode(Integer errcode) { this.errcode = errcode; }

        public String getErrmsg() { return errmsg; }
        public void setErrmsg(String errmsg) { this.errmsg = errmsg; }

        public String getTaskId() { return taskId; }
        public void setTaskId(String taskId) { this.taskId = taskId; }
    }

    /**
     * 投递结果
     */
    public static class DeliveryResult {
        private final boolean success;
        private final String messageId;
        private final String message;
        private final Map<String, Object> metadata;

        private DeliveryResult(boolean success, String messageId, String message, Map<String, Object> metadata) {
            this.success = success;
            this.messageId = messageId;
            this.message = message;
            this.metadata = metadata;
        }

        public static DeliveryResult success(String messageId, String message, Map<String, Object> metadata) {
            return new DeliveryResult(true, messageId, message, metadata);
        }

        public static DeliveryResult failure(String errorCode, String errorMessage) {
            Map<String, Object> metadata = new HashMap<>();
            metadata.put("errorCode", errorCode);
            metadata.put("errorTime", LocalDateTime.now());
            return new DeliveryResult(false, null, errorMessage, metadata);
        }

        public boolean isSuccess() { return success; }
        public String getMessageId() { return messageId; }
        public String getMessage() { return message; }
        public Map<String, Object> getMetadata() { return metadata; }
    }
}