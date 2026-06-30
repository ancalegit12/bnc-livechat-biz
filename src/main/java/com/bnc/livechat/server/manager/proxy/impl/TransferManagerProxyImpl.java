package com.bnc.livechat.server.manager.proxy.impl;

import com.akulaku.platform.components.base.util.domain.ALResponse;
import com.akulaku.platform.components.serviceframework.client.annotations.ALClient;
import com.bnc.livechat.red.packet.api.exception.SplitBillErrorCode;
import com.bnc.livechat.server.manager.proxy.TransferManagerProxy;
import com.bnc.transaction.api.dto.comm.CommonOrderTransferReq;
import com.bnc.transaction.api.dto.comm.CommonOrderTransferResp;
import com.bnc.transaction.api.service.comm.OpCommTransferService;
import com.byb.api.constant.FieldConstants;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class TransferManagerProxyImpl implements TransferManagerProxy {

    private static final Logger LOGGER = LoggerFactory.getLogger(RiskBlockCodeManagerProxyImpl.class);

    @ALClient(timeout = FieldConstants.RPC_TIME_OUT)
    private OpCommTransferService opCommTransferService;

    @Override
    public ALResponse<CommonOrderTransferResp> orderTransferSubmit(CommonOrderTransferReq transferReq) {
        try {
            ALResponse<CommonOrderTransferResp> resp = opCommTransferService.orderTransferSubmit(transferReq);
            return resp;
        } catch (Exception e) {
            LOGGER.error("invoke transfer service error: ", e);
            return ALResponse.error(SplitBillErrorCode.TRANSFER_SERVICE_ERROR);
        }
    }
}
