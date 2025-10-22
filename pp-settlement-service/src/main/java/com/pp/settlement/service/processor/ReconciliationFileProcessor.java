package com.pp.settlement.service.processor;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 对账文件处理器
 *
 * @author PP Team
 * @version 1.0.0
 */
@Slf4j
@Service
public class ReconciliationFileProcessor {

    private static final String FILE_SEPARATOR = ",";
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    // 文件处理缓存
    private final Map<String, FileProcessingContext> processingCache = new ConcurrentHashMap<>();

    /**
     * 处理对账文件
     *
     * @param filePath 文件路径
     * @param fileType 文件类型（SYSTEM/CHANNEL）
     * @return 处理结果
     */
    public FileProcessResult processReconciliationFile(String filePath, String fileType) {
        log.info("开始处理对账文件: filePath={}, fileType={}", filePath, fileType);

        FileProcessingContext context = new FileProcessingContext();
        context.setFilePath(filePath);
        context.setFileType(fileType);
        context.setStartTime(LocalDateTime.now());

        try {
            File file = new File(filePath);
            if (!file.exists()) {
                throw new RuntimeException("对账文件不存在: " + filePath);
            }

            List<ReconciliationRecord> records = parseFile(file, fileType);
            context.setTotalRecords(records.size());
            context.setProcessedRecords(records.size());
            context.setRecords(records);

            // 数据验证
            validateRecords(records, fileType);

            context.setEndTime(LocalDateTime.now());
            context.setStatus(FileProcessStatus.SUCCESS);

            log.info("对账文件处理完成: filePath={}, recordCount={}", filePath, records.size());

            return FileProcessResult.success(context);

        } catch (Exception e) {
            log.error("对账文件处理失败: filePath={}", filePath, e);
            context.setEndTime(LocalDateTime.now());
            context.setStatus(FileProcessStatus.FAILED);
            context.setErrorMessage(e.getMessage());

            return FileProcessResult.failure(context, e.getMessage());
        } finally {
            processingCache.put(filePath, context);
        }
    }

    /**
     * 解析对账文件
     *
     * @param file 文件对象
     * @param fileType 文件类型
     * @return 解析结果
     */
    private List<ReconciliationRecord> parseFile(File file, String fileType) throws IOException {
        List<ReconciliationRecord> records = new ArrayList<>();

        try (BufferedReader reader = new BufferedReader(new FileReader(file))) {
            String line;
            int lineNumber = 0;

            // 跳过文件头
            String header = reader.readLine();
            lineNumber++;

            while ((line = reader.readLine()) != null) {
                lineNumber++;

                try {
                    ReconciliationRecord record = parseLine(line, fileType, lineNumber);
                    if (record != null) {
                        records.add(record);
                    }
                } catch (Exception e) {
                    log.warn("解析文件行失败: filePath={}, lineNumber={}, line={}, error={}",
                            file.getPath(), lineNumber, line, e.getMessage());
                    // TODO: 记录解析失败的行
                }
            }
        }

        return records;
    }

    /**
     * 解析文件行
     *
     * @param line 文件行内容
     * @param fileType 文件类型
     * @param lineNumber 行号
     * @return 解析后的记录
     */
    private ReconciliationRecord parseLine(String line, String fileType, int lineNumber) {
        if (line == null || line.trim().isEmpty()) {
            return null;
        }

        String[] fields = line.split(FILE_SEPARATOR);
        if (fields.length < 8) {
            throw new RuntimeException("文件格式错误，字段数量不足");
        }

        try {
            ReconciliationRecord record = new ReconciliationRecord();
            record.setLineNumber(lineNumber);
            record.setFileType(fileType);

            // 根据文件类型解析字段
            if ("SYSTEM".equalsIgnoreCase(fileType)) {
                return parseSystemRecord(fields, record);
            } else if ("CHANNEL".equalsIgnoreCase(fileType)) {
                return parseChannelRecord(fields, record);
            } else {
                throw new RuntimeException("不支持的文件类型: " + fileType);
            }

        } catch (Exception e) {
            throw new RuntimeException("解析文件行失败: " + e.getMessage(), e);
        }
    }

