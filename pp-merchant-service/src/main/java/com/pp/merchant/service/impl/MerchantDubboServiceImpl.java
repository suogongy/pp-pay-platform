package com.pp.merchant.service.impl;

import com.pp.common.dto.merchant.MerchantDTO;
import com.pp.common.core.result.Result;
import com.pp.merchant.api.MerchantDubboService;
import com.pp.merchant.service.MerchantService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.dubbo.config.annotation.DubboService;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;

/**
 * 商户Dubbo服务实现
 *
 * @author PP Team
 * @version 1.0.0
 */
@Slf4j
@Service
@DubboService(
    version = "1.0.0",
    group = "merchant-service",
    timeout = 60000,
    retries = 0
)
@RequiredArgsConstructor
public class MerchantDubboServiceImpl implements MerchantDubboService {

    private final MerchantService merchantService;

    @Override
    public Result<MerchantDTO> getMerchantById(Long merchantId) {
        log.debug("Dubbo调用: getMerchantById, merchantId: {}", merchantId);
        return merchantService.getMerchantById(merchantId);
    }

    @Override
    public Result<MerchantDTO> getMerchantByNo(String merchantNo) {
        log.debug("Dubbo调用: getMerchantByNo, merchantNo: {}", merchantNo);
        return merchantService.getMerchantByNo(merchantNo);
    }

    @Override
    public Result<MerchantDTO> createMerchant(MerchantDTO merchantDTO) {
        log.debug("Dubbo调用: createMerchant, merchantName: {}", merchantDTO.getMerchantName());
        // TODO: 实现创建商户逻辑
        return Result.failed("功能暂未实现");
    }

    @Override
    public Result<MerchantDTO> updateMerchant(MerchantDTO merchantDTO) {
        log.debug("Dubbo调用: updateMerchant, merchantId: {}", merchantDTO.getMerchantId());
        return merchantService.updateMerchant(merchantDTO.getMerchantId(), merchantDTO);
    }

    @Override
    public Result<Boolean> activateMerchant(Long merchantId) {
        log.debug("Dubbo调用: activateMerchant, merchantId: {}", merchantId);
        return merchantService.activateMerchant(merchantId, "SYSTEM");
    }

    @Override
    public Result<Boolean> suspendMerchant(Long merchantId, String reason) {
        log.debug("Dubbo调用: suspendMerchant, merchantId: {}, reason: {}", merchantId, reason);
        return merchantService.suspendMerchant(merchantId, reason, "SYSTEM");
    }

    @Override
    public Result<List<MerchantDTO>> listMerchants(String status, Integer pageNum, Integer pageSize) {
        log.debug("Dubbo调用: listMerchants, status: {}, pageNum: {}, pageSize: {}", status, pageNum, pageSize);
        return merchantService.listMerchants(status, pageNum, pageSize);
    }

    /**
     * 检查商户是否有效
     */
    public Result<Boolean> validateMerchant(Long merchantId, BigDecimal amount) {
        log.debug("Dubbo调用: validateMerchant, merchantId: {}, amount: {}", merchantId, amount);
        Result<MerchantDTO> merchantResult = merchantService.getMerchantById(merchantId);

        if (!merchantResult.isSuccess()) {
            return Result.failed("商户不存在");
        }

        MerchantDTO merchant = merchantResult.getData();
        if (!"ACTIVE".equals(merchant.getStatus())) {
            return Result.failed("商户状态异常");
        }

        // 检查单笔限额
        if (amount.compareTo(merchant.getSingleLimit()) > 0) {
            return Result.failed("交易金额超过单笔限额");
        }

        return Result.success(true);
    }
}