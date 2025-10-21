package com.pp.merchant.service;

import com.pp.common.dto.merchant.MerchantDTO;
import com.pp.common.core.result.Result;
import com.pp.merchant.domain.Merchant;
import com.pp.merchant.repository.MerchantRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * 商户服务实现
 *
 * @author PP Team
 * @version 1.0.0
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MerchantService {

    private final MerchantRepository merchantRepository;

    /**
     * 根据ID查询商户
     */
    @Cacheable(value = "merchant", key = "#merchantId")
    @Transactional(readOnly = true)
    public Result<MerchantDTO> getMerchantById(Long merchantId) {
        try {
            Optional<Merchant> merchantOpt = merchantRepository.findById(merchantId);
            if (merchantOpt.isEmpty()) {
                return Result.failed("商户不存在");
            }

            Merchant merchant = merchantOpt.get();
            MerchantDTO merchantDTO = convertToDTO(merchant);
            return Result.success(merchantDTO);
        } catch (Exception e) {
            log.error("查询商户失败, merchantId: {}", merchantId, e);
            return Result.failed("查询商户失败");
        }
    }

    /**
     * 根据商户编号查询商户
     */
    @Cacheable(value = "merchant", key = "#merchantNo")
    @Transactional(readOnly = true)
    public Result<MerchantDTO> getMerchantByNo(String merchantNo) {
        try {
            Optional<Merchant> merchantOpt = merchantRepository.findByMerchantNo(merchantNo);
            if (merchantOpt.isEmpty()) {
                return Result.failed("商户不存在");
            }

            Merchant merchant = merchantOpt.get();
            MerchantDTO merchantDTO = convertToDTO(merchant);
            return Result.success(merchantDTO);
        } catch (Exception e) {
            log.error("查询商户失败, merchantNo: {}", merchantNo, e);
            return Result.failed("查询商户失败");
        }
    }

    /**
     * 分页查询商户列表
     */
    @Transactional(readOnly = true)
    public Result<List<MerchantDTO>> listMerchants(String status, Integer pageNum, Integer pageSize) {
        try {
            List<Merchant> merchants;
            if (status != null && !status.isEmpty()) {
                Merchant.MerchantStatus merchantStatus = Merchant.MerchantStatus.valueOf(status.toUpperCase());
                merchants = merchantRepository.findByStatus(merchantStatus, pageNum, pageSize);
            } else {
                merchants = merchantRepository.findAll(pageNum, pageSize);
            }

            List<MerchantDTO> merchantDTOs = merchants.stream()
                    .map(this::convertToDTO)
                    .collect(Collectors.toList());

            return Result.success(merchantDTOs);
        } catch (Exception e) {
            log.error("查询商户列表失败, status: {}, pageNum: {}, pageSize: {}", status, pageNum, pageSize, e);
            return Result.failed("查询商户列表失败");
        }
    }

    /**
     * 激活商户
     */
    @CacheEvict(value = "merchant", key = "#merchantId")
    @Transactional
    public Result<Boolean> activateMerchant(Long merchantId, String operatorId) {
        try {
            Optional<Merchant> merchantOpt = merchantRepository.findById(merchantId);
            if (merchantOpt.isEmpty()) {
                return Result.failed("商户不存在");
            }

            Merchant merchant = merchantOpt.get();
            merchant.activate(operatorId);
            merchantRepository.save(merchant);

            log.info("商户激活成功, merchantId: {}, operatorId: {}", merchantId, operatorId);
            return Result.success(true);
        } catch (Exception e) {
            log.error("激活商户失败, merchantId: {}, operatorId: {}", merchantId, operatorId, e);
            return Result.failed("激活商户失败");
        }
    }

    /**
     * 暂停商户
     */
    @CacheEvict(value = "merchant", key = "#merchantId")
    @Transactional
    public Result<Boolean> suspendMerchant(Long merchantId, String reason, String operatorId) {
        try {
            Optional<Merchant> merchantOpt = merchantRepository.findById(merchantId);
            if (merchantOpt.isEmpty()) {
                return Result.failed("商户不存在");
            }

            Merchant merchant = merchantOpt.get();
            merchant.suspend(reason, operatorId);
            merchantRepository.save(merchant);

            log.info("商户暂停成功, merchantId: {}, reason: {}, operatorId: {}", merchantId, reason, operatorId);
            return Result.success(true);
        } catch (Exception e) {
            log.error("暂停商户失败, merchantId: {}, reason: {}, operatorId: {}", merchantId, reason, operatorId, e);
            return Result.failed("暂停商户失败");
        }
    }

    /**
     * 更新商户信息
     */
    @CacheEvict(value = "merchant", key = "#merchantId")
    @Transactional
    public Result<MerchantDTO> updateMerchant(Long merchantId, MerchantDTO merchantDTO) {
        try {
            Optional<Merchant> merchantOpt = merchantRepository.findById(merchantId);
            if (merchantOpt.isEmpty()) {
                return Result.failed("商户不存在");
            }

            Merchant merchant = merchantOpt.get();
            merchant.updateInfo(
                    merchantDTO.getMerchantName(),
                    merchantDTO.getContactPerson(),
                    merchantDTO.getContactPhone(),
                    merchantDTO.getContactEmail(),
                    merchantDTO.getBusinessAddress()
            );

            merchantRepository.save(merchant);
            MerchantDTO updatedDTO = convertToDTO(merchant);

            log.info("商户信息更新成功, merchantId: {}", merchantId);
            return Result.success(updatedDTO);
        } catch (Exception e) {
            log.error("更新商户信息失败, merchantId: {}", merchantId, e);
            return Result.failed("更新商户信息失败");
        }
    }

    /**
     * 调整交易限额
     */
    @CacheEvict(value = "merchant", key = "#merchantId")
    @Transactional
    public Result<Boolean> adjustLimits(Long merchantId, java.math.BigDecimal dailyLimit,
                                       java.math.BigDecimal singleLimit, String operatorId) {
        try {
            Optional<Merchant> merchantOpt = merchantRepository.findById(merchantId);
            if (merchantOpt.isEmpty()) {
                return Result.failed("商户不存在");
            }

            Merchant merchant = merchantOpt.get();
            merchant.adjustLimits(dailyLimit, singleLimit, operatorId);
            merchantRepository.save(merchant);

            log.info("商户限额调整成功, merchantId: {}, dailyLimit: {}, singleLimit: {}, operatorId: {}",
                    merchantId, dailyLimit, singleLimit, operatorId);
            return Result.success(true);
        } catch (Exception e) {
            log.error("调整商户限额失败, merchantId: {}, dailyLimit: {}, singleLimit: {}, operatorId: {}",
                    merchantId, dailyLimit, singleLimit, operatorId, e);
            return Result.failed("调整商户限额失败");
        }
    }

    /**
     * 商户DTO转换
     */
    private MerchantDTO convertToDTO(Merchant merchant) {
        MerchantDTO dto = new MerchantDTO();
        BeanUtils.copyProperties(merchant, dto);
        dto.setStatus(merchant.getStatus().name());
        dto.setRiskLevel(merchant.getRiskLevel().name());
        return dto;
    }
}