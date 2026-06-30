package com.bnc.livechat.server.manager.biz.redpacket;

import com.akulaku.platform.components.serviceframework.client.annotations.ALClient;
import com.bnc.livechat.red.packet.api.constant.TransfertStatusEnum;
import com.bnc.livechat.red.packet.api.dto.RedPacketAfterTransferHandleReq;
import com.bnc.livechat.red.packet.api.dto.RedPacketModifyReq;
import com.bnc.livechat.red.packet.api.exception.RedPacketErrorCode;
import com.bnc.livechat.red.packet.api.service.RedPacketService;
import com.bnc.neith.basic.response.dto.ApiResponse;
import com.bnc.transaction.api.eum.TransactionStatusEnum;
import com.byb.api.constant.FieldConstants;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * @author bingbing
 * @version 1.0
 * @Date 2022/2/23 17:33
 * @DESCRIPTION 红包转账失败处理
 */
@Service
public class RedPacketTransferFailProcessor implements RedPacketTransferResultProcessor{
    private static final Logger LOGGER = LoggerFactory.getLogger(RedPacketTransferFailProcessor.class);

    @ALClient(timeout = FieldConstants.RPC_TIME_OUT)
    private RedPacketService redPacketService;
    @Override
    public ApiResponse<Void>  handleResult(RedPacketAfterTransferHandleReq req) {
        LOGGER.error("red packet transfer result fail, req = {}", req);
        RedPacketModifyReq redPacketUpdate = new RedPacketModifyReq();
        redPacketUpdate.setPacketId(req.getPacketId());
        redPacketUpdate.setTransferStatus(TransfertStatusEnum.PAY_FAILED.getValue());
        redPacketService.modifyRedPacketRecord(redPacketUpdate);
        return ApiResponse.error(RedPacketErrorCode.TRANSFER_PROCESSING_ERROR);
    }

    @Override
    public TransactionStatusEnum getStatus() {
        return TransactionStatusEnum.FAIL;
    }
}
