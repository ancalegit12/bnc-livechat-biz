package com.bnc.livechat.server.manager;

import com.bnc.livechat.red.packet.api.dto.*;
import com.bnc.livechat.server.dto.red.packet.*;
import com.bnc.neith.basic.response.dto.ApiResponse;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.RequestBody;

/**
 * @author huangying1
 */
public interface RedPacketManager {

    /**
     * 获取群红包配置
     * @param req
     */
    ApiResponse<RedPacketConfigResp> getGroupRedPacketConfig(RedPacketConfigReq req);

    /**
     * 一对一红包配置
     * @param req
     */
    ApiResponse<RedPacketConfigResp> getSingleRedPacketConfig(RedPacketConfigReq req);

    /**
     * 红包发送接口
     * 增加红包分享功能后，已新增加相应接口，此接口废弃
     * @param uid
     * @param req 红包ID
     * @return
     */
    @Deprecated
    ApiResponse<Void> deliveryRedPacket(Long uid, GroupRedPacketDeliveryReq req);

    /**
     * 红包发送接口
     * 新版本接口支持分享功能
     * @param uid
     * @param req 红包ID
     * @return
     */
    ApiResponse<RedPacketDeliveryResp> deliveryRedPacketV2(Long uid, GroupRedPacketDeliveryV2Req req);

    /**
     * 斋月红包发送接口
     * @param uid
     * @param req
     * @return
     */
    ApiResponse<BonusRedPacketDeliveryResp> deliveryBonusRedPacket(Long uid, BonusRedPacketDeliveryReq req);

    /**
     * 斋月红包发送接口
     * @param uid
     * @param req
     * @return
     */
    ApiResponse<BonusRedPacketDeliveryResp> createGroupAndDeliveryRedPacketBonus(Long uid, BonusRedPacketDeliveryReq req);

    /**
     * 普通红包发送接口
     * @param uid
     * @param req
     * @return
     */
    ApiResponse<RedPacketDeliveryResp> createGroupAndDeliveryRedPacket(Long uid, GroupRedPacketDeliveryV2Req req);

    /**
     *  根据id查询红包信息
     * @param redPacketReq
     * @return
     */
    ApiResponse<RedPacketInfoQueryResp> getRedPacketInfo(RedPacketInfoQueryReq redPacketReq);

    /**
     *  根据红包id查询红包发放明细列表
     * @param detailQueryReq
     * @return
     */
    ApiResponse<RedPacketDetailQueryResp> getRedPacketDetailList(RedPacketDetailQueryReq detailQueryReq);

    /**
     * @description: 拆红包
     * @author: zouxy@akulaku.com
     * @date: 2022/1/17
     * @param req
     */
    ApiResponse<?> openRedPacket(RedPacketBasicReq req);

    /**
     * @description: 拆红包结果查询
     * @author: zouxy@akulaku.com
     * @date: 2022/1/17
     * @param req
     */
    ApiResponse<RedPacketResultResp> getRedPacketOpeningResult(RedPacketBasicReq req);

    /**
     *
     * @param statusQueryReq
     * @return
     */
    ApiResponse<RedPacketStatusQueryResp> getRedPacketStatus4Grab(RedPacketStatusQueryReq statusQueryReq);

    /**
     * 查询用户收到的红包统计
     * @param req
     * @return
     */
    ApiResponse<ReceivedStatisticsQueryResp> getReceivedStatistics(ReceivedStatisticsQueryReq req);

    /**
     * 查询用户收到的红包列表
     * @param req
     * @return
     */
    ApiResponse<RedPacketReceivedQueryResp> getRedPacketReceivedList(RedPacketReceivedQueryReq req);

    /**
     * 查询用户发出的红包统计
     * @param req
     * @return
     */
    ApiResponse<SendOutStatisticsQueryResp> getSendOutStatistics(SendOutStatisticsQueryReq req);

    /**
     * 查询用户发出的红包列表
     * @param req
     * @return
     */
    ApiResponse<SendOutRedPacketListQueryResp> getSendOutRedPacketList(SendOutRedPacketListQueryReq req);

    /**
     * 发送单聊红包
     * @param req
     * @return
     */
    ApiResponse<Void> deliverySingleRedPacket(SingleRedPacketDeliveryReq req);

    /**
     * 发送单聊红包
     * 新版本接口
     * @param req
     * @return
     */
    ApiResponse<Void> deliverySingleRedPacketV2(SingleRedPacketDeliveryV2Req req);

    /**
     * 拆单聊红包
     * @param req
     * @return
     */
    ApiResponse<?> openSingleRedPacket(RedPacketBasicReq req);

    /**
     * 查询即将过期的红包金额
     * @param req
     * @return
     */
    ApiResponse<ToBeExpireRedPacketQueryResp> searchToBeExpireRedPacket(@Validated @RequestBody ToBeExpireRedPacketQueryReq req);

    /**
     * 查询红包是否被领完
     * @param req
     * @return
     */
    ApiResponse<RedPacketFinishedQueryResp> getNotFinishRedPacket(RedPacketFinishedQueryReq req);

    ApiResponse<ExternalRedPacketDetailResp> getRedPacketDetail(Long packetId);

    /**
     * @description: 发出的红包列表(活动-群红包)
     */
    ApiResponse<RedPacketSendOutList4ActivityWebResp> getRedPacketSendOutList4ActivityWebResp(RedPacketSendOutList4ActivityWebReq req);

    /**
     * 收到的红包列表(活动-群红包)
     * @param req
     * @return
     */
    ApiResponse<RedPacketReceivedQueryResp> getRedPacketAcceptedList4ActivityWebResp(RedPacketReceivedQueryReq req);
}
