package com.bnc.livechat.server.controller;

import com.bnc.livechat.red.packet.api.constant.OpenPacketSourceEnum;
import com.bnc.livechat.red.packet.api.constant.RedPacketConstants;
import com.bnc.livechat.red.packet.api.constant.RedPacketTypeEnum;
import com.bnc.livechat.red.packet.api.core.angpao.PacketIdUtil;
import com.bnc.livechat.red.packet.api.dto.*;
import com.bnc.livechat.red.packet.api.exception.RedPacketErrorCode;
import com.bnc.livechat.server.dto.red.packet.*;
import com.bnc.livechat.server.manager.RedPacketManager;
import com.bnc.neith.basic.request.dto.RequestWrap;
import com.bnc.neith.basic.response.dto.ApiResponse;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.Objects;

@RestController
public class RedPacketController {

    private static final Logger LOGGER = LoggerFactory.getLogger(RedPacketController.class);

    /**
     * 红包封面ID
     */
    @Value("${red.packet.default.cover.id:1}")
    private String DEFAULT_COVER_ID = "1";

    @Resource
    private RedPacketManager redPacketManager;

    /**
     * @description: 01-获取群红包配置
     */
    @PostMapping("/private/red/packet/config")
    public ApiResponse<RedPacketConfigResp> getGroupRedPacketConfig(@RequestBody RedPacketConfigReq req) {
        req.setUid(RequestWrap.getUid());

        if (RedPacketTypeEnum.SINGLE.getValue().equals(req.getPacketType())) {
            return redPacketManager.getSingleRedPacketConfig(req);
        }

        if (RedPacketTypeEnum.GROUP.getValue().equals(req.getPacketType())) {
            return redPacketManager.getGroupRedPacketConfig(req);
        }

        return ApiResponse.succ();
    }

    /**
     * @description: 02-发群红包
     */
    @PostMapping("/private/red/packet/delivery")
    public ApiResponse<Void> deliveryRedPacket(@Validated @RequestBody GroupRedPacketDeliveryReq req) {
        // 原有接口做兼容处理
        GroupRedPacketDeliveryV2Req v2Req = new GroupRedPacketDeliveryV2Req();
        v2Req.setContactType(RedPacketConstants.RED_PACKET_CONTACT_GROUP);
        req.setPacketType(RedPacketConstants.RED_PACKET_TYPE_GROUP);
        BeanUtils.copyProperties(req, v2Req);

        ApiResponse<RedPacketDeliveryResp> response = redPacketManager.deliveryRedPacketV2(RequestWrap.getUid(), v2Req);
        if (response.isSuccess() && null != response.getData()) {
            return ApiResponse.succ();
        }
        return ApiResponse.error(response.getErrCode());
    }

    /**
     * @description: 发群红包，支持分享功能
     */
    @PostMapping("/private/red/packet/delivery/v2")
    public ApiResponse<RedPacketDeliveryResp> deliveryRedPacketV2(@Validated @RequestBody GroupRedPacketDeliveryV2Req req) {
        // 默认参数处理
        // 红包类型设置为斋月红包
        req.setPacketType(RedPacketConstants.RED_PACKET_TYPE_GROUP);
        if(StringUtils.isBlank(req.getCoverId())) {
            // 设置默认的红包封面ID
            req.setCoverId(DEFAULT_COVER_ID);
        }

        ApiResponse<RedPacketDeliveryResp> response;
        if (RedPacketConstants.RED_PACKET_CONTACT_MULTI_MEMBERS.equals(req.getContactType())) {
            // 多人建群+发斋月红包
            response = redPacketManager.createGroupAndDeliveryRedPacket(RequestWrap.getUid(), req);
        } else {
            // 分享到whatsapp或群聊时
            response = redPacketManager.deliveryRedPacketV2(RequestWrap.getUid(), req);
        }

        return response;
    }

    /**
     * @description: 14-发斋月红包
     */
    @PostMapping("/private/red/packet/bonus/delivery")
    public ApiResponse<BonusRedPacketDeliveryResp> deliveryRedPacketBonus(@Validated @RequestBody BonusRedPacketDeliveryReq req) {
        // 默认参数处理
        // 红包类型设置为斋月红包
        req.setPacketType(RedPacketConstants.RED_PACKET_TYPE_RAMADAN);
        if(StringUtils.isBlank(req.getCoverId())) {
            // 设置默认的红包封面ID
            req.setCoverId(DEFAULT_COVER_ID);
        }

        ApiResponse<BonusRedPacketDeliveryResp> response;
        if (RedPacketConstants.RED_PACKET_CONTACT_MULTI_MEMBERS.equals(req.getContactType())) {
            // 多人建群+发斋月红包
            response = redPacketManager.createGroupAndDeliveryRedPacketBonus(RequestWrap.getUid(), req);
        } else {
            // 发送到whatsapp、群聊
            response = redPacketManager.deliveryBonusRedPacket(RequestWrap.getUid(), req);
        }

        return response;
    }

