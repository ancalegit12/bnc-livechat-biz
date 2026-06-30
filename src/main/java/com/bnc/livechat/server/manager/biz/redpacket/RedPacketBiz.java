package com.bnc.livechat.server.manager.biz.redpacket;

import com.akulaku.platform.components.base.util.domain.ALResponse;
import com.akulaku.platform.components.serviceframework.client.annotations.ALClient;
import com.bnc.account.api.dto.AccountInfoResp;
import com.bnc.account.api.service.CurrentProductService;
import com.bnc.livechat.api.dto.FriendBlockReq;
import com.bnc.livechat.api.dto.FriendBlockStatusResp;
import com.bnc.livechat.api.eum.FriendBlockStatusEnum;
import com.bnc.livechat.api.exception.ErrorCode;
import com.bnc.livechat.red.packet.api.dto.GroupRedPacketConfig;
import com.bnc.livechat.red.packet.api.dto.RedPacketReq;
import com.bnc.livechat.red.packet.api.dto.RedPacketResp;
import com.bnc.livechat.red.packet.api.dto.SingleRedPacketDeliveryReq;
import com.bnc.livechat.red.packet.api.exception.RedPacketErrorCode;
import com.bnc.livechat.red.packet.api.service.RedPacketConfigService;
import com.bnc.livechat.red.packet.api.service.RedPacketService;
import com.bnc.livechat.server.manager.FriendManager;
import com.bnc.neith.basic.response.dto.ApiResponse;
import com.bnc.usercenter.api.dto.user.VerifyPinReq;
import com.bnc.usercenter.api.service.UserService;
import com.byb.api.constant.FieldConstants;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.Objects;

/**
 * @author bingbing
 * @version 1.0
 * @Date 2022/2/22 16:07
 * @DESCRIPTION TODO
 */
@Service
public class RedPacketBiz {
    private static final org.slf4j.Logger LOGGER = org.slf4j.LoggerFactory.getLogger(RedPacketBiz.class);


    @ALClient(timeout = FieldConstants.RPC_TIME_OUT)
    private RedPacketConfigService redPacketConfigService;

    @ALClient(timeout = FieldConstants.RPC_TIME_OUT)
    private CurrentProductService productService;

    @ALClient(timeout = FieldConstants.RPC_TIME_OUT)
    private UserService userCenterService;

    @ALClient(timeout = FieldConstants.RPC_TIME_OUT)
    private RedPacketService redPacketService;

    @Resource
    private FriendManager friendManager;

