/**
 * 风险监控服务
 *
 * 负责风险监控任务的执行、告警触发和监控结果管理
 */

package com.pp.risk.service;

import com.pp.risk.domain.RiskMonitoring;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.stream.Collectors;

/**
 * 风险监控服务
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RiskMonitoringService {

    private final ExecutorService executorService = Executors.newFixedThreadPool(5);
    private final Map<String, RiskMonitoring> activeMonitorings = new ConcurrentHashMap<>();
    private final Map<String, LocalDateTime> lastExecutionTimes = new ConcurrentHashMap<>();

    /**
     * 创建风险监控
     */
    public RiskMonitoring createMonitoring(String monitoringName, String description,
                                         RiskMonitoring.MonitoringType monitoringType,
                                         RiskMonitoring.MonitoringConfig config,
                                         List<RiskMonitoring.MonitoringCondition> conditions,
                                         List<RiskMonitoring.AlertConfig> alertConfigs,
                                         RiskMonitoring.ExecutionSchedule schedule,
                                         String createdBy) {
        try {
            log.info("Creating risk monitoring: {}", monitoringName);

            RiskMonitoring monitoring = RiskMonitoring.create(
                    monitoringName, description, monitoringType, config, conditions,
                    alertConfigs, schedule, createdBy
            );

            // TODO: 保存到数据库
            // RiskMonitoring savedMonitoring = monitoringRepository.save(monitoring);

            log.info("Risk monitoring created successfully: {}", monitoring.getMonitoringId());
            return monitoring;

        } catch (Exception e) {
            log.error("Failed to create risk monitoring: {}", monitoringName, e);
            throw new RuntimeException("创建风险监控失败", e);
        }
    }

    /**
     * 启动监控
     */
    public void startMonitoring(String monitoringId) {
        try {
            log.info("Starting risk monitoring: {}", monitoringId);

            // TODO: 从数据库获取监控
            RiskMonitoring monitoring = getMonitoringById(monitoringId);
            if (monitoring == null) {
                throw new IllegalArgumentException("监控不存在: " + monitoringId);
            }

            monitoring.activate();
            activeMonitorings.put(monitoringId, monitoring);

            log.info("Risk monitoring started successfully: {}", monitoringId);

        } catch (Exception e) {
            log.error("Failed to start risk monitoring: {}", monitoringId, e);
            throw new RuntimeException("启动风险监控失败", e);
        }
    }

    /**
     * 停止监控
     */
    public void stopMonitoring(String monitoringId) {
        try {
            log.info("Stopping risk monitoring: {}", monitoringId);

            RiskMonitoring monitoring = activeMonitorings.get(monitoringId);
            if (monitoring != null) {
                monitoring.deactivate();
                activeMonitorings.remove(monitoringId);
            }

            log.info("Risk monitoring stopped successfully: {}", monitoringId);

        } catch (Exception e) {
            log.error("Failed to stop risk monitoring: {}", monitoringId, e);
            throw new RuntimeException("停止风险监控失败", e);
        }
    }

    /**
     * 执行监控
     */
    @Async
    public CompletableFuture<RiskMonitoringResult> executeMonitoring(String monitoringId) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                log.debug("Executing risk monitoring: {}", monitoringId);

                RiskMonitoring monitoring = getMonitoringById(monitoringId);
                if (monitoring == null) {
                    return RiskMonitoringResult.error(monitoringId, "监控不存在");
                }

                if (!monitoring.canExecute()) {
                    return RiskMonitoringResult.skipped(monitoringId, "监控条件不满足");
                }

                // 执行监控
                RiskMonitoring.MonitoringExecutionResult executionResult = monitoring.executeMonitoring();

                // 构建结果
                RiskMonitoringResult result = RiskMonitoringResult.builder()
                        .monitoringId(monitoringId)
                        .monitoringName(monitoring.getMonitoringName())
                        .success(executionResult.isSuccess())
                        .triggered(executionResult.isTriggered())
                        .executionTime(executionResult.getExecutedAt())
                        .metrics(executionResult.getMetrics())
                        .conditionResults(executionResult.getConditionResults())
                        .alertTriggered(hasActiveAlerts(monitoringId))
                        .activeAlerts(getActiveAlerts(monitoringId))
                        .errorMessage(executionResult.getErrorMessage())
                        .build();

                log.debug("Risk monitoring executed: {}, success: {}, triggered: {}",
                        monitoringId, result.isSuccess(), result.isTriggered());

                return result;

            } catch (Exception e) {
                log.error("Failed to execute risk monitoring: {}", monitoringId, e);
                return RiskMonitoringResult.error(monitoringId, "监控执行失败: " + e.getMessage());
            }
        }, executorService);
    }

    /**
     * 批量执行监控
     */
    @Async
    public CompletableFuture<List<RiskMonitoringResult>> batchExecuteMonitoring(List<String> monitoringIds) {
        return CompletableFuture.supplyAsync(() -> {
            log.info("Starting batch execution of {} monitorings", monitoringIds.size());

            List<CompletableFuture<RiskMonitoringResult>> results = monitoringIds.stream()
                    .map(this::executeMonitoring)
                    .collect(Collectors.toList());

            // 等待所有监控执行完成
            CompletableFuture.allOf(results.toArray(new CompletableFuture[0])).join();

            List<RiskMonitoringResult> monitoringResults = results.stream()
                    .map(CompletableFuture::join)
                    .collect(Collectors.toList());

            long successCount = monitoringResults.stream()
                    .mapToLong(result -> result.isSuccess() ? 1 : 0)
                    .sum();

            long triggeredCount = monitoringResults.stream()
                    .mapToLong(result -> result.isTriggered() ? 1 : 0)
                    .sum();

            log.info("Batch monitoring execution completed: {}/{} successful, {}/{} triggered",
                    successCount, monitoringIds.size(), triggeredCount, monitoringIds.size());

            return monitoringResults;
        }, executorService);
    }

    /**
     * 触发告警
     */
    public void triggerAlert(String monitoringId, String alertName, String alertLevel,
                           String message, Map<String, Object> alertData) {
        try {
            log.info("Triggering alert for monitoring: {}, alert: {}", monitoringId, alertName);

            RiskMonitoring monitoring = getMonitoringById(monitoringId);
            if (monitoring == null) {
                log.warn("Monitoring not found for alert: {}", monitoringId);
                return;
            }

            monitoring.triggerAlert(alertName, alertLevel, message, alertData);

            // 发送告警通知
            sendAlertNotification(monitoring, alertName, alertLevel, message, alertData);

            log.info("Alert triggered successfully for monitoring: {}", monitoringId);

        } catch (Exception e) {
            log.error("Failed to trigger alert for monitoring: {}", monitoringId, e);
        }
    }

    /**
     * 解决告警
     */
    public void resolveAlert(String monitoringId, String alertId, String resolution, String resolvedBy) {
        try {
            log.info("Resolving alert: {} for monitoring: {}", alertId, monitoringId);

            RiskMonitoring monitoring = getMonitoringById(monitoringId);
            if (monitoring != null) {
                monitoring.resolveAlert(alertId, resolution, resolvedBy);
            }

            log.info("Alert resolved successfully: {} for monitoring: {}", alertId, monitoringId);

        } catch (Exception e) {
            log.error("Failed to resolve alert: {} for monitoring: {}", alertId, monitoringId, e);
        }
    }

    /**
     * 获取监控状态
     */
    public MonitoringStatus getMonitoringStatus(String monitoringId) {
        try {
            RiskMonitoring monitoring = getMonitoringById(monitoringId);
            if (monitoring == null) {
                return MonitoringStatus.notFound(monitoringId);
            }

            return MonitoringStatus.builder()
                    .monitoringId(monitoringId)
                    .monitoringName(monitoring.getMonitoringName())
                    .status(monitoring.getStatus().name())
                    .enabled(monitoring.getEnabled())
                    .lastExecutedAt(monitoring.getLastExecutedAt())
                    .nextExecutionAt(monitoring.getNextExecutionAt())
                    .activeAlerts(getActiveAlerts(monitoringId).size())
                    .statistics(monitoring.getStatistics())
                    .build();

        } catch (Exception e) {
            log.error("Failed to get monitoring status: {}", monitoringId, e);
            return MonitoringStatus.error(monitoringId, "获取状态失败: " + e.getMessage());
        }
    }

    /**
     * 获取所有活跃监控的状态
     */
    public Map<String, MonitoringStatus> getAllActiveMonitoringStatuses() {
        Map<String, MonitoringStatus> statuses = new HashMap<>();

        for (String monitoringId : activeMonitorings.keySet()) {
            MonitoringStatus status = getMonitoringStatus(monitoringId);
            statuses.put(monitoringId, status);
        }

        return statuses;
    }

    /**
     * 获取监控统计信息
     */
    public Map<String, Object> getMonitoringStatistics() {
        Map<String, Object> statistics = new HashMap<>();

        // 基础统计
        statistics.put("totalActiveMonitorings", activeMonitorings.size());
        statistics.put("totalActiveAlerts", getTotalActiveAlerts());

        // 按类型统计
        Map<String, Long> typeStats = activeMonitorings.values().stream()
                .collect(Collectors.groupingBy(
                        monitoring -> monitoring.getMonitoringType().name(),
                        Collectors.counting()
                ));
        statistics.put("monitoringsByType", typeStats);

        // 按状态统计
        Map<String, Long> statusStats = activeMonitorings.values().stream()
                .collect(Collectors.groupingBy(
                        monitoring -> monitoring.getStatus().name(),
                        Collectors.counting()
                ));
        statistics.put("monitoringsByStatus", statusStats);

        // 执行统计
        long totalExecutions = activeMonitorings.values().stream()
                .filter(monitoring -> monitoring.getStatistics() != null)
                .mapToLong(monitoring -> monitoring.getStatistics().getTotalExecutions())
                .sum();

        long successfulExecutions = activeMonitorings.values().stream()
                .filter(monitoring -> monitoring.getStatistics() != null)
                .mapToLong(monitoring -> monitoring.getStatistics().getSuccessfulExecutions())
                .sum();

        statistics.put("totalExecutions", totalExecutions);
        statistics.put("successfulExecutions", successfulExecutions);
        statistics.put("successRate", totalExecutions > 0 ? (double) successfulExecutions / totalExecutions * 100 : 0.0);

        return statistics;
    }

    /**
     * 获取告警历史
     */
    public List<AlertHistoryItem> getAlertHistory(String monitoringId, LocalDateTime startTime, LocalDateTime endTime) {
        try {
            log.debug("Getting alert history for monitoring: {} from {} to {}", monitoringId, startTime, endTime);

            // TODO: 从数据库查询告警历史
            // 这里返回模拟数据
            List<AlertHistoryItem> history = new ArrayList<>();
            
            // 添加一些模拟历史记录
            for (int i = 0; i < 5; i++) {
                AlertHistoryItem item = AlertHistoryItem.builder()
                        .alertId(UUID.randomUUID().toString())
                        .monitoringId(monitoringId)
                        .alertName("风险等级异常")
                        .alertLevel("HIGH")
                        .message("检测到异常风险模式")
                        .triggeredAt(LocalDateTime.now().minusHours(i + 1))
                        .resolvedAt(i % 2 == 0 ? LocalDateTime.now().minusHours(i) : null)
                        .status(i % 2 == 0 ? "RESOLVED" : "ACTIVE")
                        .build();
                history.add(item);
            }

            return history.stream()
                    .filter(item -> item.getTriggeredAt().isAfter(startTime) && item.getTriggeredAt().isBefore(endTime))
                    .sorted(Comparator.comparing(AlertHistoryItem::getTriggeredAt).reversed())
                    .collect(Collectors.toList());

        } catch (Exception e) {
            log.error("Failed to get alert history for monitoring: {}", monitoringId, e);
            return new ArrayList<>();
        }
    }

    // 定时任务

    /**
     * 定时执行所有活跃监控
     */
    @Scheduled(fixedRate = 60000) // 每分钟执行一次
    public void scheduledExecuteAllMonitorings() {
        try {
            log.debug("Starting scheduled execution of all active monitorings");

            List<String> monitoringIds = new ArrayList<>(activeMonitorings.keySet());
            
            // 批量执行监控
            CompletableFuture<List<RiskMonitoringResult>> results = batchExecuteMonitoring(monitoringIds);
            
            // 处理执行结果
            results.thenAccept(executionResults -> {
                for (RiskMonitoringResult result : executionResults) {
                    if (result.isTriggered()) {
                        handleTriggeredMonitoring(result);
                    }
                    if (!result.isSuccess()) {
                        handleFailedMonitoring(result);
                    }
                }
            });

        } catch (Exception e) {
            log.error("Failed to execute scheduled monitoring", e);
        }
    }

    /**
     * 定时清理过期告警
     */
    @Scheduled(fixedRate = 300000) // 每5分钟执行一次
    public void scheduledCleanupExpiredAlerts() {
        try {
            log.debug("Starting scheduled cleanup of expired alerts");

            int cleanedCount = 0;
            for (RiskMonitoring monitoring : activeMonitorings.values()) {
                cleanedCount += cleanupExpiredAlerts(monitoring);
            }

            if (cleanedCount > 0) {
                log.info("Cleaned up {} expired alerts", cleanedCount);
            }

        } catch (Exception e) {
            log.error("Failed to cleanup expired alerts", e);
        }
    }

    // 私有辅助方法

    /**
     * 获取监控
     */
    private RiskMonitoring getMonitoringById(String monitoringId) {
        // 优先从活跃监控中获取
        RiskMonitoring monitoring = activeMonitorings.get(monitoringId);
        if (monitoring != null) {
            return monitoring;
        }

        // TODO: 从数据库获取
        // return monitoringRepository.findById(monitoringId).orElse(null);
        
        // 返回模拟数据
        return createMockMonitoring(monitoringId);
    }

    /**
     * 检查是否有活跃告警
     */
    private boolean hasActiveAlerts(String monitoringId) {
        RiskMonitoring monitoring = activeMonitorings.get(monitoringId);
        return monitoring != null && 
               monitoring.getActiveAlerts() != null && 
               !monitoring.getActiveAlerts().isEmpty();
    }

    /**
     * 获取活跃告警
     */
    private List<RiskMonitoring.ActiveAlert> getActiveAlerts(String monitoringId) {
        RiskMonitoring monitoring = activeMonitorings.get(monitoringId);
        return monitoring != null && monitoring.getActiveAlerts() != null ? 
                monitoring.getActiveAlerts() : new ArrayList<>();
    }

    /**
     * 获取活跃告警总数
     */
    private int getTotalActiveAlerts() {
        return activeMonitorings.values().stream()
                .mapToInt(monitoring -> monitoring.getActiveAlerts() != null ? monitoring.getActiveAlerts().size() : 0)
                .sum();
    }

    /**
     * 发送告警通知
     */
    private void sendAlertNotification(RiskMonitoring monitoring, String alertName, 
                                       String alertLevel, String message, Map<String, Object> alertData) {
        try {
            log.info("Sending alert notification: {} for monitoring: {}", alertName, monitoring.getMonitoringId());

            // TODO: 实现告警通知发送逻辑
            // 可以通过邮件、短信、钉钉等方式发送通知
            
            // 这里只是记录日志
            log.warn("ALERT NOTIFICATION - Monitoring: {}, Alert: {}, Level: {}, Message: {}",
                    monitoring.getMonitoringId(), alertName, alertLevel, message);

        } catch (Exception e) {
            log.error("Failed to send alert notification", e);
        }
    }

    /**
     * 处理触发的监控
     */
    private void handleTriggeredMonitoring(RiskMonitoringResult result) {
        try {
            log.info("Handling triggered monitoring: {}", result.getMonitoringId());

            // 可以在这里添加额外的处理逻辑
            // 例如：自动触发应急响应、升级处理流程等

        } catch (Exception e) {
            log.error("Failed to handle triggered monitoring: {}", result.getMonitoringId(), e);
        }
    }

    /**
     * 处理失败的监控
     */
    private void handleFailedMonitoring(RiskMonitoringResult result) {
        try {
            log.warn("Handling failed monitoring: {}, error: {}", 
                    result.getMonitoringId(), result.getErrorMessage());

            // 可以在这里添加失败处理逻辑
            // 例如：重试、发送错误通知等

        } catch (Exception e) {
            log.error("Failed to handle failed monitoring: {}", result.getMonitoringId(), e);
        }
    }

    /**
     * 清理过期告警
     */
    private int cleanupExpiredAlerts(RiskMonitoring monitoring) {
        if (monitoring.getActiveAlerts() == null) {
            return 0;
        }

        int cleanedCount = 0;
        LocalDateTime now = LocalDateTime.now();
        List<String> expiredAlertIds = new ArrayList<>();

        for (RiskMonitoring.ActiveAlert alert : monitoring.getActiveAlerts()) {
            // 检查告警是否过期（例如超过24小时）
            if (alert.getTriggeredAt() != null && 
                alert.getTriggeredAt().isBefore(now.minusHours(24))) {
                expiredAlertIds.add(alert.getAlertId());
            }
        }

        // 移除过期告警
        monitoring.getActiveAlerts().removeIf(alert -> expiredAlertIds.contains(alert.getAlertId()));
        cleanedCount = expiredAlertIds.size();

        if (cleanedCount > 0) {
            monitoring.setUpdatedAt(LocalDateTime.now());
        }

        return cleanedCount;
    }

    /**
     * 创建模拟监控
     */
    private RiskMonitoring createMockMonitoring(String monitoringId) {
        return RiskMonitoring.builder()
                .monitoringId(monitoringId)
                .monitoringName("模拟监控-" + monitoringId)
                .description("用于测试的模拟监控")
                .monitoringType(RiskMonitoring.MonitoringType.REAL_TIME)
                .status(RiskMonitoring.MonitoringStatus.ACTIVE)
                .enabled(true)
                .statistics(new RiskMonitoring.ExecutionStatistics())
                .activeAlerts(new ArrayList<>())
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();
    }

    // 内部类定义

    /**
     * 监控结果
     */
    @lombok.Data
    @lombok.Builder
    public static class RiskMonitoringResult {
        private String monitoringId;
        private String monitoringName;
        private boolean success;
        private boolean triggered;
        private LocalDateTime executionTime;
        private Map<String, Object> metrics;
        private List<RiskMonitoring.ConditionEvaluationResult> conditionResults;
        private boolean alertTriggered;
        private List<RiskMonitoring.ActiveAlert> activeAlerts;
        private String errorMessage;

        public static RiskMonitoringResult error(String monitoringId, String errorMessage) {
            return RiskMonitoringResult.builder()
                    .monitoringId(monitoringId)
                    .success(false)
                    .errorMessage(errorMessage)
                    .executionTime(LocalDateTime.now())
                    .build();
        }

        public static RiskMonitoringResult skipped(String monitoringId, String reason) {
            return RiskMonitoringResult.builder()
                    .monitoringId(monitoringId)
                    .success(true)
                    .triggered(false)
                    .errorMessage(reason)
                    .executionTime(LocalDateTime.now())
                    .build();
        }
    }

    /**
     * 监控状态
     */
    @lombok.Data
    @lombok.Builder
    public static class MonitoringStatus {
        private String monitoringId;
        private String monitoringName;
        private String status;
        private Boolean enabled;
        private LocalDateTime lastExecutedAt;
        private LocalDateTime nextExecutionAt;
        private Integer activeAlerts;
        private RiskMonitoring.ExecutionStatistics statistics;
        private String errorMessage;

        public static MonitoringStatus notFound(String monitoringId) {
            return MonitoringStatus.builder()
                    .monitoringId(monitoringId)
                    .errorMessage("监控不存在")
                    .build();
        }

        public static MonitoringStatus error(String monitoringId, String errorMessage) {
            return MonitoringStatus.builder()
                    .monitoringId(monitoringId)
                    .errorMessage(errorMessage)
                    .build();
        }
    }

    /**
     * 告警历史项
     */
    @lombok.Data
    @lombok.Builder
    public static class AlertHistoryItem {
        private String alertId;
        private String monitoringId;
        private String alertName;
        private String alertLevel;
        private String message;
        private LocalDateTime triggeredAt;
        private LocalDateTime resolvedAt;
        private String status;
        private Map<String, Object> alertData;
    }
}