	/**
     * 查看红包状态
	 * @description: 03-抢红包
	 */
	@PostMapping(value = {"/private/red/packet/grab", "/private/half-login/red/packet/grab"})
	public ApiResponse<RedPacketStatusQueryResp> getRedPacketStatus4Grab(@Validated @RequestBody RedPacketStatusQueryReq statusQueryReq) {
		statusQueryReq.setUid(RequestWrap.getUid());
		return redPacketManager.getRedPacketStatus4Grab(statusQueryReq);
	}

	/**
	 * @description: 04-拆红包
	 */
	@PostMapping(value = {"/private/red/packet/open", "/private/half-login/red/packet/open"})
	public ApiResponse<?> openRedPacket(@Validated @RequestBody RedPacketBasicReq req) {
		req.setUid(RequestWrap.getUid());
        req.setSource(OpenPacketSourceEnum.INTERNAL.getValue());
        return redPacketManager.openRedPacket(req);
	}

	/**
	 * @description: 05-查询拆红包结果
	 */
	@PostMapping(value = {"/private/red/packet/open/result", "/private/half-login/red/packet/open/result"})
	public ApiResponse<RedPacketResultResp> getRedPacketOpeningResult(@Validated @RequestBody RedPacketBasicReq req) {
		req.setUid(RequestWrap.getUid());
		return redPacketManager.getRedPacketOpeningResult(req);
	}

	/**
	 * @description: 06-查看红包领取详情（头信息）
	 */
	@PostMapping(value = {"/private/red/packet/details", "/private/half-login/red/packet/details"})
	public ApiResponse<RedPacketInfoQueryResp> getRedPacketInfo(@Validated @RequestBody RedPacketInfoQueryReq redPacketReq) {
		redPacketReq.setUid(RequestWrap.getUid());
		return redPacketManager.getRedPacketInfo(redPacketReq);
	}

	/**
	 * @description: 07-红包领取明细列表
	 */
	@PostMapping(value = {"/private/red/packet/accepted/details", "/private/half-login/red/packet/accepted/details"})
	public ApiResponse<RedPacketDetailQueryResp> getRedPacketDetailList(@Validated @RequestBody RedPacketDetailQueryReq redPacketReq) {
		return redPacketManager.getRedPacketDetailList(redPacketReq);
	}


	/**
	 * @description: 08-收到的红包统计
	 */
	@PostMapping(value = {"/private/red/packet/accepted/overview", "/private/half-login/red/packet/accepted/overview"})
	public ApiResponse<ReceivedStatisticsQueryResp> getReceivedStatistics(@Validated @RequestBody ReceivedStatisticsQueryReq req) {
		req.setUid(RequestWrap.getUid());
		return redPacketManager.getReceivedStatistics(req);
	}

	/**
	 * @description: 09-收到的红包列表
	 */
	@PostMapping( value = {"/private/red/packet/accepted/list", "/private/half-login/red/packet/accepted/list"})
	public ApiResponse<RedPacketReceivedQueryResp> getRedPacketReceivedList(@Validated @RequestBody RedPacketReceivedQueryReq req) {
		req.setUid(RequestWrap.getUid());
		return redPacketManager.getRedPacketReceivedList(req);
	}

	/**
	 * @description: 10-发出的红包统计
	 */
	@PostMapping(value = {"/private/red/packet/delivered/overview", "/private/half-login/red/packet/delivered/overview"})
	public ApiResponse<SendOutStatisticsQueryResp> getSendOutStatistics(@Validated @RequestBody SendOutStatisticsQueryReq req) {
		req.setUid(RequestWrap.getUid());
		return redPacketManager.getSendOutStatistics(req);
	}

	/**
	 * @description: 11-发出的红包列表
	 */
	@PostMapping(value = {"/private/red/packet/delivered/list", "/private/half-login/red/packet/delivered/list"})
	public ApiResponse<SendOutRedPacketListQueryResp> getSendOutStatistics(@Validated @RequestBody SendOutRedPacketListQueryReq req) {
		req.setUid(RequestWrap.getUid());
		return redPacketManager.getSendOutRedPacketList(req);
	}

    /**
     * @description: 12-发单聊红包
     * 因安全组建议，不再使用acceptUid
     */
    @Deprecated
    @PostMapping("/private/red/packet/single/delivery")
    public ApiResponse<Void> deliverySingleRedPacket(@Validated @RequestBody SingleRedPacketDeliveryReq req) {
        req.setSenderUid(RequestWrap.getUid());
        return redPacketManager.deliverySingleRedPacket(req);
    }

