package com.pp.payment.eventstore.repository;

import com.pp.payment.aggregate.PaymentTransactionSnapshot;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 快照Repository接口
 *
 * 定义快照数据的数据访问方法
 * 支持分片数据库的快照存储和查询
 *
 * @author PP Team
 * @version 1.0.0
 */
public interface SnapshotRepository {

    /**
     * 保存快照
     */
    void save(PaymentTransactionSnapshot snapshot);

    /**
     * 根据聚合ID获取最新快照
     */
    PaymentTransactionSnapshot findLatestByAggregateId(String aggregateId);

    /**
     * 根据聚合ID和版本获取快照
     */
    PaymentTransactionSnapshot findByAggregateIdAndVersion(String aggregateId, Long version);

    /**
     * 根据聚合ID获取快照列表
     */
    List<PaymentTransactionSnapshot> findByAggregateId(String aggregateId, int limit);

    /**
     * 获取指定版本之后的快照
     */
    List<PaymentTransactionSnapshot> findByAggregateIdAfterVersion(String aggregateId, Long afterVersion);

    /**
     * 检查快照是否存在
     */
    boolean existsByAggregateIdAndVersion(String aggregateId, Long version);

    /**
     * 删除指定时间之前的快照
     */
    int deleteSnapshotsBefore(LocalDateTime beforeTime);

    /**
     * 删除指定聚合根的所有快照
     */
    int deleteByAggregateId(String aggregateId);

    /**
     * 获取快照统计信息
     */
    SnapshotStatistics getStatistics();

    /**
     * 清理过期快照
     */
    int cleanupExpiredSnapshots(int maxAgeHours);

    /**
     * 获取快照大小统计
     */
    List<SnapshotSizeInfo> getSizeStatistics();

    /**
     * 重建快照索引
     */
    void rebuildIndexes();

    /**
     * 批量获取快照
     */
    List<PaymentTransactionSnapshot> findByAggregateIds(List<String> aggregateIds);

    /**
     * 获取需要修复的快照
     */
    List<String> findSnapshotsNeedingRepair();

    /**
     * 修复快照数据
     */
    int repairSnapshotData();

    /**
     * 导出快照数据
     */
    void exportSnapshots(String filePath, LocalDateTime startTime, LocalDateTime endTime);

    /**
     * 导入快照数据
     */
    void importSnapshots(String filePath);

    /**
     * 获取快照的聚合根列表
     */
    List<String> getAllAggregateIds();

    /**
     * 根据版本范围获取快照
     */
    List<PaymentTransactionSnapshot> findByVersionRange(Long fromVersion, Long toVersion);

    /**
     * 获取快照创建时间分布
     */
    List<SnapshotDistribution> getCreationTimeDistribution(LocalDateTime startTime, LocalDateTime endTime);
}

/**
 * 快照统计信息
 */
class SnapshotStatistics {
    private long totalSnapshots;
    private long totalSize;
    private long expiredSnapshots;
    private LocalDateTime oldestSnapshotTime;
    private LocalDateTime newestSnapshotTime;
    private double averageSize;

    // getters and setters
    public long getTotalSnapshots() { return totalSnapshots; }
    public void setTotalSnapshots(long totalSnapshots) { this.totalSnapshots = totalSnapshots; }

    public long getTotalSize() { return totalSize; }
    public void setTotalSize(long totalSize) { this.totalSize = totalSize; }

    public long getExpiredSnapshots() { return expiredSnapshots; }
    public void setExpiredSnapshots(long expiredSnapshots) { this.expiredSnapshots = expiredSnapshots; }

    public LocalDateTime getOldestSnapshotTime() { return oldestSnapshotTime; }
    public void setOldestSnapshotTime(LocalDateTime oldestSnapshotTime) { this.oldestSnapshotTime = oldestSnapshotTime; }

    public LocalDateTime getNewestSnapshotTime() { return newestSnapshotTime; }
    public void setNewestSnapshotTime(LocalDateTime newestSnapshotTime) { this.newestSnapshotTime = newestSnapshotTime; }

    public double getAverageSize() { return averageSize; }
    public void setAverageSize(double averageSize) { this.averageSize = averageSize; }
}

/**
 * 快照大小信息
 */
class SnapshotSizeInfo {
    private String aggregateId;
    private long version;
    private long size;
    private LocalDateTime createdAt;

    // getters and setters
    public String getAggregateId() { return aggregateId; }
    public void setAggregateId(String aggregateId) { this.aggregateId = aggregateId; }

    public long getVersion() { return version; }
    public void setVersion(long version) { this.version = version; }

    public long getSize() { return size; }
    public void setSize(long size) { this.size = size; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}

/**
 * 快照创建时间分布
 */
class SnapshotDistribution {
    private String timeSlot;
    private long count;
    private long totalSize;

    // getters and setters
    public String getTimeSlot() { return timeSlot; }
    public void setTimeSlot(String timeSlot) { this.timeSlot = timeSlot; }

    public long getCount() { return count; }
    public void setCount(long count) { this.count = count; }

    public long getTotalSize() { return totalSize; }
    public void setTotalSize(long totalSize) { this.totalSize = totalSize; }
}