    /**
     * 解析系统记录
     */
    private ReconciliationRecord parseSystemRecord(String[] fields, ReconciliationRecord record) {
        record.setTransactionId(fields[0].trim());
        record.setMerchantId(Long.valueOf(fields[1].trim()));
        record.setOrderId(fields[2].trim());
        record.setAmount(new BigDecimal(fields[3].trim()));
        record.setCurrency(fields[4].trim());
        record.setStatus(fields[5].trim());
        record.setTransactionTime(LocalDateTime.parse(fields[6].trim(), DATE_FORMATTER));
        record.setChannelTransactionId(fields[7].trim());

        if (fields.length > 8) {
            record.setFee(new BigDecimal(fields[8].trim()));
        }
        if (fields.length > 9) {
            record.setMerchantOrderId(fields[9].trim());
        }

        return record;
    }

    /**
     * 解析渠道记录
     */
    private ReconciliationRecord parseChannelRecord(String[] fields, ReconciliationRecord record) {
        record.setChannelTransactionId(fields[0].trim());
        record.setMerchantId(Long.valueOf(fields[1].trim()));
        record.setAmount(new BigDecimal(fields[2].trim()));
        record.setCurrency(fields[3].trim());
        record.setStatus(fields[4].trim());
        record.setTransactionTime(LocalDateTime.parse(fields[5].trim(), DATE_FORMATTER));
        record.setTransactionId(fields[6].trim());

        if (fields.length > 7) {
            record.setFee(new BigDecimal(fields[7].trim()));
        }
        if (fields.length > 8) {
            record.setChannelCode(fields[8].trim());
        }

        return record;
    }

    /**
     * 验证记录数据
     *
     * @param records 记录列表
     * @param fileType 文件类型
     */
    private void validateRecords(List<ReconciliationRecord> records, String fileType) {
        for (ReconciliationRecord record : records) {
            validateRecord(record, fileType);
        }
    }

    /**
     * 验证单条记录
     *
     * @param record 记录对象
     * @param fileType 文件类型
     */
    private void validateRecord(ReconciliationRecord record, String fileType) {
        if (record.getAmount() == null || record.getAmount().compareTo(BigDecimal.ZERO) <= 0) {
            throw new RuntimeException("金额必须大于0: " + record);
        }

        if (record.getMerchantId() == null || record.getMerchantId() <= 0) {
            throw new RuntimeException("商户ID无效: " + record);
        }

        if (record.getTransactionTime() == null) {
            throw new RuntimeException("交易时间无效: " + record);
        }

        // 其他业务验证...
    }

    /**
     * 生成对账结果文件
     *
     * @param records 记录列表
     * @param outputPath 输出路径
     * @return 生成结果
     */
    public FileGenerateResult generateReconciliationResultFile(List<ReconciliationRecord> records, String outputPath) {
        log.info("生成对账结果文件: outputPath={}, recordCount={}", outputPath, records.size());

        try {
            Path path = Paths.get(outputPath);
            Files.createDirectories(path.getParent());

            try (BufferedWriter writer = new BufferedWriter(new FileWriter(outputPath))) {
                // 写入文件头
                writeHeader(writer);

                // 写入数据行
                for (ReconciliationRecord record : records) {
                    writeRecord(writer, record);
                }
            }

            log.info("对账结果文件生成完成: {}", outputPath);
            return FileGenerateResult.success(outputPath, records.size());

        } catch (Exception e) {
            log.error("生成对账结果文件失败: outputPath={}", outputPath, e);
            return FileGenerateResult.failure(outputPath, e.getMessage());
        }
    }

    /**
     * 写入文件头
     */
    private void writeHeader(BufferedWriter writer) throws IOException {
        writer.write("交易ID,商户ID,订单ID,金额,币种,状态,交易时间,渠道交易ID,手续费,匹配状态");
        writer.newLine();
    }

