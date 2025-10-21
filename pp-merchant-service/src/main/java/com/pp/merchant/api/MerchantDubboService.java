package com.pp.merchant.api;

import com.pp.common.dto.merchant.MerchantDTO;
import com.pp.common.core.result.Result;
import org.apache.dubbo.config.annotation.DubboService;

import java.util.List;

/**
 * 商户服务Dubbo接口
 *
 * @author PP Team
 * @version 1.0.0
 */
@DubboService(
    version = "1.0.0",
    group = "merchant-service",
    interfaceClass = MerchantDubboService.class,
    timeout = 60000,
    retries = 0
)
public interface MerchantDubboService {

    /**
     * 根据商户ID查询商户信息
     *
     * @param merchantId 商户ID
     * @return 商户信息
     */
    Result<MerchantDTO> getMerchantById(Long merchantId);

    /**
     * 根据商户编号查询商户信息
     *
     * @param merchantNo 商户编号
     * @return 商户信息
     */
    Result<MerchantDTO> getMerchantByNo(String merchantNo);

    /**
     * 创建商户
     *
     * @param merchantDTO 商户信息
     * @return 创建结果
     */
    Result<MerchantDTO> createMerchant(MerchantDTO merchantDTO);

    /**
     * 更新商户信息
     *
     * @param merchantDTO 商户信息
     * @return 更新结果
     */
    Result<MerchantDTO> updateMerchant(MerchantDTO merchantDTO);

    /**
     * 激活商户
     *
     * @param merchantId 商户ID
     * @return 操作结果
     */
    Result<Boolean> activateMerchant(Long merchantId);

    /**
     * 暂停商户
     *
     * @param merchantId 商户ID
     * @param reason 暂停原因
     * @return 操作结果
     */
    Result<Boolean> suspendMerchant(Long merchantId, String reason);

    /**
     * 分页查询商户列表
     *
     * @param status 商户状态
     * @param pageNum 页码
     * @param pageSize 页大小
     * @return 商户列表
     */
    Result<List<MerchantDTO>> listMerchants(String status, Integer pageNum, Integer pageSize);
}