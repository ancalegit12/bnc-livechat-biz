package com.bnc.livechat.server.manager.biz.redpacket;

import com.akulaku.platform.components.base.util.domain.ALResponse;
import com.akulaku.platform.components.mq.annotations.AlMQProducer;
import com.akulaku.platform.components.mq.common.producer.AlMessageProducer;
import com.akulaku.platform.components.mq.common.producer.MQSMessage;
import com.akulaku.platform.components.mq.constants.MQType;
import com.akulaku.platform.components.serviceframework.client.annotations.ALClient;
import com.bnc.livechat.api.constant.MqConstant;
import com.bnc.livechat.api.dto.message.SendRedPacketMessage;
import com.bnc.livechat.red.packet.api.constant.MessageSendStatusEnum;
import com.bnc.livechat.red.packet.api.constant.RedisKeys;
import com.bnc.livechat.red.packet.api.dto.RedPacketAfterTransferHandleReq;
import com.bnc.livechat.red.packet.api.exception.RedPacketErrorCode;
import com.bnc.livechat.red.packet.api.service.RedPacketService;
import com.bnc.livechat.server.dto.red.packet.RedPacketMsgReq;
import com.bnc.livechat.server.manager.InstantMessageManager;
import com.bnc.neith.basic.response.dto.ApiResponse;
import com.bnc.neith.cache.redis.RedisManager;
import com.bnc.transaction.api.eum.TransactionStatusEnum;
import com.byb.api.constant.FieldConstants;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;

/**
 * @author bingbing
 * @version 1.0
 * @Date 2022/2/23 11:16
 * @DESCRIPTION 红包转账成功处理
 */
@Service
public class RedPacketTransferSuccessProcessor implements RedPacketTransferResultProcessor{

    private static final org.slf4j.Logger LOGGER = org.slf4j.LoggerFactory.getLogger(RedPacketTransferSuccessProcessor.class);
    @ALClient(timeout = FieldConstants.RPC_TIME_OUT)
    private RedPacketService redPacketService;
    @Resource
    private RedPacketTransferProcessingProcessor redPacketTransferProcessingProcessor;
    @Resource
    private InstantMessageManager instantMessageManager;
    @Resource
    private RedisManager redisManager;

    @Override
    public ApiResponse<Void> handleResult(RedPacketAfterTransferHandleReq req) {
        ALResponse<Void> handleResp = redPacketService.handleRedPacketSuccBiz(req);
        if(!handleResp.resultIsSuccess()){
            LOGGER.error("handleRedPacketSuccBiz fail , req = {}", req);

            // 退款处理
            redPacketTransferProcessingProcessor.handleResult(req);
            return ApiResponse.error(RedPacketErrorCode.TRANSFER_PROCESSING_ERROR);
        }

        // 发送红包消息
        RedPacketMsgReq msgReq = new RedPacketMsgReq();
        msgReq.setPacketId(req.getPacketId());
        msgReq.setUid(req.getSenderUid());
        msgReq.setBlessing(req.getBlessing());
        msgReq.setAcceptedUid(req.getAcceptedUid());
        msgReq.setExpiredTime(req.getExpiredTime());
        msgReq.setCoverId(req.getCoverId());
        Integer sendMsgResp = instantMessageManager.sendRedPacketMessage(msgReq);

        // 明确失败退款处理
        if(MessageSendStatusEnum.FAILED.getValue().equals(sendMsgResp)){
            LOGGER.error("sendRedPacketMessage fail , req = {}", req);

            // 防止状态不可信，删除缓存
            redisManager.delete(RedisKeys.RED_PACKET_STATUS, req.getPacketId());
            redisManager.delete(RedisKeys.RED_PACKET_DETAIL_SET, req.getPacketId());
            redPacketTransferProcessingProcessor.handleResult(req);
            return ApiResponse.error(RedPacketErrorCode.TRANSFER_PROCESSING_ERROR);
        }
        return ApiResponse.succ();
    }

    @Override
    public TransactionStatusEnum getStatus() {
        return TransactionStatusEnum.SUCCESS;
    }
}
