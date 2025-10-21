/**
 * 短信投递服务
 *
 * 负责通过短信渠道发送通知，支持阿里云短信、腾讯云短信等主流短信服务
 */

package com.pp.notification.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.pp.notification.domain.DeliveryRecord;
import com.pp.notification.domain.Notification;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

/**
 * 短信投递服务
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SmsDeliveryService {

    private final ObjectMapper objectMapper;

    @Value("${notification.sms.aliyun.access-key:}")
    private String aliyunAccessKey;

    @Value("${notification.sms.aliyun.secret-key:}")
    private String aliyunSecretKey;

    @Value("${notification.sms.aliyun.sign-name:PP支付平台}")
    private String aliyunSignName;

    @Value("${notification.sms.tencent.secret-id:}")
    private String tencentSecretId;

    @Value("${notification.sms.tencent.secret-key:}")
    private String tencentSecretKey;

    @Value("${notification.sms.tencent.sign-name:PP支付平台}")
    private String tencentSignName;

    @Value("${notification.sms.timeout:30000}")
    private long smsTimeout;

    /**
     * 发送短信
     */
    public CompletableFuture<DeliveryResult> sendSms(Notification notification, DeliveryRecord deliveryRecord) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                log.info("Sending SMS to phone: {}, type: {}",
                        notification.getRecipientAddress(), notification.getType());

                // 根据运营商选择短信服务商
                String carrier = detectCarrier(notification.getRecipientAddress());
                SmsProvider provider = selectSmsProvider(carrier, notification.getPriority());

                // 构建短信内容
                String smsContent = buildSmsContent(notification);

                // 发送短信
                SmsResponse response = sendSmsWithProvider(provider, notification.getRecipientAddress(), smsContent);

                // 处理响应
                return processSmsResponse(response, notification, deliveryRecord);

            } catch (Exception e) {
                log.error("Failed to send SMS to: {}", notification.getRecipientAddress(), e);
                return DeliveryResult.failure("SMS_SEND_ERROR",
                        "短信发送失败: " + e.getMessage());
            }
        }).orTimeout(smsTimeout, TimeUnit.MILLISECONDS);
    }

    /**
     * 检测运营商
     */
    private String detectCarrier(String phoneNumber) {
        // 简单的运营商检测逻辑
        if (phoneNumber.startsWith("133") || phoneNumber.startsWith("149") ||
            phoneNumber.startsWith("153") || phoneNumber.startsWith("173") ||
            phoneNumber.startsWith("177") || phoneNumber.startsWith("180") ||
            phoneNumber.startsWith("181") || phoneNumber.startsWith("189") ||
            phoneNumber.startsWith("191") || phoneNumber.startsWith("199")) {
            return "TELECOM"; // 中国电信
        } else if (phoneNumber.startsWith("134") || phoneNumber.startsWith("135") ||
                   phoneNumber.startsWith("136") || phoneNumber.startsWith("137") ||
                   phoneNumber.startsWith("138") || phoneNumber.startsWith("139") ||
                   phoneNumber.startsWith("147") || phoneNumber.startsWith("150") ||
                   phoneNumber.startsWith("151") || phoneNumber.startsWith("152") ||
                   phoneNumber.startsWith("157") || phoneNumber.startsWith("158") ||
                   phoneNumber.startsWith("159") || phoneNumber.startsWith("172") ||
                   phoneNumber.startsWith("178") || phoneNumber.startsWith("182") ||
                   phoneNumber.startsWith("183") || phoneNumber.startsWith("184") ||
                   phoneNumber.startsWith("187") || phoneNumber.startsWith("188") ||
                   phoneNumber.startsWith("198")) {
            return "MOBILE"; // 中国移动
        } else {
            return "UNICOM"; // 中国联通
        }
    }

    /**
     * 选择短信服务商
     */
    private SmsProvider selectSmsProvider(String carrier, String priority) {
        // 根据运营商和优先级选择服务商
        switch (priority.toUpperCase()) {
            case "HIGH":
                return SmsProvider.ALIYUN; // 高优先级使用阿里云
            case "URGENT":
                return SmsProvider.TENCENT; // 紧急使用腾讯云
            default:
                return SmsProvider.ALIYUN; // 默认阿里云
        }
    }

    /**
     * 构建短信内容
     */
    private String buildSmsContent(Notification notification) {
        String content = notification.getContent();

        // 短信内容长度限制
        if (content.length() > 500) {
            content = content.substring(0, 497) + "...";
        }

        // 添加签名前缀
        return String.format("[%s] %s", aliyunSignName, content);
    }

    /**
     * 使用指定服务商发送短信
     */
    private SmsResponse sendSmsWithProvider(SmsProvider provider, String phoneNumber, String content) {
        switch (provider) {
            case ALIYUN:
                return sendAliyunSms(phoneNumber, content);
            case TENCENT:
                return sendTencentSms(phoneNumber, content);
            default:
                throw new IllegalArgumentException("Unsupported SMS provider: " + provider);
        }
    }

    /**
     * 阿里云短信发送
     */
    private SmsResponse sendAliyunSms(String phoneNumber, String content) {
        try {
            log.info("Sending SMS via Aliyun to: {}", phoneNumber);

            // TODO: 集成阿里云短信SDK
            // DefaultProfile profile = DefaultProfile.getProfile(
            //     "cn-hangzhou", aliyunAccessKey, aliyunSecretKey);
            // IAcsClient client = new DefaultAcsClient(profile);

            // CommonRequest request = new CommonRequest();
            // request.setSysAction("SendSms");
            // request.setSysVersion("2017-05-25");
            // request.setSysProduct("Dysmsapi");
            // request.putQueryParameter("PhoneNumbers", phoneNumber);
            // request.putQueryParameter("SignName", aliyunSignName);
            // request.putQueryParameter("TemplateCode", "SMS_123456789");
            // request.putQueryParameter("TemplateParam", "{\"content\":\"" + content + "\"}");

            // CommonResponse response = client.getCommonResponse(request);

            // 模拟响应
            SmsResponse smsResponse = new SmsResponse();
            smsResponse.setSuccess(true);
            smsResponse.setMessageId("ALIYUN_" + System.currentTimeMillis());
            smsResponse.setBizId("BIZ_" + System.currentTimeMillis());
            smsResponse.setCode("OK");
            smsResponse.setMessage("发送成功");

            log.info("Aliyun SMS sent successfully, messageId: {}", smsResponse.getMessageId());
            return smsResponse;

        } catch (Exception e) {
            log.error("Failed to send Aliyun SMS", e);
            SmsResponse response = new SmsResponse();
            response.setSuccess(false);
            response.setCode("SEND_FAILED");
            response.setMessage("阿里云短信发送失败: " + e.getMessage());
            return response;
        }
    }

    /**
     * 腾讯云短信发送
     */
    private SmsResponse sendTencentSms(String phoneNumber, String content) {
        try {
            log.info("Sending SMS via Tencent to: {}", phoneNumber);

            // TODO: 集成腾讯云短信SDK
            // Credential cred = new Credential(tencentSecretId, tencentSecretKey);
            // HttpProfile httpProfile = new HttpProfile();
            // httpProfile.setEndpoint("sms.tencentcloudapi.com");
            // ClientProfile clientProfile = new ClientProfile();
            // clientProfile.setHttpProfile(httpProfile);
            // SmsClient client = new SmsClient(cred, "ap-beijing", clientProfile);

            // SendSmsRequest req = new SendSmsRequest();
            // req.setPhoneNumberSet(new String[]{"+86" + phoneNumber});
            // req.setSignName(tencentSignName);
            // req.setTemplateId("123456");
            // req.setTemplateParamSet(new String[]{content});

            // SendSmsResponse resp = client.SendSms(req);

            // 模拟响应
            SmsResponse smsResponse = new SmsResponse();
            smsResponse.setSuccess(true);
            smsResponse.setMessageId("TENCENT_" + System.currentTimeMillis());
            smsResponse.setBizId("BIZ_" + System.currentTimeMillis());
            smsResponse.setCode("OK");
            smsResponse.setMessage("发送成功");

            log.info("Tencent SMS sent successfully, messageId: {}", smsResponse.getMessageId());
            return smsResponse;

        } catch (Exception e) {
            log.error("Failed to send Tencent SMS", e);
            SmsResponse response = new SmsResponse();
            response.setSuccess(false);
            response.setCode("SEND_FAILED");
            response.setMessage("腾讯云短信发送失败: " + e.getMessage());
            return response;
        }
    }

    /**
     * 处理短信响应
     */
    private DeliveryResult processSmsResponse(SmsResponse response, Notification notification, DeliveryRecord deliveryRecord) {
        if (response.isSuccess()) {
            // 更新投递记录
            deliveryRecord.markAsSuccess(response.getMessageId(),
                    "短信发送成功，渠道消息ID: " + response.getMessageId());

            // 记录发送统计
            Map<String, Object> metadata = new HashMap<>();
            metadata.put("provider", response.getProvider());
            metadata.put("bizId", response.getBizId());
            metadata.put("code", response.getCode());

            return DeliveryResult.success(response.getMessageId(),
                    "短信发送成功", metadata);
        } else {
            // 更新投递记录
            deliveryRecord.markAsFailed("SMS_PROVIDER_ERROR",
                    "短信发送失败: " + response.getMessage());

            return DeliveryResult.failure("SMS_PROVIDER_ERROR",
                    "短信发送失败: " + response.getMessage());
        }
    }

    /**
     * 短信服务商枚举
     */
    public enum SmsProvider {
        ALIYUN("阿里云"),
        TENCENT("腾讯云");

        private final String description;

        SmsProvider(String description) {
            this.description = description;
        }

        public String getDescription() {
            return description;
        }
    }

    /**
     * 短信发送响应
     */
    public static class SmsResponse {
        private boolean success;
        private String messageId;
        private String bizId;
        private String code;
        private String message;
        private String provider;

        // Getters and Setters
        public boolean isSuccess() { return success; }
        public void setSuccess(boolean success) { this.success = success; }

        public String getMessageId() { return messageId; }
        public void setMessageId(String messageId) { this.messageId = messageId; }

        public String getBizId() { return bizId; }
        public void setBizId(String bizId) { this.bizId = bizId; }

        public String getCode() { return code; }
        public void setCode(String code) { this.code = code; }

        public String getMessage() { return message; }
        public void setMessage(String message) { this.message = message; }

        public String getProvider() { return provider; }
        public void setProvider(String provider) { this.provider = provider; }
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