    /**
     * @param req      发送单聊红包请求
     * @param userInfo 发送人信息
     * @return
     */
    public ApiResponse<Void> deliverySinglePreCheck(SingleRedPacketDeliveryReq req, AccountInfoResp userInfo) {

        // 接/发不能是同一个人
        Long senderUid = req.getAcceptUid();
        Long acceptedUid = req.getSenderUid();
        if(Objects.equals(senderUid, acceptedUid)){
            LOGGER.error("sender uid not equals accepted uid");
            return ApiResponse.error(RedPacketErrorCode.SEND_ACCEPT_NOT_EQUALS);
        }

        // 封锁状态校验
        FriendBlockReq blockReq = new FriendBlockReq();
        blockReq.setUid(acceptedUid);
        blockReq.setFriendUid(senderUid);
        ApiResponse<FriendBlockStatusResp> friendBlockStatus = friendManager.getFriendBlockStatus(blockReq);
        if (!friendBlockStatus.isSuccess() || !Objects.equals(FriendBlockStatusEnum.UNBLOCK.getValue(), friendBlockStatus.getData().getBlockStatus())) {
            LOGGER.error("{} and {} friend status not unlock, status = {}", senderUid,
                    acceptedUid, friendBlockStatus.isSuccess() ? friendBlockStatus.getData().getBlockStatus() : "");
            return ApiResponse.error(RedPacketErrorCode.FRIENDS_NOT_UNLOCK);
        }

        // 红包服务是否可用校验
        if (!redPacketConfigService.isServiceAvailable().getData()) {
            LOGGER.error("RedPacket Service not available, req = {}", req);
            return ApiResponse.error(RedPacketErrorCode.SERVICE_UNAVAILABLE);
        }

        GroupRedPacketConfig packetConfig = redPacketConfigService.getGroupRedPacketConfig().getData();

        BigDecimal amount = req.getAmount();
        Long uid = acceptedUid;

        // 个人红包金额是否到达上限
        if (packetConfig.getSingleMinAmount() > amount.longValue()) {
            LOGGER.error("red packert amount not reach min value ,uid = {}, amount = {}", uid, amount);
            return ApiResponse.error(RedPacketErrorCode.PACKET_AMOUNT_LOWER_EXCEEDED, packetConfig.getMinimumFixAmount());
        }

        // 单聊红包金额上下限校验
        if (packetConfig.getSingleMaxAmount() < amount.longValue()) {
            LOGGER.error("red packert amount exceed max value ,uid = {}, amount = {}", uid, amount);
            return ApiResponse.error(RedPacketErrorCode.PACKET_AMOUNT_UPPER_EXCEEDED, packetConfig.getMaximumFixAmount());
        }

        // 个人红包金额累计是否到达上限
        if (redPacketConfigService.isDailyAmountExceeded(uid, amount.longValue()).getData()) {
            LOGGER.error("red packet daily amount exceed {}", uid);
            return ApiResponse.error(RedPacketErrorCode.DAILY_AMOUNT_EXCEEDED);
        }

        // 发送方cif校验
        if (null == userInfo || !userInfo.getHasCa()) {
            LOGGER.error("user not exist cif ,uid = {}", uid);
            return ApiResponse.error(ErrorCode.USER_NOT_OPEN_ACCOUNT);
        }

        // 发送方pin码校验
        VerifyPinReq pinReq = new VerifyPinReq();
        pinReq.setUid(uid);
        pinReq.setPin(req.getPin());
        pinReq.setEcifId(userInfo.getEcifId());
        ALResponse<Void> pinRes = userCenterService.comparePin(pinReq);
        if (!pinRes.resultIsSuccess()) {
            LOGGER.error("user {} enter invalid pin", uid);
            return ApiResponse.error(RedPacketErrorCode.USER_PIN_ERROR);
        }

        return ApiResponse.succ();
    }

    /**
     * @param req      发送红包请求
     * @param packetId 红包id
     * @param custName 发送方客户名
     * @return
     */
    public ApiResponse<RedPacketResp> saveRedPacketRecord(SingleRedPacketDeliveryReq req, Long packetId, String custName) {
        RedPacketReq redPacket = new RedPacketReq();
        redPacket.setPacketId(packetId);
        redPacket.setUid(req.getSenderUid());
        redPacket.setPacketType(1);
        redPacket.setPacketAllocateType(1);
        redPacket.setTotalAmount(req.getAmount());
        redPacket.setTotalQty(1);
        redPacket.setAwardAccount(req.getAwardAccount());
        redPacket.setAwardName(custName);
        redPacket.setBlessingWords(req.getBlessing());
        redPacket.setAcceptScope(req.getAcceptUid().toString());
        redPacket.setContactType(2);
        redPacket.setSingleSource(req.getSingleSource());
        redPacket.setCoverId(req.getCoverId());
        ALResponse<RedPacketResp> saveResp = redPacketService.saveRedPacketRecord4Single(redPacket);

        // 这里失败大概率是主键冲突
        if (!saveResp.resultIsSuccess()) {
            LOGGER.error("insert red packet info fail, packetId = {}, sender uid = {} ", packetId, req.getSenderUid());
            return ApiResponse.error(RedPacketErrorCode.PACKET_DB_UPDATE_ERROR);
        }
        return ApiResponse.succ(saveResp.getData());
    }
}

