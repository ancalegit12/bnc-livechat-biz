package com.bnc.livechat.server.manager.biz.redpacket;

import com.bnc.livechat.red.packet.api.dto.RedPacketAfterTransferHandleReq;
import com.bnc.neith.basic.response.dto.ApiResponse;
import com.bnc.transaction.api.eum.TransactionStatusEnum;

/**
 * @author bingbing
 * @version 1.0
 * @Date 2022/2/23 11:13
 * @DESCRIPTION 红包转账后结果处理
 */
public interface RedPacketTransferResultProcessor {
    /**
     * 处理红包转账后流程
     * @param transferResp
     * @return
     */
    ApiResponse<Void> handleResult(RedPacketAfterTransferHandleReq transferResp);

    /**
     * 当前处理的状态
     * @return
     */
    TransactionStatusEnum getStatus();
}