    /**
     * @description: 12-发单聊红包V2
     * 因安全组建议，参数中使用acceptBncAccount替换acceptUid
     */
    @PostMapping("/private/red/packet/single/delivery/v2")
    public ApiResponse<Void> deliverySingleRedPacketV2(@Validated @RequestBody SingleRedPacketDeliveryV2Req req) {
        req.setSenderUid(RequestWrap.getUid());
        return redPacketManager.deliverySingleRedPacketV2(req);
    }

    /**
     * @description: 13-拆单聊红包
     */
	@PostMapping(value = {"/private/red/packet/single/open", "/private/half-login/red/packet/single/open"})
    public ApiResponse<?> openSingleRedPacket(@Validated @RequestBody RedPacketBasicReq req) {
        req.setUid(RequestWrap.getUid());
        req.setSource(OpenPacketSourceEnum.INTERNAL.getValue());
        return redPacketManager.openSingleRedPacket(req);
    }

    /**
     * @description: 15-查询即将过期红包和奖励金
     */
    @PostMapping(value = {"/private/red/packet/accepted/expire", "/private/half-login/red/packet/accepted/expire"})
    public ApiResponse<ToBeExpireRedPacketQueryResp> searchToBeExpireRedPacket(@Validated @RequestBody ToBeExpireRedPacketQueryReq req) {
        req.setUid(RequestWrap.getUid());
        return redPacketManager.searchToBeExpireRedPacket(req);
    }

    /**
     * @description: 站外抢红包
     */
    @PostMapping(value = {"/private/external/red/packet/grab", "/private/half-login/external/red/packet/grab"})
    public ApiResponse<RedPacketStatusQueryResp> getExternalRedPacketStatus4Grab(@Validated @RequestBody ExternalRedPacketBasicReq originReq) {
        Long packetId = parsePacketId(originReq.getExternalPacketId());
        if (Objects.isNull(packetId)) {
            LOGGER.error("站外红包id不合法，externalPacketId={}", originReq.getExternalPacketId());
            return ApiResponse.error(RedPacketErrorCode.INVALID_PACKET);
        }

        RedPacketStatusQueryReq statusQueryReq = new RedPacketStatusQueryReq();
        statusQueryReq.setUid(RequestWrap.getUid());
        statusQueryReq.setPacketId(packetId);
        return this.getRedPacketStatus4Grab(statusQueryReq);
    }


    /**
     * @description: 站外拆红包
     */
    @PostMapping(value = {"/private/external/red/packet/open", "/private/half-login/external/red/packet/open"})
    public ApiResponse<?> openExternalRedPacket(@Validated @RequestBody ExternalRedPacketBasicReq originReq) {
        Long packetId = parsePacketId(originReq.getExternalPacketId());
        if (Objects.isNull(packetId)) {
            LOGGER.error("站外红包id不合法，externalPacketId={}", originReq.getExternalPacketId());
            return ApiResponse.error(RedPacketErrorCode.INVALID_PACKET);
        }

        RedPacketBasicReq req = new RedPacketBasicReq();
        req.setPacketId(packetId);
        req.setUid(RequestWrap.getUid());
        req.setSource(OpenPacketSourceEnum.EXTERNAL.getValue());
        return redPacketManager.openRedPacket(req);
    }

    /**
     * @description: 查询站外拆红包结果
     */
    @PostMapping(value = {"/private/external/red/packet/open/result", "/private/half-login/external/red/packet/open/result"})
    public ApiResponse<RedPacketResultResp> getExternalRedPacketOpeningResult(@Validated @RequestBody ExternalRedPacketBasicReq originReq) {
        Long packetId = parsePacketId(originReq.getExternalPacketId());
        if (Objects.isNull(packetId)) {
            LOGGER.error("站外红包id不合法，externalPacketId={}", originReq.getExternalPacketId());
            return ApiResponse.error(RedPacketErrorCode.INVALID_PACKET);
        }

        RedPacketBasicReq req = new RedPacketBasicReq();
        req.setUid(RequestWrap.getUid());
        req.setPacketId(packetId);
        return this.getRedPacketOpeningResult(req);
    }


	/**
	 * @description: 查看站外红包领取详情（头信息）
	 */
    @PostMapping(value = {"/private/external/red/packet/details", "/private/half-login/external/red/packet/details"})
	public ApiResponse<RedPacketInfoQueryResp> getExternalRedPacketInfo(@Validated @RequestBody ExternalRedPacketBasicReq originReq) {
		Long packetId = parsePacketId(originReq.getExternalPacketId());
		if (Objects.isNull(packetId)) {
			LOGGER.error("站外红包id不合法，externalPacketId={}", originReq.getExternalPacketId());
			return ApiResponse.error(RedPacketErrorCode.INVALID_PACKET);
		}

		RedPacketInfoQueryReq req = new RedPacketInfoQueryReq();
		req.setPacketId(packetId);
		req.setUid(RequestWrap.getUid());
		return this.getRedPacketInfo(req);
	}