    /**
     * 写入记录行
     */
    private void writeRecord(BufferedWriter writer, ReconciliationRecord record) throws IOException {
        StringBuilder line = new StringBuilder();
        line.append(record.getTransactionId()).append(FILE_SEPARATOR);
        line.append(record.getMerchantId()).append(FILE_SEPARATOR);
        line.append(record.getOrderId()).append(FILE_SEPARATOR);
        line.append(record.getAmount()).append(FILE_SEPARATOR);
        line.append(record.getCurrency()).append(FILE_SEPARATOR);
        line.append(record.getStatus()).append(FILE_SEPARATOR);
        line.append(record.getTransactionTime().format(DATE_FORMATTER)).append(FILE_SEPARATOR);
        line.append(record.getChannelTransactionId()).append(FILE_SEPARATOR);
        line.append(record.getFee() != null ? record.getFee() : "0").append(FILE_SEPARATOR);
        line.append(record.getMatchStatus() != null ? record.getMatchStatus() : "UNKNOWN");

        writer.write(line.toString());
        writer.newLine();
    }

    /**
     * 获取文件处理状态
     *
     * @param filePath 文件路径
     * @return 处理状态
     */
    public FileProcessingContext getFileProcessingStatus(String filePath) {
        return processingCache.get(filePath);
    }

    /**
     * 清理过期的处理缓存
     */
    public void clearExpiredCache() {
        LocalDateTime expireTime = LocalDateTime.now().minusHours(24);
        processingCache.entrySet().removeIf(entry ->
            entry.getValue().getStartTime().isBefore(expireTime));
    }

    // ========== 数据类 ==========

    /**
     * 对账记录
     */
    public static class ReconciliationRecord {
        private Integer lineNumber;
        private String fileType;
        private String transactionId;
        private String channelTransactionId;
        private Long merchantId;
        private String orderId;
        private String merchantOrderId;
        private BigDecimal amount;
        private String currency;
        private String status;
        private LocalDateTime transactionTime;
        private BigDecimal fee;
        private String channelCode;
        private String matchStatus; // MATCHED/UNMATCHED/PARTIAL
        private String differenceReason;

        // getters and setters...
    }

    /**
     * 文件处理上下文
     */
    public static class FileProcessingContext {
        private String filePath;
        private String fileType;
        private LocalDateTime startTime;
        private LocalDateTime endTime;
        private FileProcessStatus status;
        private String errorMessage;
        private Integer totalRecords;
        private Integer processedRecords;
        private List<ReconciliationRecord> records;

        // getters and setters...
    }

    /**
     * 文件处理结果
     */
    public static class FileProcessResult {
        private boolean success;
        private FileProcessingContext context;
        private String errorMessage;

        public static FileProcessResult success(FileProcessingContext context) {
            FileProcessResult result = new FileProcessResult();
            result.success = true;
            result.context = context;
            return result;
        }

        public static FileProcessResult failure(FileProcessingContext context, String errorMessage) {
            FileProcessResult result = new FileProcessResult();
            result.success = false;
            result.context = context;
            result.errorMessage = errorMessage;
            return result;
        }

        // getters and setters...
    }

    /**
     * 文件生成结果
     */
    public static class FileGenerateResult {
        private boolean success;
        private String filePath;
        private Integer recordCount;
        private String errorMessage;

        public static FileGenerateResult success(String filePath, Integer recordCount) {
            FileGenerateResult result = new FileGenerateResult();
            result.success = true;
            result.filePath = filePath;
            result.recordCount = recordCount;
            return result;
        }

        public static FileGenerateResult failure(String filePath, String errorMessage) {
            FileGenerateResult result = new FileGenerateResult();
            result.success = false;
            result.filePath = filePath;
            result.errorMessage = errorMessage;
            return result;
        }

        // getters and setters...
    }

    /**
     * 文件处理状态
     */
    public enum FileProcessStatus {
        PENDING("待处理"),
        PROCESSING("处理中"),
        SUCCESS("成功"),
        FAILED("失败");

        private final String description;

        FileProcessStatus(String description) {
            this.description = description;
        }

        public String getDescription() {
            return description;
        }
    }
}