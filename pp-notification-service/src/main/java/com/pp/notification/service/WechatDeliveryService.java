/**
 * 微信投递服务
 *
 * 负责通过微信渠道发送通知，支持公众号模板消息、企业微信消息、小程序消息等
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

import java.time.LocalDateTime;
import java.util.*;

/**
 * 微信投递服务
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class WechatDeliveryService {

    private final ObjectMapper objectMapper;
    private final RestTemplate restTemplate;

    @Value("${notification.wechat.appid:}")
    private String appid;

    @Value("${notification.wechat.secret:}")
    private String secret;

    @Value("${notification.wechat.corp-id:}")
    private String corpId;

    @Value("${notification.wechat.corp-secret:}")
    private String corpSecret;

    @Value("${notification.wechat.agent-id:}")
    private String agentId;

    @Value("${notification.wechat.mini-program-appid:}")
    private String miniProgramAppid;

    @Value("${notification.wechat.timeout:30000}")
    private long wechatTimeout;

    private String accessToken;
    private long tokenExpireTime;

    /**
     * 发送微信通知
     */
    public CompletableFuture<DeliveryResult> sendWechat(Notification notification, DeliveryRecord deliveryRecord) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                log.info("Sending WeChat notification to: {}, type: {}",
                        notification.getRecipientAddress(), notification.getType());

                // 根据通知类型和收件人地址确定发送方式
                WechatMessageType messageType = determineWechatMessageType(notification);

                WechatResponse response;
                switch (messageType) {
                    case TEMPLATE_MESSAGE:
                        response = sendTemplateMessage(notification);
                        break;
                    case WORK_MESSAGE:
                        response = sendWorkMessage(notification);
                        break;
                    case MINI_PROGRAM_MESSAGE:
                        response = sendMiniProgramMessage(notification);
                        break;
                    case SUBSCRIPTION_MESSAGE:
                        response = sendSubscriptionMessage(notification);
                        break;
                    default:
                        throw new IllegalArgumentException("Unsupported WeChat message type: " + messageType);
                }

                // 处理响应
                return processWechatResponse(response, notification, deliveryRecord, messageType);

            } catch (Exception e) {
                log.error("Failed to send WeChat notification to: {}", notification.getRecipientAddress(), e);
                return DeliveryResult.failure("WECHAT_SEND_ERROR",
                        "微信通知发送失败: " + e.getMessage());
            }
        }).orTimeout(wechatTimeout, TimeUnit.MILLISECONDS);
    }

    /**
     * 确定微信消息类型
     */
    private WechatMessageType determineWechatMessageType(Notification notification) {
        String recipientAddress = notification.getRecipientAddress();

        if (recipientAddress.startsWith("template:")) {
            // 公众号模板消息
            return WechatMessageType.TEMPLATE_MESSAGE;
        } else if (recipientAddress.startsWith("work:")) {
            // 企业微信消息
            return WechatMessageType.WORK_MESSAGE;
        } else if (recipientAddress.startsWith("mini:")) {
            // 小程序订阅消息
            return WechatMessageType.MINI_PROGRAM_MESSAGE;
        } else if (recipientAddress.startsWith("subscribe:")) {
            // 小程序订阅消息
            return WechatMessageType.SUBSCRIPTION_MESSAGE;
        } else {
            // 默认使用公众号模板消息
            return WechatMessageType.TEMPLATE_MESSAGE;
        }
    }

    /**
     * 发送公众号模板消息
     */
    private WechatResponse sendTemplateMessage(Notification notification) {
        try {
            String token = getAccessToken();
            String url = "https://api.weixin.qq.com/cgi-bin/message/template/send?access_token=" + token;

            Map<String, Object> message = new HashMap<>();
            
            // 接收者OpenID
            String recipientAddress = notification.getRecipientAddress();
            if (recipientAddress.startsWith("template:")) {
                recipientAddress = recipientAddress.substring(9);
            }
            message.put("touser", recipientAddress);

            // 模板ID
            String templateId = (String) notification.getMetadata().getOrDefault("template_id", "default_template");
            message.put("template_id", templateId);

            // 跳转链接
            if (notification.getMetadata() != null && notification.getMetadata().containsKey("url")) {
                message.put("url", notification.getMetadata().get("url"));
            }

            // 模板数据
            message.put("data", buildTemplateData(notification));

            // 发送请求
            ResponseEntity<String> response = restTemplate.postForEntity(url, message, String.class);
            return parseWechatResponse(response.getBody());

        } catch (Exception e) {
            log.error("Failed to send WeChat template message", e);
            return createErrorResponse("TEMPLATE_MESSAGE_ERROR", e.getMessage());
        }
    }

    /**
     * 发送企业微信消息
     */
    private WechatResponse sendWorkMessage(Notification notification) {
        try {
            String token = getCorpAccessToken();
            String url = "https://qyapi.weixin.qq.com/cgi-bin/message/send?access_token=" + token;

            Map<String, Object> message = new HashMap<>();
            message.put("agentid", agentId);

            // 接收者信息
            String recipientAddress = notification.getRecipientAddress();
            if (recipientAddress.startsWith("work:")) {
                recipientAddress = recipientAddress.substring(5);
            }

            if (recipientAddress.contains("@")) {
                message.put("touser", recipientAddress);
            } else if (recipientAddress.startsWith("dept:")) {
                message.put("toparty", recipientAddress.substring(5));
            } else {
                message.put("touser", recipientAddress);
            }

            // 消息类型
            message.put("msgtype", "text");
            Map<String, String> textContent = new HashMap<>();
            textContent.put("content", buildTextContent(notification));
            message.put("text", textContent);

            // 发送请求
            ResponseEntity<String> response = restTemplate.postForEntity(url, message, String.class);
            return parseWechatResponse(response.getBody());

        } catch (Exception e) {
            log.error("Failed to send WeChat work message", e);
            return createErrorResponse("WORK_MESSAGE_ERROR", e.getMessage());
        }
    }

    /**
     * 发送小程序消息
     */
    private WechatResponse sendMiniProgramMessage(Notification notification) {
        try {
            String token = getMiniProgramAccessToken();
            String url = "https://api.weixin.qq.com/cgi-bin/message/subscribe/send?access_token=" + token;

            Map<String, Object> message = new HashMap<>();

            // 接收者OpenID
            String recipientAddress = notification.getRecipientAddress();
            if (recipientAddress.startsWith("mini:")) {
                recipientAddress = recipientAddress.substring(5);
            }
            message.put("touser", recipientAddress);

            // 模板ID
            String templateId = (String) notification.getMetadata().getOrDefault("template_id", "default_mini_template");
            message.put("template_id", templateId);

            // 跳转页面
            if (notification.getMetadata() != null && notification.getMetadata().containsKey("page")) {
                message.put("page", notification.getMetadata().get("page"));
            }

            // 模板数据
            message.put("data", buildMiniProgramTemplateData(notification));

            // 发送请求
            ResponseEntity<String> response = restTemplate.postForEntity(url, message, String.class);
            return parseWechatResponse(response.getBody());

        } catch (Exception e) {
            log.error("Failed to send WeChat mini program message", e);
            return createErrorResponse("MINI_PROGRAM_MESSAGE_ERROR", e.getMessage());
        }
    }

    /**
     * 发送订阅消息
     */
    private WechatResponse sendSubscriptionMessage(Notification notification) {
        try {
            String token = getMiniProgramAccessToken();
            String url = "https://api.weixin.qq.com/cgi-bin/message/subscribe/send?access_token=" + token;

            Map<String, Object> message = new HashMap<>();

            // 接收者OpenID
            String recipientAddress = notification.getRecipientAddress();
            if (recipientAddress.startsWith("subscribe:")) {
                recipientAddress = recipientAddress.substring(10);
            }
            message.put("touser", recipientAddress);

            // 模板ID
            String templateId = (String) notification.getMetadata().getOrDefault("template_id", "default_subscribe_template");
            message.put("template_id", templateId);

            // 跳转页面
            if (notification.getMetadata() != null && notification.getMetadata().containsKey("page")) {
                message.put("page", notification.getMetadata().get("page"));
            }

            // 模板数据
            message.put("data", buildSubscriptionTemplateData(notification));

            // 发送请求
            ResponseEntity<String> response = restTemplate.postForEntity(url, message, String.class);
            return parseWechatResponse(response.getBody());

        } catch (Exception e) {
            log.error("Failed to send WeChat subscription message", e);
            return createErrorResponse("SUBSCRIPTION_MESSAGE_ERROR", e.getMessage());
        }
    }

    /**
     * 构建模板数据
     */
    private Map<String, Object> buildTemplateData(Notification notification) {
        Map<String, Object> data = new HashMap<>();

        // 标题
        Map<String, String> title = new HashMap<>();
        title.put("value", notification.getTitle());
        title.put("color", "#173177");
        data.put("title", title);

        // 内容
        Map<String, String> content = new HashMap<>();
        content.put("value", notification.getContent());
        content.put("color", "#333333");
        data.put("content", content);

        // 时间
        Map<String, String> time = new HashMap<>();
        time.put("value", LocalDateTime.now().toString());
        time.put("color", "#888888");
        data.put("time", time);

        // 扩展数据
        if (notification.getMetadata() != null) {
            notification.getMetadata().forEach((key, value) -> {
                if (value instanceof String) {
                    Map<String, String> item = new HashMap<>();
                    item.put("value", (String) value);
                    item.put("color", "#666666");
                    data.put(key, item);
                }
            });
        }

        return data;
    }

    /**
     * 构建小程序模板数据
     */
    private Map<String, String> buildMiniProgramTemplateData(Notification notification) {
        Map<String, String> data = new HashMap<>();
        data.put("thing1", notification.getTitle());
        data.put("thing2", notification.getContent());
        data.put("time3", LocalDateTime.now().toString());
        return data;
    }

    /**
     * 构建订阅消息模板数据
     */
    private Map<String, Map<String, String>> buildSubscriptionTemplateData(Notification notification) {
        Map<String, Map<String, String>> data = new HashMap<>();

        Map<String, String> title = new HashMap<>();
        title.put("value", notification.getTitle());
        data.put("thing1", title);

        Map<String, String> content = new HashMap<>();
        content.put("value", notification.getContent());
        data.put("thing2", content);

        Map<String, String> time = new HashMap<>();
        time.put("value", LocalDateTime.now().toString());
        data.put("time3", time);

        return data;
    }

    /**
     * 构建文本内容
     */
    private String buildTextContent(Notification notification) {
        StringBuilder content = new StringBuilder();
        content.append("【").append(notification.getTitle()).append("】\n\n");
        content.append(notification.getContent());
        
        if (notification.getMetadata() != null) {
            content.append("\n\n详细链接: ").append(notification.getMetadata().get("url"));
        }
        
        content.append("\n\n时间: ").append(LocalDateTime.now());
        
        return content.toString();
    }

    /**
     * 获取公众号访问令牌
     */
    private String getAccessToken() {
        try {
            if (accessToken != null && System.currentTimeMillis() < tokenExpireTime) {
                return accessToken;
            }

            String url = "https://api.weixin.qq.com/cgi-bin/token?grant_type=client_credential&appid=" + appid + "&secret=" + secret;
            ResponseEntity<String> response = restTemplate.getForEntity(url, String.class);

            Map<String, Object> result = objectMapper.readValue(response.getBody(), Map.class);
            if (result.containsKey("access_token")) {
                accessToken = (String) result.get("access_token");
                tokenExpireTime = System.currentTimeMillis() + ((Integer) result.get("expires_in") - 60) * 1000;
                return accessToken;
            } else {
                throw new RuntimeException("获取访问令牌失败: " + result.get("errmsg"));
            }
        } catch (Exception e) {
            log.error("Failed to get WeChat access token", e);
            throw new RuntimeException("获取访问令牌失败", e);
        }
    }

    /**
     * 获取企业微信访问令牌
     */
    private String getCorpAccessToken() {
        try {
            String url = "https://qyapi.weixin.qq.com/cgi-bin/gettoken?corpid=" + corpId + "&corpsecret=" + corpSecret;
            ResponseEntity<String> response = restTemplate.getForEntity(url, String.class);

            Map<String, Object> result = objectMapper.readValue(response.getBody(), Map.class);
            if ((Integer) result.get("errcode") == 0) {
                return (String) result.get("access_token");
            } else {
                throw new RuntimeException("获取企业微信访问令牌失败: " + result.get("errmsg"));
            }
        } catch (Exception e) {
            log.error("Failed to get WeChat corp access token", e);
            throw new RuntimeException("获取企业微信访问令牌失败", e);
        }
    }

    /**
     * 获取小程序访问令牌
     */
    private String getMiniProgramAccessToken() {
        // TODO: 实现小程序访问令牌获取
        return getAccessToken(); // 暂时使用公众号令牌
    }

    /**
     * 解析微信响应
     */
    private WechatResponse parseWechatResponse(String responseBody) {
        try {
            Map<String, Object> response = objectMapper.readValue(responseBody, Map.class);

            WechatResponse wechatResponse = new WechatResponse();
            wechatResponse.setErrcode((Integer) response.get("errcode"));
            wechatResponse.setErrmsg((String) response.get("errmsg"));
            wechatResponse.setSuccess(wechatResponse.getErrcode() == 0);

            if (response.containsKey("msgid")) {
                wechatResponse.setMsgid(response.get("msgid").toString());
            }

            return wechatResponse;
        } catch (Exception e) {
            log.error("Failed to parse WeChat response", e);
            return createErrorResponse("PARSE_ERROR", e.getMessage());
        }
    }

    /**
     * 创建错误响应
     */
    private WechatResponse createErrorResponse(String errorCode, String errorMessage) {
        WechatResponse response = new WechatResponse();
        response.setSuccess(false);
        response.setErrcode(-1);
        response.setErrmsg(errorCode + ": " + errorMessage);
        return response;
    }

    /**
     * 处理微信响应
     */
    private DeliveryResult processWechatResponse(WechatResponse response, 
                                                 Notification notification, 
                                                 DeliveryRecord deliveryRecord,
                                                 WechatMessageType messageType) {
        if (response.isSuccess()) {
            // 更新投递记录
            String messageId = response.getMsgid() != null ? 
                    response.getMsgid() : 
                    "WECHAT_" + System.currentTimeMillis();
            
            deliveryRecord.markAsSuccess(messageId,
                    "微信通知发送成功，消息类型: " + messageType);

            // 记录发送统计
            Map<String, Object> metadata = new HashMap<>();
            metadata.put("messageType", messageType);
            metadata.put("errcode", response.getErrcode());
            metadata.put("msgid", response.getMsgid());

            return DeliveryResult.success(messageId,
                    "微信通知发送成功", metadata);
        } else {
            // 更新投递记录
            deliveryRecord.markAsFailed("WECHAT_API_ERROR",
                    "微信通知发送失败: " + response.getErrmsg());

            return DeliveryResult.failure("WECHAT_API_ERROR",
                    "微信通知发送失败: " + response.getErrmsg());
        }
    }

    /**
     * 微信消息类型枚举
     */
    public enum WechatMessageType {
        TEMPLATE_MESSAGE("公众号模板消息"),
        WORK_MESSAGE("企业微信消息"),
        MINI_PROGRAM_MESSAGE("小程序消息"),
        SUBSCRIPTION_MESSAGE("订阅消息");

        private final String description;

        WechatMessageType(String description) {
            this.description = description;
        }

        public String getDescription() {
            return description;
        }
    }

    /**
     * 微信响应
     */
    public static class WechatResponse {
        private boolean success;
        private Integer errcode;
        private String errmsg;
        private String msgid;

        // Getters and Setters
        public boolean isSuccess() { return success; }
        public void setSuccess(boolean success) { this.success = success; }

        public Integer getErrcode() { return errcode; }
        public void setErrcode(Integer errcode) { this.errcode = errcode; }

        public String getErrmsg() { return errmsg; }
        public void setErrmsg(String errmsg) { this.errmsg = errmsg; }

        public String getMsgid() { return msgid; }
        public void setMsgid(String msgid) { this.msgid = msgid; }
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