package com.bnc.livechat.server.manager.proxy.impl;

import com.akulaku.platform.components.base.util.domain.ALResponse;
import com.akulaku.platform.components.serviceframework.client.annotations.ALClient;
import com.bnc.livechat.red.packet.api.exception.SplitBillErrorCode;
import com.bnc.livechat.server.manager.proxy.RiskBlockCodeManagerProxy;
import com.bnc.risk.business.api.service.RiskBlockCodeService;
import com.bnc.risk.event.api.dto.req.BlockCodeReq;
import com.bnc.risk.event.api.dto.resp.BlockCodeResp;
import com.byb.api.constant.FieldConstants;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.Objects;

/**
 * 代理所有BNC Risk服务的接口
 */
@Service
public class RiskBlockCodeManagerProxyImpl implements RiskBlockCodeManagerProxy {

    private static final Logger LOGGER = LoggerFactory.getLogger(RiskBlockCodeManagerProxyImpl.class);

    @ALClient(timeout = FieldConstants.RPC_TIME_OUT)
    private RiskBlockCodeService riskBlockCodeService;

    /**
     * 转账安全拦截错误码
     */
    private static final String TRANSFER_DENY_CODE = "5601";

    @Override
    public ALResponse<BlockCodeResp> queryRiskBlockCode(BlockCodeReq var1) {
        try {
            ALResponse<BlockCodeResp> blockCodeResp = riskBlockCodeService.queryRiskBlockCode(var1);
            if (blockCodeResp.resultIsSuccess() && Objects.nonNull(blockCodeResp.getData())) {
                if (Objects.equals(blockCodeResp.getData().getStatus(), (byte) 0)) {
                    // 风控用户标签不通过，返回5601
                    LOGGER.error("user {} create bill {} block code fail", var1.getUid(), var1.getOrderId());
                    return ALResponse.error(TRANSFER_DENY_CODE);
                }
            } else {
                // 调用接口错误，但不中断业务流程，直接返回成功
                LOGGER.error("invoke risk block service error: {}", blockCodeResp.getCode());
            }
        } catch (Exception e) {
            // 接口调用失败，只是记录日志，不中断业务流程
            LOGGER.error("invoke risk block service exception: ", e);
        }
        return ALResponse.SUCCESS;
    }
}
