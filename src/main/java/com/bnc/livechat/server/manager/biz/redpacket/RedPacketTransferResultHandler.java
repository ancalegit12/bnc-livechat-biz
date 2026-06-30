package com.bnc.livechat.server.manager.biz.redpacket;

import com.akulaku.platform.components.base.util.domain.ALResponse;
import com.bnc.livechat.red.packet.api.dto.RedPacketAfterTransferHandleReq;
import com.bnc.livechat.red.packet.api.dto.RedPacketResp;
import com.bnc.livechat.red.packet.api.dto.SingleRedPacketDeliveryReq;
import com.bnc.livechat.red.packet.api.exception.RedPacketErrorCode;
import com.bnc.livechat.server.util.DateTimeUtil;
import com.bnc.neith.basic.response.dto.ApiResponse;
import com.bnc.transaction.api.dto.transfer.OpenTransferResp;
import com.bnc.transaction.api.eum.TransactionStatusEnum;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.BeansException;
import org.springframework.context.ApplicationContext;
import org.springframework.context.ApplicationContextAware;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.Map;
import java.util.Objects;

/**
 * @author bingbing
 * @version 1.0
 * @Date 2022/2/23 11:57
 * @DESCRIPTION 红包转账结果处理
 */
@Component
public class RedPacketTransferResultHandler implements ApplicationContextAware {
    private static final Logger LOGGER = LoggerFactory.getLogger(RedPacketTransferResultHandler.class);
    private static Map<String, RedPacketTransferResultProcessor> instances;

    @Resource
    private RedPacketTransferUnknownProcessor unknownProcessor;

    /**
     * 转账安全拦截错误码
     */
    private static final String TRANSFER_DENY_CODE = "5601";

    public ApiResponse<Void> handleRedPacketTransferResult(ALResponse<OpenTransferResp> transferResp, SingleRedPacketDeliveryReq deliveryReq, RedPacketResp redPacketInfo) {
        if (Objects.isNull(transferResp) || Objects.isNull(transferResp.getData())
                || Objects.isNull(transferResp.getData().getTransferStatus())) {

            // 结果未知
            LOGGER.error("red packet transfer result is empty, resp = {}, req = {}", transferResp, deliveryReq);
            RedPacketAfterTransferHandleReq transferHandleReq = new RedPacketAfterTransferHandleReq();
            transferHandleReq.setPacketId(redPacketInfo.getPacketId());

            unknownProcessor.handleResult(transferHandleReq);

            if(Objects.nonNull(transferResp) && TRANSFER_DENY_CODE.equals(transferResp.getCode())) {
                // 识别5601特殊的错误码
                LOGGER.error("red packet {} transfer deny", redPacketInfo.getPacketId());
                return ApiResponse.error(TRANSFER_DENY_CODE);
            }
            return ApiResponse.error(RedPacketErrorCode.TRANSFER_PROCESSING_ERROR);
        }
        for (Map.Entry<String, RedPacketTransferResultProcessor> entry : instances.entrySet()) {
            TransactionStatusEnum handleStatus = entry.getValue().getStatus();
            if(!Objects.isNull(handleStatus) && Objects.equals(transferResp.getData().getTransferStatus(), handleStatus.getValue())){
                return entry.getValue().handleResult(buildReq(transferResp, deliveryReq, redPacketInfo));
            }

        }

        // 状态未知
        LOGGER.error("red packet transfer result is unknown, resp = {}, req = {}", transferResp, deliveryReq);
        RedPacketAfterTransferHandleReq transferHandleReq = new RedPacketAfterTransferHandleReq();
        transferHandleReq.setPacketId(redPacketInfo.getPacketId());
        unknownProcessor.handleResult(transferHandleReq);
        return ApiResponse.error(RedPacketErrorCode.TRANSFER_PROCESSING_ERROR);
    }

    @Override
    public void setApplicationContext(ApplicationContext applicationContext) throws BeansException {
        instances = applicationContext.getBeansOfType(RedPacketTransferResultProcessor.class);
    }

    private RedPacketAfterTransferHandleReq buildReq(ALResponse<OpenTransferResp> transferResp, SingleRedPacketDeliveryReq deliveryReq, RedPacketResp redPacketInfo){
        RedPacketAfterTransferHandleReq req = new RedPacketAfterTransferHandleReq();
        req.setPacketId(redPacketInfo.getPacketId());
        req.setSenderUid(deliveryReq.getSenderUid());
        req.setAcceptedUid(deliveryReq.getAcceptUid());
        req.setTransferPacketId(transferResp.getData().getTraxId());
        req.setAmount(deliveryReq.getAmount().longValue());
        req.setTransferTime(DateTimeUtil.timestampToLocalDateTime(transferResp.getData().getTransactionSuccessTime()));
        // req.setNewStatus();
        req.setCode(transferResp.getCode());
        req.setMessage(transferResp.getMessage());
        req.setBlessing(deliveryReq.getBlessing());
        req.setExpiredTime(redPacketInfo.getPacketExpiredTime());
        req.setCoverId(deliveryReq.getCoverId());
        return req;
    }
}