	/**
	 * @description: 查看站外红包领取明细列表
	 */
    @PostMapping(value = {"/private/external/red/packet/accepted/details", "/private/half-login/external/red/packet/accepted/details"})
	public ApiResponse<RedPacketDetailQueryResp> getExternalRedPacketDetailList(@Validated @RequestBody ExternalRedPacketDetailReq originReq) {

		Long packetId = parsePacketId(originReq.getExternalPacketId());
		if (Objects.isNull(packetId)) {
			LOGGER.error("站外红包id不合法，externalPacketId={}", originReq.getExternalPacketId());
			return ApiResponse.error(RedPacketErrorCode.INVALID_PACKET);
		}

		RedPacketDetailQueryReq detailQueryReq = new RedPacketDetailQueryReq();
		detailQueryReq.setPacketId(packetId);
		detailQueryReq.setCurrentPage(originReq.getCurrentPage());
		detailQueryReq.setPageSize(originReq.getPageSize());

		return this.getRedPacketDetailList(detailQueryReq);
	}

    /**
     * @description: 查询领取时间内是否领完
     */
    @PostMapping(value = {"/private/red/packet/accepted/isfinished", "/private/half-login/red/packet/accepted/isfinished"})
    public ApiResponse<RedPacketFinishedQueryResp> getNotFinishRedPacket(@RequestBody RedPacketFinishedQueryReq req) {
        req.setUid(RequestWrap.getUid());
        return redPacketManager.getNotFinishRedPacket(req);
    }

    /**
     * @description: 查询站外红包详情
     */
    @PostMapping("/public/external/red/packet/detail")
    public ApiResponse<ExternalRedPacketDetailResp> getExternalRedPacketDetailList(@Validated @RequestBody ExternalRedPacketBasicReq originReq) {

        Long packetId = parsePacketId(originReq.getExternalPacketId());
        if (Objects.isNull(packetId)) {
            LOGGER.error("站外红包id不合法，externalPacketId={}", originReq.getExternalPacketId());
            return ApiResponse.error(RedPacketErrorCode.INVALID_PACKET);
        }

        return redPacketManager.getRedPacketDetail(packetId);
    }


    /**
     * @description: 16-发出的红包列表(活动-群红包)
     */
    @PostMapping(value = {"/private/red/packet/delivered/group/list", "/private/half-login/red/packet/delivered/group/list"})
    public ApiResponse<RedPacketSendOutList4ActivityWebResp> getRedPacketSendOutList4ActivityWebResp(@RequestBody RedPacketSendOutList4ActivityWebReq req) {
        req.setUid(RequestWrap.getUid());
        return redPacketManager.getRedPacketSendOutList4ActivityWebResp(req);
    }

    /**
     * @description: 17-收到的红包列表(活动-群红包)
     */
    @PostMapping(value = {"/private/red/packet/accepted/activity/list", "/private/half-login/red/packet/accepted/activity/list"})
    public ApiResponse<RedPacketReceivedQueryResp> getRedPacketAcceptedList4ActivityWebResp(@RequestBody RedPacketReceivedQueryReq req) {
        req.setUid(RequestWrap.getUid());
        return redPacketManager.getRedPacketAcceptedList4ActivityWebResp(req);
    }

    /**
     * @description: 18-查询加密红包简单信息
     */
    @PostMapping(value = {"/private/red/packet/simple/info4external", "/private/half-login/red/packet/simple/info4external"})
    public ApiResponse<RedPacketSimpleQueryResp> getRedPacketAcceptedList4ActivityWebResp(@RequestBody RedPacketSimpleQueryReq req) {
        RedPacketInfoQueryReq packetInfoQueryReq = new RedPacketInfoQueryReq();
        packetInfoQueryReq.setPacketId(parsePacketId(req.getExternalPacketId()));
        packetInfoQueryReq.setUid(RequestWrap.getUid());
        ApiResponse<RedPacketInfoQueryResp> queryRespApiResponse = redPacketManager.getRedPacketInfo(packetInfoQueryReq);
        RedPacketSimpleQueryResp resp = new RedPacketSimpleQueryResp();
        if(queryRespApiResponse.isSuccess()){
            resp.setPacketExpiredTime(queryRespApiResponse.getData().getPacketExpiredTime());
            resp.setRemainQty(queryRespApiResponse.getData().getNumber() - queryRespApiResponse.getData().getAccepted());
        }
        return ApiResponse.succ(resp);
    }


    private Long parsePacketId(String externalPacketId) {
        try {
            return PacketIdUtil.decryptPacketId(externalPacketId);
        } catch (Exception e) {
            return null;
        }
    }
}
