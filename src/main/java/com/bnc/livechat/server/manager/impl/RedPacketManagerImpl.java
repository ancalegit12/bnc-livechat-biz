package com.bnc.livechat.server.manager.impl;

import com.akulaku.platform.components.base.util.domain.ALResponse;
import com.akulaku.platform.components.mq.annotations.AlMQProducer;
import com.akulaku.platform.components.mq.common.producer.AlMessageProducer;
import com.akulaku.platform.components.mq.common.producer.MQSMessage;
import com.akulaku.platform.components.mq.constants.MQType;
import com.akulaku.platform.components.serviceframework.client.annotations.ALClient;
import com.alibaba.fastjson.JSONObject;
import com.bnc.account.api.dto.AccountInfoResp;
import com.bnc.account.api.service.CurrentProductService;
import com.bnc.activity.api.dto.activity.lottery.req.LotteryTemplateQuery;
import com.bnc.activity.api.dto.activity.lottery.req.LotteryUserMatchQuery;
import com.bnc.activity.api.dto.activity.lottery.resp.LotteryTemplateConfigResp;
import com.bnc.activity.api.dto.activity.lottery.resp.LotteryUserMatchResp;
import com.bnc.activity.api.dto.user.UserBonusQuery;
import com.bnc.activity.api.dto.user.UserBonusResp;
import com.bnc.activity.api.dto.user.UserBonusUpdateReq;
import com.bnc.activity.api.eum.ActivityIdEnum;
import com.bnc.activity.api.eum.ActivityMatchSceneEnum;
import com.bnc.activity.api.eum.BonusStatusEnum;
import com.bnc.activity.api.eum.UserJoinMatchEnum;
import com.bnc.activity.api.service.activity.lottery.LotteryQueryService;
import com.bnc.activity.api.service.activity.lottery.LotteryUserQueryService;
import com.bnc.activity.api.service.bonus.UserBonusService;
import com.bnc.es.api.search.*;
import com.bnc.livechat.api.dto.group.basic.GroupBaseRequest;
import com.bnc.livechat.api.dto.message.SendRedPacketMessage;
import com.bnc.livechat.api.service.redpacket.RedPacketImService;
import com.bnc.es.api.service.es.EsRedPacketService;
import com.bnc.livechat.api.constant.MqConstant;
import com.bnc.livechat.api.dto.TransferBasicData;
import com.bnc.livechat.api.dto.UserProfileResp;
import com.bnc.livechat.api.dto.group.*;
import com.bnc.livechat.api.dto.message.RedPacketShareMsgReq;
import com.bnc.livechat.api.exception.ErrorCode;
import com.bnc.livechat.api.service.ImGroupService;
import com.bnc.livechat.api.service.ImUserService;
import com.bnc.livechat.api.service.TransferMessageService;
import com.bnc.livechat.red.packet.api.constant.*;
import com.bnc.livechat.red.packet.api.core.IdFactory;
import com.bnc.livechat.red.packet.api.core.angpao.PacketIdUtil;
import com.bnc.livechat.red.packet.api.dto.*;
import com.bnc.livechat.red.packet.api.exception.RedPacketErrorCode;
import com.bnc.livechat.red.packet.api.mq.OpenRedPacketMessage;
import com.bnc.livechat.red.packet.api.service.RedPacketConfigService;
import com.bnc.livechat.red.packet.api.service.RedPacketService;
import com.bnc.livechat.server.constant.LuaScripts;
import com.bnc.livechat.server.dto.red.packet.*;
import com.bnc.livechat.server.manager.*;
import com.bnc.livechat.server.manager.biz.redpacket.RedPacketBiz;
import com.bnc.livechat.server.manager.biz.redpacket.RedPacketTransferResultHandler;
import com.bnc.livechat.server.mq.producer.OpenRedPacketMessageSender;
import com.bnc.livechat.server.util.DateTimeUtil;
import com.bnc.neith.basic.request.dto.RequestWrap;
import com.bnc.neith.basic.response.dto.ApiResponse;
import com.bnc.neith.basic.utils.JsonUtil;
import com.bnc.neith.cache.redis.RedisManager;
import com.bnc.neith.cache.redis.util.RedisLockUtil;
import com.bnc.transaction.api.dto.ramadan.RamadanRedPacketSendReqDto;
import com.bnc.transaction.api.dto.ramadan.RamadanRedPkgSendResDto;
import com.bnc.transaction.api.dto.transfer.OpenTransferReq;
import com.bnc.transaction.api.dto.transfer.OpenTransferResp;
import com.bnc.transaction.api.eum.TransferTraxIdSourceEnum;
import com.bnc.transaction.api.service.ramadan.RamadanRedPacketService;
import com.bnc.transaction.api.service.transfer.OpenTransferService;
import com.bnc.usercenter.api.dto.user.VerifyPinReq;
import com.bnc.usercenter.api.service.UserService;
import com.byb.api.constant.FieldConstants;
import com.byb.api.eum.TransactionStatusEnum;
import com.google.common.base.Preconditions;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.MessageFormat;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Collectors;


/**
 * @author huangying1
 */
@Service
public class RedPacketManagerImpl implements RedPacketManager {

    private static final org.slf4j.Logger LOGGER = org.slf4j.LoggerFactory.getLogger(RedPacketManagerImpl.class);

    // 23h
    @Value("${query.es.cache-forward-expire-section}")
    private Long CACHE_FORWARD_EXPIRE_SECTION = 82800000L;

    // 24h
    @Value("${query.es.cache-expire-section}")
    private Long CACHE_EXPIRE_SECTION = 86400000L;

    // 5d
    @Value("${query.es.history-section}")
    private Long HISTORY_SECTION = 432000000L;

    // 30d
    @Value("${query.es.db-archive:2592000000}")
    private Long DB_ARCHIVE;

    @ALClient(timeout = FieldConstants.RPC_TIME_OUT)
    private ImUserService userService;

    @ALClient(timeout = FieldConstants.RPC_TIME_OUT)
    private ImGroupService imGroupService;

    @ALClient(timeout = FieldConstants.RPC_TIME_OUT)
    private RedPacketImService redPacketImService;

    @ALClient(timeout = FieldConstants.RPC_TIME_OUT)
    private RedPacketConfigService redPacketConfigService;

    @ALClient(timeout = FieldConstants.RPC_TIME_OUT)
    private UserService userCenterService;

    @ALClient(timeout = FieldConstants.RPC_TIME_OUT)
    private CurrentProductService productService;

    @ALClient(timeout = FieldConstants.RPC_TIME_OUT)
    private OpenTransferService transferService;

    @ALClient(timeout = FieldConstants.RPC_TIME_OUT)
    private RedPacketService redPacketService;

    @ALClient(timeout = FieldConstants.RPC_TIME_OUT)
    private ImUserService imUserService;

    @ALClient(timeout = FieldConstants.RPC_TIME_OUT)
    private TransferMessageService transferMessageService;

    @ALClient(timeout = FieldConstants.RPC_TIME_OUT)
    private LotteryUserQueryService lotteryUserQueryService;

    @ALClient(timeout = FieldConstants.RPC_TIME_OUT)
    private UserBonusService userBonusService;

    @ALClient(timeout = FieldConstants.RPC_TIME_OUT)
    private EsRedPacketService esRedPacketService;

    @ALClient(timeout = FieldConstants.RPC_TIME_OUT)
    private RamadanRedPacketService ramadanRedPacketService;
    @ALClient(timeout = FieldConstants.RPC_TIME_OUT)
    private LotteryQueryService lotteryQueryService;

    @Resource
    private GroupManager groupManager;

    @Resource
    private InstantMessageManager instantMessageManager;

    @Resource
    private KmsManager kmsManager;

    @Resource
    private FriendManager friendManager;

    @Resource
    private RedisManager redisManager;

    @Resource
    private RedisTemplate<String, Object> redisTemplate;

    @Resource
    private OpenRedPacketMessageSender openRedPacketMessageSender;

    @Resource
    private RedPacketBiz redPacketBiz;

    @Resource
    private RedPacketTransferResultHandler resultHandler;

    @AlMQProducer(producerGroup = MqConstant.GROUP_RED_PACKET_SHARE_TOPIC, mqType = MQType.ROCKETMQ)
    private AlMessageProducer producer;

    /**
     * 红包过期时间
     */
    @Value("${red.packet.expired.time.hour:24}")
    private Integer redPacketExpireTimeInHour;

    /**
     * 红包转账默认APP-ID
     */
    @Value("${red.packet.app.id:bnc00001}")
    private String redPacketAppId;

    @Value("${group.red.packet.transfer.app.link:neobank://v.bnc.com/21?serialNo={0}&aesAccountNo={1}&subAcctSeq={2}}")
    private String groupRedPacketTransferAppLink;

    @Value("${group.red.packet.transfer.app.link.ttl:7}")
    private Long groupRedPacketTransferAppLinkTtl;

    @Value("${minimum.single.amount:10}")
    private Long singleRedPacketMinAmount;

    @Value("${maximum.single.amount:500000}")
    private Long singleRedPacketMaxAmount;

    /**
     * 群名称缓存前缀
     */
    private static final String GROUP_NAME = "GROUP_NAME_";

    /**
     * 转账安全拦截错误码
     */
    private static final String TRANSFER_DENY_CODE = "5601";

    /**
     * @description: 获取群红包配置信息
     * @author: zouxy@akulaku.com
     * @date: 2022/1/5
     */
    @Override
    public ApiResponse<RedPacketConfigResp> getGroupRedPacketConfig(RedPacketConfigReq req) {
        //当前红包服务是否可用
        if (!redPacketConfigService.isServiceAvailable().getData()) {
            return ApiResponse.error(RedPacketErrorCode.SERVICE_UNAVAILABLE);
        }

        //用户是否开户
        ALResponse<UserProfileResp> userProfile = userService.getUserProfile(req.getUid());
        if (Objects.isNull(userProfile) || Objects.isNull(userProfile.getData()) || !userProfile.getData().getHasEcif()) {
            return ApiResponse.error(ErrorCode.USER_NOT_OPEN_ACCOUNT);
        }

        //获取群组信息
        Integer groupMemberCount = null;
        ALResponse<GroupInfo> groupInfo = null;

        if (StringUtils.isNotBlank(req.getGroupId())) {
            try {
                groupInfo = imGroupService.fetchGroupInfo(new GroupBaseRequest(req.getGroupId(), req.getUid()));
                if (Objects.nonNull(groupInfo.getData()) && Objects.nonNull(groupInfo.getData())) {
                    groupMemberCount = groupInfo.getData().getTotal();
                }
            } catch (Exception e) {
                LOGGER.error("Failed to fetch group info {},response {}", req.getGroupId(), groupInfo);
            }
        }

        //获取群红包配置
        ALResponse<GroupRedPacketConfig> groupRedPacketConfig = redPacketConfigService.getGroupRedPacketConfig();
        if (Objects.isNull(groupRedPacketConfig) || Objects.isNull(groupRedPacketConfig.getData())) {
            return ApiResponse.error(RedPacketErrorCode.SERVICE_UNAVAILABLE);
        }

        RedPacketConfigResp resp = new RedPacketConfigResp();
        resp.setMaximumFixAmount(groupRedPacketConfig.getData().getMaximumFixAmount());
        resp.setMaximumRandomAmount(groupRedPacketConfig.getData().getMaximumRandomAmount());
        resp.setMinimumFixAmount(groupRedPacketConfig.getData().getMinimumFixAmount());
        resp.setMinimumRandomAmount(groupRedPacketConfig.getData().getMinimumRandomAmount());
        resp.setMaximumPackets(Math.min(groupRedPacketConfig.getData().getMaximumPackets(), Objects.nonNull(groupMemberCount) ? groupMemberCount : groupRedPacketConfig.getData().getMaximumPackets()));
        resp.setDefaultMaximumPackets(groupRedPacketConfig.getData().getMaximumPackets());
        resp.setMinPacketsWithBonus(groupRedPacketConfig.getData().getMinPacketsWithBonus());
        resp.setMaximumMembers(groupRedPacketConfig.getData().getMaximumMembers());
        resp.setDailyAmountExceeded(redPacketConfigService.isDailyAmountExceeded(req.getUid(), 0L).getData());

        return ApiResponse.succ(resp);
    }

    @Override
    public ApiResponse<RedPacketConfigResp> getSingleRedPacketConfig(RedPacketConfigReq req) {
        //当前红包服务是否可用
        if (!redPacketConfigService.isServiceAvailable().getData()) {
            return ApiResponse.error(RedPacketErrorCode.SERVICE_UNAVAILABLE);
        }

        //用户是否开户
        ALResponse<UserProfileResp> userProfile = userService.getUserProfile(req.getUid());
        if (Objects.isNull(userProfile) || Objects.isNull(userProfile.getData()) || !userProfile.getData().getHasEcif()) {
            return ApiResponse.error(ErrorCode.USER_NOT_OPEN_ACCOUNT);
        }

        RedPacketConfigResp resp = new RedPacketConfigResp();
        resp.setMaximumFixAmount(singleRedPacketMaxAmount);
        resp.setMinimumFixAmount(singleRedPacketMinAmount);
        resp.setDailyAmountExceeded(redPacketConfigService.isDailyAmountExceeded(req.getUid(), 0L).getData());

        return ApiResponse.succ(resp);
    }

    @Override
    public ApiResponse<Void> deliveryRedPacket(Long uid, GroupRedPacketDeliveryReq req) {
        Instant start = Instant.now();
        //当前红包服务是否可用
        if (!redPacketConfigService.isServiceAvailable().getData()) {
            LOGGER.error("RedPacket Service not available");
            return ApiResponse.error(RedPacketErrorCode.SERVICE_UNAVAILABLE);
        }

        //获取群红包配置
        ALResponse<GroupRedPacketConfig> groupRedPacketConfig = redPacketConfigService.getGroupRedPacketConfig();
        if (Objects.isNull(groupRedPacketConfig) || Objects.isNull(groupRedPacketConfig.getData())) {
            LOGGER.error("RedPacket Config is empty");
            return ApiResponse.error(RedPacketErrorCode.SERVICE_UNAVAILABLE);
        }

        GroupRedPacketConfig packetConfig = groupRedPacketConfig.getData();

        // 判断红包个数是否超过配置
        if (req.getTotalQty() > packetConfig.getMaximumPackets()) {
            return ApiResponse.error(RedPacketErrorCode.INVALID_PACKET);
        }

        // 校验红包逻辑
        BigDecimal amount = BigDecimal.ZERO;
        if (Objects.equals(RedPacketConstants.RED_PACKET_ALLOCATE_TYPE_FIX, req.getAllocateType())) {
            // 固定金额算法
            amount = req.getAmount().multiply(new BigDecimal(String.valueOf(req.getTotalQty())));
        } else {
            // 随机分配金额
            amount = req.getAmount();
        }

        // 单聊红包
        if (RedPacketConstants.RED_PACKET_TYPE_SINGLE.equals(req.getPacketType())) {
            // 金额范围不能小于10并且不能大于500000
            if (packetConfig.getMinimumFixAmount() > amount.longValue()) {
                return ApiResponse.error(RedPacketErrorCode.PACKET_AMOUNT_LOWER_EXCEEDED, packetConfig.getMinimumFixAmount());
            }
            if (packetConfig.getMaximumFixAmount() < amount.longValue()) {
                return ApiResponse.error(RedPacketErrorCode.PACKET_AMOUNT_UPPER_EXCEEDED, packetConfig.getMaximumFixAmount());
            }
        }
        // 群聊红包
        if (RedPacketConstants.RED_PACKET_TYPE_GROUP.equals(req.getPacketType())) {
            // 金额范围不能小于10并且不能大于500000
            if (packetConfig.getMinimumRandomAmount() > amount.longValue()) {
                return ApiResponse.error(RedPacketErrorCode.PACKET_AMOUNT_LOWER_EXCEEDED, packetConfig.getMinimumRandomAmount());
            }
            Long groupAmt = packetConfig.getMaximumRandomAmount() * packetConfig.getMaximumPackets();
            if (groupAmt < amount.longValue()) {
                return ApiResponse.error(RedPacketErrorCode.PACKET_AMOUNT_UPPER_EXCEEDED, groupAmt);
            }

            // 红包平均金额不能小于10并且不能大于500000，除法结果取2位小数，四舍五入
            BigDecimal avgAmt = amount.divide(new BigDecimal(req.getTotalQty() + ""), 2, RoundingMode.HALF_UP);
            if (packetConfig.getMinimumRandomAmount() > avgAmt.longValue()) {
                return ApiResponse.error(RedPacketErrorCode.PACKET_AMOUNT_LOWER_EXCEEDED, packetConfig.getMinimumRandomAmount());
            }
            if (packetConfig.getMaximumRandomAmount() < avgAmt.longValue()) {
                return ApiResponse.error(RedPacketErrorCode.PACKET_AMOUNT_UPPER_EXCEEDED, packetConfig.getMaximumRandomAmount());
            }
        }

        LOGGER.info("红包金额数量校验 {} ms", Duration.between(start, Instant.now()).toMillis());

        // 判断个人红包金额是否达到上限
        boolean isPersonExceed = redPacketConfigService.isDailyAmountExceeded(uid, amount.longValue()).getData();
        if (isPersonExceed) {
            LOGGER.error("RedPacket daily amount exceeded {}", uid);
            return ApiResponse.error(RedPacketErrorCode.DAILY_AMOUNT_EXCEEDED);
        }

        LOGGER.info("用户限额校验 {} ms", Duration.between(start, Instant.now()).toMillis());

        // 判断用户是否在群里
        ALResponse<GroupInfo> response = imGroupService.fetchGroupInfo(new GroupBaseRequest(req.getGroupId(), uid));
        if (!response.resultIsSuccess()) {
            // 不在群里查询会报错
            LOGGER.error("user {} not in group {}", uid, req.getGroupId());
            return ApiResponse.error(ErrorCode.USER_IS_NOT_MEMBER);
        }

        LOGGER.info("群组权限校验 {} ms", Duration.between(start, Instant.now()).toMillis());

        // 判断用户是否开CIF，PIN码是否正确
        ALResponse<AccountInfoResp> userRes = productService.getUserInfoFromCache(uid);
        AccountInfoResp userInfo = null;
        if (userRes.resultIsSuccess() && Objects.nonNull(userRes.getData())) {
            userInfo = userRes.getData();
            if (null == userInfo || !userInfo.getHasCa()) {
                return ApiResponse.error(ErrorCode.USER_NOT_OPEN_ACCOUNT);
            }

            // 校验PIN码是否正确
            VerifyPinReq pinReq = new VerifyPinReq();
            pinReq.setUid(uid);
            pinReq.setPin(req.getPin());
            pinReq.setEcifId(userInfo.getEcifId());
            ALResponse<Void> pinRes = userCenterService.comparePin(pinReq);
            if (!pinRes.resultIsSuccess()) {
                LOGGER.error("user {} enter invalid pin", uid);
                return ApiResponse.error(RedPacketErrorCode.USER_PIN_ERROR);
            }
        } else {
            LOGGER.error("user service invoke error uid {}", uid);
            return ApiResponse.error(ErrorCode.USER_NOT_FOUND);
        }

        LOGGER.info("校验pin码 {} ms", Duration.between(start, Instant.now()).toMillis());

        // 雪花ID算法获取红包ID
        Long redPacketId = IdFactory.getId();
        RedPacketReq redPacket = new RedPacketReq();
        redPacket.setPacketId(redPacketId);
        redPacket.setUid(uid);
        redPacket.setPacketType(req.getPacketType());
        redPacket.setPacketAllocateType(req.getAllocateType());
        redPacket.setTotalAmount(amount);
        redPacket.setTotalQty(req.getTotalQty());
        redPacket.setAwardAccount(req.getAwardAccount());
        redPacket.setAwardName(userInfo.getCustomerName());
        redPacket.setBlessingWords(req.getBlessing());
        if (RedPacketConstants.RED_PACKET_TYPE_GROUP.equals(req.getPacketType())) {
            // 群聊红包此处设置群组ID
            redPacket.setContactType(2);
            redPacket.setAcceptScope(req.getGroupId());
        }

        // 插入一条数据库记录
        ALResponse<Long> insertRes = redPacketService.saveRedPacketRecord(redPacket);
        if (!insertRes.resultIsSuccess()) {
            LOGGER.error("red packet {} insert record error ", redPacketId);
            return ApiResponse.error(RedPacketErrorCode.PACKET_DB_UPDATE_ERROR);
        }

        LOGGER.info("生成红包，保存记录 {} ms", Duration.between(start, Instant.now()).toMillis());

        // 调用同行转账接口
        OpenTransferReq openTransferReq = new OpenTransferReq();
        openTransferReq.setPin(req.getPin());
        openTransferReq.setUid(uid);
        openTransferReq.setTransferAmount(amount);
        openTransferReq.setSettlementAccount(req.getAwardAccount());
        openTransferReq.setExternalTraxId(String.valueOf(redPacketId));
        openTransferReq.setTraxIdSource(TransferTraxIdSourceEnum.LIVECHAT_REDPKG_TRANSFER.toValue());
        openTransferReq.setAppId(redPacketAppId);

        try {
            ALResponse<OpenTransferResp> transferRes = transferService.transferByExternalTraxId(openTransferReq);
            LOGGER.info("send red packet {} transfer response :{}", redPacketId, JSONObject.toJSONString(transferRes));
            LOGGER.info("调用转账接口 {} ms", Duration.between(start, Instant.now()).toMillis());

            if (transferRes.resultIsSuccess() && Objects.nonNull(transferRes.getData())) {
                OpenTransferResp transferInfo = transferRes.getData();
                // 判断状态
                if (TransactionStatusEnum.SUCCESS.getValue().equals(transferInfo.getTransferStatus())) {
                    // 转账成功，更新红包记录，预生成红包明细
                    RedPacketTransferReq transferReq = new RedPacketTransferReq();
                    transferReq.setPacketId(redPacketId);
                    transferReq.setTransferPacketId(transferInfo.getTraxId());
                    transferReq.setTransferTime(DateTimeUtil.timestampToLocalDateTime(transferInfo.getTransactionSuccessTime()));
                    ALResponse<Void> recordResp = redPacketService.prebuiltRedPacketRecord(transferReq);

                    LOGGER.info("转账成功，保存红包明细 {} ms", Duration.between(start, Instant.now()).toMillis());

                    if (!recordResp.resultIsSuccess()) {
                        LOGGER.error("red packet {} detail record insert error", redPacketId);
                        // 标记为待退款，执行金额退回
                        RedPacketModifyReq redPacketUpdate = new RedPacketModifyReq();
                        redPacketUpdate.setPacketId(redPacketId);
                        redPacketUpdate.setTransferStatus(TransfertStatusEnum.TO_REFUND.getValue());
                        redPacketService.modifyRedPacketRecord(redPacketUpdate);
                        return ApiResponse.error(RedPacketErrorCode.PACKET_DB_UPDATE_ERROR);
                    }

                    // 调用红包发送消息
                    RedPacketGroupMsgReq msgReq = new RedPacketGroupMsgReq();
                    msgReq.setPacketId(redPacketId);
                    msgReq.setGroupId(req.getGroupId());
                    msgReq.setUid(uid);
                    msgReq.setBlessing(req.getBlessing());
                    LocalDateTime now = LocalDateTime.now();
                    msgReq.setExpiredTime(now.plusHours(redPacketExpireTimeInHour));
                    msgReq.setPacketAllocateType(req.getAllocateType());

                    Integer msgResult = instantMessageManager.sendGroupRedPacketMessage(msgReq);
                    LOGGER.info("发送红包消息 {} ms", Duration.between(start, Instant.now()).toMillis());
                    if (Objects.equals(MessageSendStatusEnum.SUCCESS.getValue(), msgResult)) {
                        // 发送成功时，更新用户当日缓存上限
                        // 缓存不存在时，由查询方法设置缓存
                        Boolean cacheExist = redisManager.isExist(RedisKeys.USER_DAILY_PAY_AMOUNT, uid);

                        if (cacheExist) {
                            Long dailyAmt = redisManager.get(RedisKeys.USER_DAILY_PAY_AMOUNT, uid, Long.class);
                            if (null == dailyAmt) {
                                dailyAmt = 0L;
                            }
                            dailyAmt += amount.longValue();
                            // 获取到今天23:59:59的毫秒数
                            redisManager.set(RedisKeys.USER_DAILY_PAY_AMOUNT, uid, dailyAmt, DateTimeUtil.getTodayEndTime(), TimeUnit.MILLISECONDS);
                        }
                        // 发红包后，发送mq消息。暂时支持招财猫业务,后续其他业务需要更多字段，可在消息中补充字段
                        SendRedPacketMessage msg = new SendRedPacketMessage();
                        msg.setUid(uid);
                        msg.setPacketType(req.getPacketType());
                        producer.sendMessage(new MQSMessage(MqConstant.SEND_RED_PACKET_TOPIC, msg));
                    } else {
                        // 明确发送失败时，要给出错误提示
                        // 发送状态未知时，接口响应按错误处理
                        LOGGER.error("red packet {} send message error {}", redPacketId, msgResult);
                        return ApiResponse.error(RedPacketErrorCode.DELIVERY_RED_PACKET_SEND_MESSAGE_ERROR);
                    }
                }
                if (TransactionStatusEnum.PROCESSING.getValue().equals(transferInfo.getTransferStatus())) {
                    // 转账处理中，执行退款流程
                    // 更新状态为待退款，直接根据红包id，组装对象，可以减少一个查询动作
                    LOGGER.error("red packet {} transfer processing", redPacketId);
                    RedPacketModifyReq redPacketUpdate = new RedPacketModifyReq();
                    redPacketUpdate.setPacketId(redPacketId);
                    redPacketUpdate.setTransferStatus(TransfertStatusEnum.TO_REFUND.getValue());
                    redPacketService.modifyRedPacketRecord(redPacketUpdate);
                    return ApiResponse.error(RedPacketErrorCode.TRANSFER_PROCESSING_ERROR);
                }

                if (TransactionStatusEnum.FAIL.getValue().equals(transferInfo.getTransferStatus())) {
                    // 转账失败
                    LOGGER.error("red packet {} transfer error", redPacketId);
                    RedPacketModifyReq redPacketUpdate = new RedPacketModifyReq();
                    redPacketUpdate.setPacketId(redPacketId);
                    redPacketUpdate.setTransferStatus(TransfertStatusEnum.PAY_FAILED.getValue());
                    redPacketService.modifyRedPacketRecord(redPacketUpdate);
                    return ApiResponse.error(RedPacketErrorCode.PACKET_DB_UPDATE_ERROR);
                }
            } else {
                // 转账失败，接口调用失败
                // 状态置为待退款，将在退款流程是确认结果
                LOGGER.error("red packet {} transfer rpc invoke error", redPacketId);
                RedPacketModifyReq redPacketUpdate = new RedPacketModifyReq();
                redPacketUpdate.setPacketId(redPacketId);
                redPacketUpdate.setTransferStatus(TransfertStatusEnum.TO_REFUND.getValue());
                redPacketService.modifyRedPacketRecord(redPacketUpdate);

                if (Objects.nonNull(transferRes) && TRANSFER_DENY_CODE.equals(transferRes.getCode())) {
                    // 识别5601特殊的错误码
                    LOGGER.error("red packet {} transfer deny", redPacketId);
                    return ApiResponse.error(TRANSFER_DENY_CODE);
                }
                return ApiResponse.error(RedPacketErrorCode.PACKET_DB_UPDATE_ERROR);
            }
        } catch (Exception e) {
            // 转账失败，接口调用失败，标记成待退款，由定时任务查询实际转账情况进行处理
            LOGGER.error("red packet {} transfer rpc invoke exception", redPacketId, e);
            RedPacketModifyReq redPacketUpdate = new RedPacketModifyReq();
            redPacketUpdate.setPacketId(redPacketId);
            redPacketUpdate.setTransferStatus(TransfertStatusEnum.TO_REFUND.getValue());
            redPacketService.modifyRedPacketRecord(redPacketUpdate);
            return ApiResponse.error(RedPacketErrorCode.TRANSFER_PROCESSING_ERROR);
        }

        return ApiResponse.succ();
    }

    @Override
    public ApiResponse<RedPacketDeliveryResp> deliveryRedPacketV2(Long uid, GroupRedPacketDeliveryV2Req req) {
        // 打印请求日志
        LOGGER.info("user {} delivery red packet request: {}", uid, JsonUtil.toJson(req));

        Instant start = Instant.now();
        //当前红包服务是否可用
        if (!redPacketConfigService.isServiceAvailable().getData()) {
            LOGGER.error("RedPacket Service not available");
            return ApiResponse.error(RedPacketErrorCode.SERVICE_UNAVAILABLE);
        }

        //获取红包配置
        ALResponse<GroupRedPacketConfig> groupRedPacketConfig = redPacketConfigService.getGroupRedPacketConfig();
        if (Objects.isNull(groupRedPacketConfig) || Objects.isNull(groupRedPacketConfig.getData())) {
            LOGGER.error("RedPacket Config is empty");
            return ApiResponse.error(RedPacketErrorCode.SERVICE_UNAVAILABLE);
        }
        GroupRedPacketConfig packetConfig = groupRedPacketConfig.getData();

        // 判断红包个数是否超过配置
        if (req.getTotalQty() > packetConfig.getMaximumPackets()) {
            return ApiResponse.error(RedPacketErrorCode.INVALID_PACKET);
        }

        // 校验红包逻辑
        BigDecimal amount = BigDecimal.ZERO;
        if (Objects.equals(RedPacketConstants.RED_PACKET_ALLOCATE_TYPE_FIX, req.getAllocateType())) {
            // 固定金额算法
            amount = req.getAmount().multiply(new BigDecimal(String.valueOf(req.getTotalQty())));
        } else {
            // 随机分配金额
            amount = req.getAmount();
        }

        // 群聊红包
        if (RedPacketConstants.RED_PACKET_TYPE_GROUP.equals(req.getPacketType())) {
            // 金额范围不能小于10并且不能大于500000
            if (packetConfig.getMinimumRandomAmount() > amount.longValue()) {
                return ApiResponse.error(RedPacketErrorCode.PACKET_AMOUNT_LOWER_EXCEEDED, packetConfig.getMinimumRandomAmount());
            }
            Long groupAmt = packetConfig.getMaximumRandomAmount() * packetConfig.getMaximumPackets();
            if (groupAmt < amount.longValue()) {
                return ApiResponse.error(RedPacketErrorCode.PACKET_AMOUNT_UPPER_EXCEEDED, groupAmt);
            }

            // 红包平均金额不能小于10并且不能大于500000，除法结果取2位小数，四舍五入
            BigDecimal avgAmt = amount.divide(new BigDecimal(req.getTotalQty() + ""), 2, RoundingMode.HALF_UP);
            if (packetConfig.getMinimumRandomAmount() > avgAmt.longValue()) {
                return ApiResponse.error(RedPacketErrorCode.PACKET_AMOUNT_LOWER_EXCEEDED, packetConfig.getMinimumRandomAmount());
            }
            if (packetConfig.getMaximumRandomAmount() < avgAmt.longValue()) {
                return ApiResponse.error(RedPacketErrorCode.PACKET_AMOUNT_UPPER_EXCEEDED, packetConfig.getMaximumRandomAmount());
            }
        }

        LOGGER.info("红包金额数量校验 {} ms", Duration.between(start, Instant.now()).toMillis());

        // 判断个人红包金额是否达到上限
        boolean isPersonExceed = redPacketConfigService.isDailyAmountExceeded(uid, amount.longValue()).getData();
        if (isPersonExceed) {
            LOGGER.error("RedPacket daily amount exceeded {}", uid);
            return ApiResponse.error(RedPacketErrorCode.DAILY_AMOUNT_EXCEEDED);
        }

        LOGGER.info("用户限额校验 {} ms", Duration.between(start, Instant.now()).toMillis());

        // 红包发送到群聊里时，需要校验群组信息
        if (RedPacketConstants.RED_PACKET_CONTACT_GROUP.equals(req.getContactType())) {
            // 判断用户是否在群里
            ALResponse<GroupInfo> response = imGroupService.fetchGroupInfo(new GroupBaseRequest(req.getGroupId(), uid));
            if (!response.resultIsSuccess()) {
                // 不在群里查询会报错
                LOGGER.error("user {} not in group {}", uid, req.getGroupId());
                return ApiResponse.error(ErrorCode.USER_IS_NOT_MEMBER);
            }
            LOGGER.info("群组权限校验 {} ms", Duration.between(start, Instant.now()).toMillis());
        }

        // 判断用户是否开CIF，PIN码是否正确
        ALResponse<AccountInfoResp> userRes = productService.getUserInfoFromCache(uid);
        AccountInfoResp userInfo = null;
        if (userRes.resultIsSuccess() && Objects.nonNull(userRes.getData())) {
            userInfo = userRes.getData();
            if (null == userInfo || !userInfo.getHasCa()) {
                return ApiResponse.error(ErrorCode.USER_NOT_OPEN_ACCOUNT);
            }

            // 校验PIN码是否正确
            VerifyPinReq pinReq = new VerifyPinReq();
            pinReq.setUid(uid);
            pinReq.setPin(req.getPin());
            pinReq.setEcifId(userInfo.getEcifId());
            ALResponse<Void> pinRes = userCenterService.comparePin(pinReq);
            if (!pinRes.resultIsSuccess()) {
                LOGGER.error("user {} enter invalid pin", uid);
                return ApiResponse.error(RedPacketErrorCode.USER_PIN_ERROR);
            }
        } else {
            LOGGER.error("user service invoke error uid {}", uid);
            return ApiResponse.error(ErrorCode.USER_NOT_FOUND);
        }
        LOGGER.info("校验pin码 {} ms", Duration.between(start, Instant.now()).toMillis());

        // 雪花ID算法获取红包ID
        Long redPacketId = IdFactory.getId();
        // 根据场景设置群组ID
        String groupId = req.getGroupId();
        if (RedPacketConstants.RED_PACKET_CONTACT_WHATSAPP.equals(req.getContactType())) {
            // 分享到whatsapp时，群ID为固定前缀+红包ID
            groupId = "red-packet-" + redPacketId;
        }

        RedPacketReq redPacket = new RedPacketReq();
        redPacket.setPacketId(redPacketId);
        redPacket.setUid(uid);
        redPacket.setPacketType(req.getPacketType());
        redPacket.setPacketAllocateType(req.getAllocateType());
        redPacket.setTotalAmount(amount);
        redPacket.setTotalQty(req.getTotalQty());
        redPacket.setAwardAccount(req.getAwardAccount());
        redPacket.setAwardName(userInfo.getCustomerName());
        redPacket.setBlessingWords(req.getBlessing());
        redPacket.setCoverId(req.getCoverId());
        redPacket.setContactType(req.getContactType());
        redPacket.setAcceptScope(groupId);

        // 插入一条数据库记录
        ALResponse<Long> insertRes = redPacketService.saveRedPacketRecord(redPacket);
        if (!insertRes.resultIsSuccess()) {
            LOGGER.error("red packet {} insert record error ", redPacketId);
            return ApiResponse.error(RedPacketErrorCode.PACKET_DB_UPDATE_ERROR);
        }

        LOGGER.info("生成红包，保存记录 {} ms", Duration.between(start, Instant.now()).toMillis());

        // 调用同行转账接口
        OpenTransferReq openTransferReq = new OpenTransferReq();
        openTransferReq.setPin(req.getPin());
        openTransferReq.setUid(uid);
        openTransferReq.setTransferAmount(amount);
        openTransferReq.setSettlementAccount(req.getAwardAccount());
        openTransferReq.setExternalTraxId(String.valueOf(redPacketId));
        openTransferReq.setTraxIdSource(TransferTraxIdSourceEnum.LIVECHAT_REDPKG_TRANSFER.toValue());
        openTransferReq.setAppId(redPacketAppId);

        try {
            ALResponse<OpenTransferResp> transferRes = transferService.transferByExternalTraxId(openTransferReq);
            LOGGER.info("send red packet {} transfer response :{}", redPacketId, JSONObject.toJSONString(transferRes));
            LOGGER.info("调用转账接口 {} ms", Duration.between(start, Instant.now()).toMillis());

            if (transferRes.resultIsSuccess() && Objects.nonNull(transferRes.getData())) {
                OpenTransferResp transferInfo = transferRes.getData();
                // 判断状态
                if (TransactionStatusEnum.SUCCESS.getValue().equals(transferInfo.getTransferStatus())) {
                    // 转账成功，更新红包记录，预生成红包明细
                    RedPacketTransferReq transferReq = new RedPacketTransferReq();
                    transferReq.setPacketId(redPacketId);
                    transferReq.setTransferPacketId(transferInfo.getTraxId());
                    transferReq.setTransferTime(DateTimeUtil.timestampToLocalDateTime(transferInfo.getTransactionSuccessTime()));
                    ALResponse<Void> recordResp = redPacketService.prebuiltRedPacketRecord(transferReq);
                    LOGGER.info("转账成功，保存红包明细 {} ms", Duration.between(start, Instant.now()).toMillis());

                    // 生成红包封面ID redis对象
                    redisManager.set(RedisKeys.RED_PACKET_COVER, redPacketId, req.getCoverId(), 48L, TimeUnit.HOURS);

                    if (!recordResp.resultIsSuccess()) {
                        LOGGER.error("red packet {} detail record insert error", redPacketId);
                        // 标记为待退款，执行金额退回
                        RedPacketModifyReq redPacketUpdate = new RedPacketModifyReq();
                        redPacketUpdate.setPacketId(redPacketId);
                        redPacketUpdate.setTransferStatus(TransfertStatusEnum.TO_REFUND.getValue());
                        redPacketService.modifyRedPacketRecord(redPacketUpdate);
                        return ApiResponse.error(RedPacketErrorCode.PACKET_DB_UPDATE_ERROR);
                    }

                    if (RedPacketConstants.RED_PACKET_CONTACT_GROUP.equals(req.getContactType()) || RedPacketConstants.RED_PACKET_CONTACT_MULTI_MEMBERS.equals(req.getContactType())) {
                        // 调用红包发送消息
                        RedPacketGroupMsgReq msgReq = new RedPacketGroupMsgReq();
                        msgReq.setPacketId(redPacketId);
                        msgReq.setGroupId(req.getGroupId());
                        msgReq.setUid(uid);
                        msgReq.setBlessing(req.getBlessing());
                        msgReq.setCoverId(req.getCoverId());
                        LocalDateTime now = LocalDateTime.now();
                        msgReq.setExpiredTime(now.plusHours(redPacketExpireTimeInHour));
                        msgReq.setPacketAllocateType(req.getAllocateType());

                        Integer msgResult = instantMessageManager.sendGroupRedPacketMessage(msgReq);
                        LOGGER.info("发送红包消息 {} ms", Duration.between(start, Instant.now()).toMillis());
                        if (!Objects.equals(MessageSendStatusEnum.SUCCESS.getValue(), msgResult)) {
                            // 明确发送失败时，要给出错误提示
                            // 发送状态未知时，接口响应按错误处理
                            LOGGER.error("red packet {} send message error {}", redPacketId, msgResult);
                            return ApiResponse.error(RedPacketErrorCode.DELIVERY_RED_PACKET_SEND_MESSAGE_ERROR);
                        }

                        // 红包消息成功发送后，发送分享提示系统消息
                        RedPacketShareMsgReq shareMsgReq = new RedPacketShareMsgReq();
                        shareMsgReq.setPacketId(redPacketId);
                        shareMsgReq.setUid(uid);
                        shareMsgReq.setGroupId(groupId);
                        producer.sendMessage(new MQSMessage(MqConstant.GROUP_RED_PACKET_SHARE_TOPIC, shareMsgReq));
                        // 发红包后，发送mq消息。暂时支持招财猫业务,后续其他业务需要更多字段，可在消息中补充字段
                        SendRedPacketMessage msg = new SendRedPacketMessage();
                        msg.setUid(uid);
                        msg.setPacketType(req.getPacketType());
                        producer.sendMessage(new MQSMessage(MqConstant.SEND_RED_PACKET_TOPIC, msg));
                    }

                    // 更新用户当日缓存上限
                    // 缓存不存在时，由查询方法设置缓存
                    Boolean cacheExist = redisManager.isExist(RedisKeys.USER_DAILY_PAY_AMOUNT, uid);

                    if (cacheExist) {
                        Long dailyAmt = redisManager.get(RedisKeys.USER_DAILY_PAY_AMOUNT, uid, Long.class);
                        if (null == dailyAmt) {
                            dailyAmt = 0L;
                        }
                        dailyAmt += amount.longValue();
                        // 获取到今天23:59:59的毫秒数
                        redisManager.set(RedisKeys.USER_DAILY_PAY_AMOUNT, uid, dailyAmt, DateTimeUtil.getTodayEndTime(), TimeUnit.MILLISECONDS);
                    }
                }
                if (TransactionStatusEnum.PROCESSING.getValue().equals(transferInfo.getTransferStatus())) {
                    // 转账处理中，执行退款流程
                    // 更新状态为待退款，直接根据红包id，组装对象，可以减少一个查询动作
                    LOGGER.error("red packet {} transfer processing", redPacketId);
                    RedPacketModifyReq redPacketUpdate = new RedPacketModifyReq();
                    redPacketUpdate.setPacketId(redPacketId);
                    redPacketUpdate.setTransferStatus(TransfertStatusEnum.TO_REFUND.getValue());
                    redPacketService.modifyRedPacketRecord(redPacketUpdate);
                    return ApiResponse.error(RedPacketErrorCode.TRANSFER_PROCESSING_ERROR);
                }

                if (TransactionStatusEnum.FAIL.getValue().equals(transferInfo.getTransferStatus())) {
                    // 转账失败
                    LOGGER.error("red packet {} transfer error", redPacketId);
                    RedPacketModifyReq redPacketUpdate = new RedPacketModifyReq();
                    redPacketUpdate.setPacketId(redPacketId);
                    redPacketUpdate.setTransferStatus(TransfertStatusEnum.PAY_FAILED.getValue());
                    redPacketService.modifyRedPacketRecord(redPacketUpdate);
                    return ApiResponse.error(RedPacketErrorCode.PACKET_DB_UPDATE_ERROR);
                }
            } else {
                // 转账失败，接口调用失败
                // 状态置为待退款，将在退款流程是确认结果
                LOGGER.error("red packet {} transfer rpc invoke error", redPacketId);
                RedPacketModifyReq redPacketUpdate = new RedPacketModifyReq();
                redPacketUpdate.setPacketId(redPacketId);
                redPacketUpdate.setTransferStatus(TransfertStatusEnum.TO_REFUND.getValue());
                redPacketService.modifyRedPacketRecord(redPacketUpdate);

                if (Objects.nonNull(transferRes) && TRANSFER_DENY_CODE.equals(transferRes.getCode())) {
                    // 识别5601特殊的错误码
                    LOGGER.error("red packet {} transfer deny", redPacketId);
                    return ApiResponse.error(TRANSFER_DENY_CODE);
                }

                return ApiResponse.error(RedPacketErrorCode.PACKET_DB_UPDATE_ERROR);
            }
        } catch (Exception e) {
            // 转账失败，接口调用失败，标记成待退款，由定时任务查询实际转账情况进行处理
            LOGGER.error("red packet {} transfer rpc invoke exception", redPacketId, e);
            RedPacketModifyReq redPacketUpdate = new RedPacketModifyReq();
            redPacketUpdate.setPacketId(redPacketId);
            redPacketUpdate.setTransferStatus(TransfertStatusEnum.TO_REFUND.getValue());
            redPacketService.modifyRedPacketRecord(redPacketUpdate);
            return ApiResponse.error(RedPacketErrorCode.TRANSFER_PROCESSING_ERROR);
        }

        // 组装响应对象
        RedPacketDeliveryResp deliveryResp = new RedPacketDeliveryResp();
        deliveryResp.setContactType(req.getContactType());
        deliveryResp.setRedPacketId(PacketIdUtil.encryptPacketId(redPacketId));
        deliveryResp.setGroupId(groupId);
        return ApiResponse.succ(deliveryResp);
    }


    @Override
    public ApiResponse<BonusRedPacketDeliveryResp> deliveryBonusRedPacket(Long uid, BonusRedPacketDeliveryReq req) {
        // 打印请求日志
        LOGGER.info("user {} delivery bonus red packet request: {}", uid, JsonUtil.toJson(req));

        Instant start = Instant.now();
        //当前红包服务是否可用
        if (!redPacketConfigService.isServiceAvailable().getData()) {
            LOGGER.error("RedPacket Service not available");
            return ApiResponse.error(RedPacketErrorCode.SERVICE_UNAVAILABLE);
        }

        // 查看奖励金活动是否结束
        LotteryUserMatchQuery matchQuery = new LotteryUserMatchQuery();
        matchQuery.setActivityId(ActivityIdEnum.RED_PACKET_BONUS.getActivityId());
        matchQuery.setUid(uid);
        matchQuery.setScene(ActivityMatchSceneEnum.WHEN_USED.getValue());
        ALResponse<LotteryUserMatchResp> lotteryResp = lotteryUserQueryService.queryUserMatchByActivityId(matchQuery);
        if (lotteryResp.resultIsSuccess()) {
            LotteryUserMatchResp lotteryData = lotteryResp.getData();
            if (!Objects.equals(UserJoinMatchEnum.SUCCESS.getValue(), lotteryData.getIsMatch())) {
                LOGGER.error("RedPacket Bonus not available");
                return ApiResponse.error(RedPacketErrorCode.BONUS_NOT_AVAILABLE);
            }
        } else {
            LOGGER.error("RedPacket Bonus not available");
            return ApiResponse.error(RedPacketErrorCode.BONUS_NOT_AVAILABLE);
        }

        //获取红包配置
        ALResponse<GroupRedPacketConfig> groupRedPacketConfig = redPacketConfigService.getGroupRedPacketConfig();
        if (Objects.isNull(groupRedPacketConfig) || Objects.isNull(groupRedPacketConfig.getData())) {
            LOGGER.error("RedPacket Config is empty");
            return ApiResponse.error(RedPacketErrorCode.SERVICE_UNAVAILABLE);
        }
        GroupRedPacketConfig packetConfig = groupRedPacketConfig.getData();

        // 判断红包个数是否超过配置
        if (req.getTotalQty() > packetConfig.getMaximumPackets()) {
            return ApiResponse.error(RedPacketErrorCode.INVALID_PACKET);
        }

        // 判断红包个数是否低于奖励金要求个数
        if (req.getTotalQty() < packetConfig.getMinPacketsWithBonus()) {
            return ApiResponse.error(RedPacketErrorCode.INVALID_PACKET);
        }

        // 校验红包逻辑
        BigDecimal amount = BigDecimal.ZERO;
        if (Objects.equals(RedPacketConstants.RED_PACKET_ALLOCATE_TYPE_FIX, req.getAllocateType())) {
            // 固定金额算法
            amount = req.getAmount().multiply(new BigDecimal(String.valueOf(req.getTotalQty())));
        } else {
            // 随机分配金额
            amount = req.getAmount();
        }
        // 金额范围不能小于10并且不能大于500000
        if (packetConfig.getMinimumRandomAmount() > amount.longValue()) {
            return ApiResponse.error(RedPacketErrorCode.PACKET_AMOUNT_LOWER_EXCEEDED, packetConfig.getMinimumRandomAmount());
        }
        Long groupAmt = packetConfig.getMaximumRandomAmount() * packetConfig.getMaximumPackets();
        if (groupAmt < amount.longValue()) {
            return ApiResponse.error(RedPacketErrorCode.PACKET_AMOUNT_UPPER_EXCEEDED, groupAmt);
        }

        // 红包平均金额不能小于10并且不能大于500000，除法结果取2位小数，四舍五入
        BigDecimal avgAmt = amount.divide(new BigDecimal(req.getTotalQty() + ""), 2, RoundingMode.HALF_UP);
        if (packetConfig.getMinimumRandomAmount() > avgAmt.longValue()) {
            return ApiResponse.error(RedPacketErrorCode.PACKET_AMOUNT_LOWER_EXCEEDED, packetConfig.getMinimumRandomAmount());
        }
        if (packetConfig.getMaximumRandomAmount() < avgAmt.longValue()) {
            return ApiResponse.error(RedPacketErrorCode.PACKET_AMOUNT_UPPER_EXCEEDED, packetConfig.getMaximumRandomAmount());
        }

        LOGGER.info("红包金额数量校验 {} ms", Duration.between(start, Instant.now()).toMillis());

        // 判断个人红包金额是否达到上限
        boolean isPersonExceed = redPacketConfigService.isDailyAmountExceeded(uid, amount.longValue()).getData();
        if (isPersonExceed) {
            LOGGER.error("RedPacket daily amount exceeded {}", uid);
            return ApiResponse.error(RedPacketErrorCode.DAILY_AMOUNT_EXCEEDED);
        }
        LOGGER.info("用户限额校验 {} ms", Duration.between(start, Instant.now()).toMillis());

        // 红包发送到群聊里时，需要校验群组信息
        if (RedPacketConstants.RED_PACKET_CONTACT_GROUP.equals(req.getContactType())) {
            // 判断用户是否在群里
            ALResponse<GroupInfo> response = imGroupService.fetchGroupInfo(new GroupBaseRequest(req.getGroupId(), uid));
            if (!response.resultIsSuccess()) {
                // 不在群里查询会报错
                LOGGER.error("user {} not in group {}", uid, req.getGroupId());
                return ApiResponse.error(ErrorCode.USER_IS_NOT_MEMBER);
            }
            LOGGER.info("群组权限校验 {} ms", Duration.between(start, Instant.now()).toMillis());
        }

        // 判断用户是否开CIF，PIN码是否正确
        ALResponse<AccountInfoResp> userRes = productService.getUserInfoFromCache(uid);
        AccountInfoResp userInfo = null;
        if (userRes.resultIsSuccess() && Objects.nonNull(userRes.getData())) {
            userInfo = userRes.getData();
            if (null == userInfo || !userInfo.getHasCa()) {
                return ApiResponse.error(ErrorCode.USER_NOT_OPEN_ACCOUNT);
            }

            // 校验PIN码是否正确
            VerifyPinReq pinReq = new VerifyPinReq();
            pinReq.setUid(uid);
            pinReq.setPin(req.getPin());
            pinReq.setEcifId(userInfo.getEcifId());
            ALResponse<Void> pinRes = userCenterService.comparePin(pinReq);
            if (!pinRes.resultIsSuccess()) {
                LOGGER.error("user {} enter invalid pin", uid);
                return ApiResponse.error(RedPacketErrorCode.USER_PIN_ERROR);
            }
        } else {
            LOGGER.error("user service invoke error uid {}", uid);
            return ApiResponse.error(ErrorCode.USER_NOT_FOUND);
        }

        LOGGER.info("校验pin码 {} ms", Duration.between(start, Instant.now()).toMillis());

        // 雪花ID算法获取红包ID
        Long redPacketId = IdFactory.getId();
        // 根据场景设置群组ID
        String groupId = req.getGroupId();
        if (RedPacketConstants.RED_PACKET_CONTACT_WHATSAPP.equals(req.getContactType())) {
            // 分享到whatsapp时，群ID为固定前缀+红包ID
            groupId = "red-packet-" + redPacketId;
        }

        // 加锁获取营销奖励金记录
        String bonusId = req.getBonusId();
        String lockKey = RedisKeys.RED_PACKET_BONUS_LOCK + bonusId;
        String lockRequestId = bonusId;
        try {
            boolean lock = RedisLockUtil.tryLock(redisTemplate, lockKey, lockRequestId, RedisKeys.RED_PACKET_OPEN_LOCK_IN_SECONDS);
            if (lock) {
                // 加锁成功，校验该奖励金状态是否为可用
                UserBonusQuery bonusQuery = new UserBonusQuery();
                bonusQuery.setUid(uid);
                bonusQuery.setBonusId(bonusId);
                ALResponse<UserBonusResp> bonusResp = userBonusService.queryByBonusId(bonusQuery);
                if (!bonusResp.resultIsSuccess() || !Objects.equals(BonusStatusEnum.WILL_START.getValue(), bonusResp.getData().getStatus())) {
                    // 奖励金非初始状态，退出
                    LOGGER.error("bonus {} not available", bonusId);
                    return ApiResponse.error(RedPacketErrorCode.BONUS_NOT_AVAILABLE);
                }
                UserBonusResp bonusInfo = bonusResp.getData();

                // 总金额=本金+奖励金
                BigDecimal totalAmount = amount.add(bonusInfo.getBonusAmount());
                BonusRedPacketReq bonusRedPacket = new BonusRedPacketReq();
                bonusRedPacket.setPacketId(redPacketId);
                bonusRedPacket.setUid(uid);
                bonusRedPacket.setPacketType(req.getPacketType());
                bonusRedPacket.setPacketAllocateType(req.getAllocateType());
                bonusRedPacket.setTotalAmount(totalAmount);
                bonusRedPacket.setTotalPrincipal(amount);
                bonusRedPacket.setTotalBonus(bonusInfo.getBonusAmount());
                bonusRedPacket.setTotalQty(req.getTotalQty());
                bonusRedPacket.setAwardAccount(req.getAwardAccount());
                bonusRedPacket.setAwardName(userInfo.getCustomerName());
                bonusRedPacket.setBlessingWords(req.getBlessing());
                bonusRedPacket.setBonusId(bonusId);
                bonusRedPacket.setContactType(req.getContactType());
                bonusRedPacket.setAcceptScope(groupId);
                bonusRedPacket.setCoverId(req.getCoverId());

                // 插入一条数据库记录
                ALResponse<RedPacketResp> insertRes = redPacketService.saveBonusRedPacketRecord(bonusRedPacket);
                if (!insertRes.resultIsSuccess()) {
                    LOGGER.error("bonus red packet {} insert record error ", redPacketId);
                    return ApiResponse.error(RedPacketErrorCode.PACKET_DB_UPDATE_ERROR);
                }

                LOGGER.info("生成红包，保存记录 {} ms", Duration.between(start, Instant.now()).toMillis());

                try {
                    // 调用专用红包+奖励金转账接口
                    RamadanRedPacketSendReqDto sendReqDto = new RamadanRedPacketSendReqDto();
                    sendReqDto.setUid(uid);
                    sendReqDto.setSettlementAccount(req.getAwardAccount());
                    sendReqDto.setTransferAmount(amount);
                    sendReqDto.setBonus(bonusInfo.getBonusAmount());
                    sendReqDto.setExternalTraxId(String.valueOf(redPacketId));
                    sendReqDto.setAppId(redPacketAppId);

                    ALResponse<RamadanRedPkgSendResDto> ramadanRes = ramadanRedPacketService.send(sendReqDto);
                    LOGGER.info("send ramadan red packet bonus {} transfer response :{}", redPacketId, JSONObject.toJSONString(ramadanRes));
                    LOGGER.info("调用转账接口 {} ms", Duration.between(start, Instant.now()).toMillis());
                    if (ramadanRes.resultIsSuccess() && Objects.nonNull(ramadanRes.getData())) {
                        RamadanRedPkgSendResDto ramadanInfo = ramadanRes.getData();
                        // 判断状态
                        if (TransactionStatusEnum.SUCCESS.getValue().equals(ramadanInfo.getTransferStatus())) {
                            // 转账成功，更新红包记录，预生成红包明细
                            BonusRedPacketTransferReq bonusTransferReq = new BonusRedPacketTransferReq();
                            bonusTransferReq.setPacketId(redPacketId);
                            bonusTransferReq.setTransferPacketId(ramadanInfo.getPrincipalTraxId());
                            bonusTransferReq.setBonusTransferId(ramadanInfo.getPromotionTraxId());
                            bonusTransferReq.setTransferTime(DateTimeUtil.timestampToLocalDateTime(ramadanInfo.getTransactionSuccessTime()));

                            ALResponse<Void> recordResp = redPacketService.prebuiltBonusRedPacketRecord(bonusTransferReq);
                            LOGGER.info("转账成功，保存红包明细 {} ms", Duration.between(start, Instant.now()).toMillis());

                            // 生成红包封面ID redis对象
                            redisManager.set(RedisKeys.RED_PACKET_COVER, redPacketId, req.getCoverId(), 48L, TimeUnit.HOURS);

                            if (!recordResp.resultIsSuccess()) {
                                LOGGER.error("ramadan red packet {} detail record insert error", redPacketId);
                                // 标记为待退款，执行金额退回
                                RedPacketModifyReq redPacketUpdate = new RedPacketModifyReq();
                                redPacketUpdate.setPacketId(redPacketId);
                                redPacketUpdate.setTransferStatus(TransfertStatusEnum.TO_REFUND.getValue());
                                redPacketService.modifyRedPacketRecord(redPacketUpdate);
                                return ApiResponse.error(RedPacketErrorCode.PACKET_DB_UPDATE_ERROR);
                            }

                            // 调用奖励金状态更新为已使用
                            UserBonusUpdateReq bonusUpdateInfo = new UserBonusUpdateReq();
                            bonusUpdateInfo.setActivityId(ActivityIdEnum.RED_PACKET_BONUS.getActivityId());
                            bonusUpdateInfo.setBonusId(bonusId);
                            bonusUpdateInfo.setUid(uid);
                            bonusUpdateInfo.setStatus(BonusStatusEnum.USED.getValue());
                            userBonusService.updateByBonusId(bonusUpdateInfo);

                            // 分享到外部的红包不需要发消息，到群里的红包需要发消息
                            // 多人的红包有建群动作，当作群红包处理
                            if (RedPacketConstants.RED_PACKET_CONTACT_GROUP.equals(req.getContactType()) || RedPacketConstants.RED_PACKET_CONTACT_MULTI_MEMBERS.equals(req.getContactType())) {
                                // 群红包，需要发群系统消息
                                RedPacketGroupMsgReq msgReq = new RedPacketGroupMsgReq();
                                msgReq.setPacketId(redPacketId);
                                msgReq.setGroupId(req.getGroupId());
                                msgReq.setUid(uid);
                                msgReq.setBlessing(req.getBlessing());
                                msgReq.setCoverId(req.getCoverId());
                                LocalDateTime now = LocalDateTime.now();
                                msgReq.setExpiredTime(now.plusHours(redPacketExpireTimeInHour));
                                msgReq.setPacketAllocateType(req.getAllocateType());

                                Integer msgResult = instantMessageManager.sendGroupRedPacketMessage(msgReq);
                                LOGGER.info("发送红包消息 {} ms", Duration.between(start, Instant.now()).toMillis());
                                if (!Objects.equals(MessageSendStatusEnum.SUCCESS.getValue(), msgResult)) {
                                    // 明确发送失败时，要给出错误提示
                                    // 发送状态未知时，接口响应按错误处理
                                    LOGGER.error("ramadan red packet {} send message error {}", redPacketId, msgResult);
                                    return ApiResponse.error(RedPacketErrorCode.DELIVERY_RED_PACKET_SEND_MESSAGE_ERROR);
                                }

                                // 红包消息成功发送后，发送分享提示系统消息
                                RedPacketShareMsgReq shareMsgReq = new RedPacketShareMsgReq();
                                shareMsgReq.setPacketId(redPacketId);
                                shareMsgReq.setUid(uid);
                                shareMsgReq.setGroupId(groupId);
                                producer.sendMessage(new MQSMessage(MqConstant.GROUP_RED_PACKET_SHARE_TOPIC, shareMsgReq));
                                // 发红包后，发送mq消息。暂时支持招财猫业务,后续其他业务需要更多字段，可在消息中补充字段
                                SendRedPacketMessage msg = new SendRedPacketMessage();
                                msg.setUid(uid);
                                msg.setPacketType(req.getPacketType());
                                producer.sendMessage(new MQSMessage(MqConstant.SEND_RED_PACKET_TOPIC, msg));
                            }
                            // 更新用户当日缓存上限
                            // 缓存不存在时，由查询方法设置缓存
                            Boolean cacheExist = redisManager.isExist(RedisKeys.USER_DAILY_PAY_AMOUNT, uid);
                            if (cacheExist) {
                                Long dailyAmt = redisManager.get(RedisKeys.USER_DAILY_PAY_AMOUNT, uid, Long.class);
                                if (null == dailyAmt) {
                                    dailyAmt = 0L;
                                }
                                dailyAmt += amount.longValue();
                                // 获取到今天23:59:59的毫秒数
                                redisManager.set(RedisKeys.USER_DAILY_PAY_AMOUNT, uid, dailyAmt, DateTimeUtil.getTodayEndTime(), TimeUnit.MILLISECONDS);
                            }
                        }
                        if (TransactionStatusEnum.PROCESSING.getValue().equals(ramadanInfo.getTransferStatus())) {
                            // 转账处理中，执行退款流程
                            // 更新状态为待退款，直接根据红包id，组装对象，可以减少一个查询动作
                            LOGGER.error("ramadan red packet {} transfer processing", redPacketId);
                            RedPacketModifyReq redPacketUpdate = new RedPacketModifyReq();
                            redPacketUpdate.setPacketId(redPacketId);
                            redPacketUpdate.setTransferStatus(TransfertStatusEnum.TO_REFUND.getValue());
                            redPacketService.modifyRedPacketRecord(redPacketUpdate);

                            // 调用奖励金状态更新为已失效
                            UserBonusUpdateReq bonusUpdateInfo = new UserBonusUpdateReq();
                            bonusUpdateInfo.setActivityId(ActivityIdEnum.RED_PACKET_BONUS.getActivityId());
                            bonusUpdateInfo.setBonusId(bonusId);
                            bonusUpdateInfo.setUid(uid);
                            bonusUpdateInfo.setStatus(BonusStatusEnum.FAILED.getValue());
                            userBonusService.updateByBonusId(bonusUpdateInfo);
                            return ApiResponse.error(RedPacketErrorCode.TRANSFER_PROCESSING_ERROR);
                        }

                        if (TransactionStatusEnum.FAIL.getValue().equals(ramadanInfo.getTransferStatus())) {
                            // 转账失败
                            LOGGER.error("ramadan red packet {} transfer error", redPacketId);
                            RedPacketModifyReq redPacketUpdate = new RedPacketModifyReq();
                            redPacketUpdate.setPacketId(redPacketId);
                            redPacketUpdate.setTransferStatus(TransfertStatusEnum.PAY_FAILED.getValue());
                            redPacketService.modifyRedPacketRecord(redPacketUpdate);

                            // 调用奖励金状态更新为已失效
                            UserBonusUpdateReq bonusUpdateInfo = new UserBonusUpdateReq();
                            bonusUpdateInfo.setActivityId(ActivityIdEnum.RED_PACKET_BONUS.getActivityId());
                            bonusUpdateInfo.setBonusId(bonusId);
                            bonusUpdateInfo.setUid(uid);
                            bonusUpdateInfo.setStatus(BonusStatusEnum.FAILED.getValue());
                            userBonusService.updateByBonusId(bonusUpdateInfo);
                            return ApiResponse.error(RedPacketErrorCode.PACKET_DB_UPDATE_ERROR);
                        }
                    } else {
                        // 转账失败，接口调用失败
                        LOGGER.error("ramadan red packet {} transfer rpc invoke error", redPacketId);
                        RedPacketModifyReq redPacketUpdate = new RedPacketModifyReq();
                        redPacketUpdate.setPacketId(redPacketId);
                        redPacketUpdate.setTransferStatus(TransfertStatusEnum.PAY_FAILED.getValue());
                        redPacketService.modifyRedPacketRecord(redPacketUpdate);

                        if (Objects.nonNull(ramadanRes) && TRANSFER_DENY_CODE.equals(ramadanRes.getCode())) {
                            // 识别5601特殊的错误码
                            LOGGER.error("red packet {} transfer deny", redPacketId);
                            return ApiResponse.error(TRANSFER_DENY_CODE);
                        }
                        return ApiResponse.error(RedPacketErrorCode.PACKET_DB_UPDATE_ERROR);
                    }
                } catch (Exception e) {
                    // 转账失败，接口调用失败，标记成待退款，由定时任务查询实际转账情况进行处理
                    LOGGER.error("ramadan red packet {} transfer rpc invoke exception", redPacketId, e);
                    RedPacketModifyReq redPacketUpdate = new RedPacketModifyReq();
                    redPacketUpdate.setPacketId(redPacketId);
                    redPacketUpdate.setTransferStatus(TransfertStatusEnum.TO_REFUND.getValue());
                    redPacketService.modifyRedPacketRecord(redPacketUpdate);
                    return ApiResponse.error(RedPacketErrorCode.TRANSFER_PROCESSING_ERROR);
                }
            }
        } catch (Throwable t) {
            LOGGER.error("ramadan red packet redis {} lock error", lockKey, t);
            return ApiResponse.error(RedPacketErrorCode.BONUS_NOT_AVAILABLE);
        } finally {
            // 释放锁
            RedisLockUtil.releaseLock(redisTemplate, lockKey, lockRequestId);
        }

        // 组装响应
        BonusRedPacketDeliveryResp deliveryResp = new BonusRedPacketDeliveryResp();
        deliveryResp.setContactType(req.getContactType());
        deliveryResp.setGroupId(groupId);
        deliveryResp.setRedPacketId(PacketIdUtil.encryptPacketId(redPacketId));
        return ApiResponse.succ(deliveryResp);
    }

    @Override
    public ApiResponse<BonusRedPacketDeliveryResp> createGroupAndDeliveryRedPacketBonus(Long uid, BonusRedPacketDeliveryReq req) {
        // 需要先校验PIN码，通过后再做建群和发红包的动作
        // 判断用户是否开CIF，PIN码是否正确，流程编排允许重复做一次
        ALResponse<AccountInfoResp> userRes = productService.getUserInfoFromCache(uid);
        AccountInfoResp userInfo = null;
        if (userRes.resultIsSuccess() && Objects.nonNull(userRes.getData())) {
            userInfo = userRes.getData();
            if (null == userInfo || !userInfo.getHasCa()) {
                return ApiResponse.error(ErrorCode.USER_NOT_OPEN_ACCOUNT);
            }

            // 校验PIN码是否正确
            VerifyPinReq pinReq = new VerifyPinReq();
            pinReq.setUid(uid);
            pinReq.setPin(req.getPin());
            pinReq.setEcifId(userInfo.getEcifId());
            ALResponse<Void> pinRes = userCenterService.comparePin(pinReq);
            if (!pinRes.resultIsSuccess()) {
                LOGGER.error("user {} enter invalid pin", uid);
                return ApiResponse.error(RedPacketErrorCode.USER_PIN_ERROR);
            }
        } else {
            LOGGER.error("user service invoke error uid {}", uid);
            return ApiResponse.error(ErrorCode.USER_NOT_FOUND);
        }

        // 创建群组
        LOGGER.info("uid {} create red packet group start...", uid);
        GroupAddReq groupReq = new GroupAddReq();
        groupReq.setPhoneList(req.getPhoneList());
        ApiResponse<GroupAddResp> groupResponse = groupManager.addGroup(uid, groupReq);
        LOGGER.info("uid {} create red packet group complete", uid);

        if (groupResponse.isSuccess() && Objects.nonNull(groupResponse.getData())) {
            String groupId = groupResponse.getData().getGroupId();
            req.setGroupId(groupId);
            // 返回斋月红包的发送结果
            ApiResponse<BonusRedPacketDeliveryResp> redPacketDeliveryResp = deliveryBonusRedPacket(RequestWrap.getUid(), req);
            return redPacketDeliveryResp;
        } else {
            // 将创建群的错误信息返回
            return ApiResponse.error(groupResponse.getErrCode());
        }
    }

    @Override
    public ApiResponse<RedPacketDeliveryResp> createGroupAndDeliveryRedPacket(Long uid, GroupRedPacketDeliveryV2Req req) {
        // 需要先校验PIN码，通过后再做建群和发红包的动作
        // 判断用户是否开CIF，PIN码是否正确，流程编排允许重复做一次
        ALResponse<AccountInfoResp> userRes = productService.getUserInfoFromCache(uid);
        AccountInfoResp userInfo = null;
        if (userRes.resultIsSuccess() && Objects.nonNull(userRes.getData())) {
            userInfo = userRes.getData();
            if (null == userInfo || !userInfo.getHasCa()) {
                return ApiResponse.error(ErrorCode.USER_NOT_OPEN_ACCOUNT);
            }

            // 校验PIN码是否正确
            VerifyPinReq pinReq = new VerifyPinReq();
            pinReq.setUid(uid);
            pinReq.setPin(req.getPin());
            pinReq.setEcifId(userInfo.getEcifId());
            ALResponse<Void> pinRes = userCenterService.comparePin(pinReq);
            if (!pinRes.resultIsSuccess()) {
                LOGGER.error("user {} enter invalid pin", uid);
                return ApiResponse.error(RedPacketErrorCode.USER_PIN_ERROR);
            }
        } else {
            LOGGER.error("user service invoke error uid {}", uid);
            return ApiResponse.error(ErrorCode.USER_NOT_FOUND);
        }

        // 创建群组
        LOGGER.info("uid {} create red packet group start...", uid);
        GroupAddReq groupReq = new GroupAddReq();
        groupReq.setPhoneList(req.getPhoneList());
        ApiResponse<GroupAddResp> groupResponse = groupManager.addGroup(uid, groupReq);
        LOGGER.info("uid {} create red packet group complete", uid);

        if (groupResponse.isSuccess() && Objects.nonNull(groupResponse.getData())) {
            String groupId = groupResponse.getData().getGroupId();
            req.setGroupId(groupId);
            // 返回斋月红包的发送结果
            ApiResponse<RedPacketDeliveryResp> redPacketDeliveryResp = deliveryRedPacketV2(RequestWrap.getUid(), req);
            return redPacketDeliveryResp;
        } else {
            // 将创建群的错误信息返回
            return ApiResponse.error(groupResponse.getErrCode());
        }
    }

    @Override
    public ApiResponse<RedPacketInfoQueryResp> getRedPacketInfo(RedPacketInfoQueryReq req) {
        Long packetId = req.getPacketId();
        Long uid = req.getUid();
        AtomicReference<RedPacketInfoQueryResp> resp = new AtomicReference<>(new RedPacketInfoQueryResp());
        long createTime = IdFactory.retrieveTimestampFromId(packetId);
        if (System.currentTimeMillis() - createTime < HISTORY_SECTION) {

            // 5天内的从DB里获取数据
            ALResponse<RedPacketInfoQueryResp> response = redPacketService.getRedPacketInfoById(req);
            resp.set(response.getData());
        } else {
            LocalDateTime time = LocalDateTime.ofInstant(Instant.ofEpochMilli(createTime), ZoneId.systemDefault());
            String year = String.valueOf(time.getYear());

            // 获取领取的红包金额
            SearchRsp<SearchRedPacketSendHit> esRedPackets = getEsRedPackets(packetId, null, null, year, 0, 1);
            if (CollectionUtils.isNotEmpty(esRedPackets.getHits())) {
                exchange2RedPacketInfoQueryResp(resp.get(), esRedPackets.getHits().get(0));
                SearchRsp<SearchRedPacketAcceptHit> esRedPacketDetails = getEsRedPacketDetails(packetId, uid, year, 0, 1);
                if (CollectionUtils.isNotEmpty(esRedPacketDetails.getHits())) {
                    resp.get().setClaimed(esRedPacketDetails.getHits().get(0).getAcceptedAmount());
                    resp.get().getInsideUsedAccountInfo().setTransferPacketDetailId(esRedPacketDetails.getHits().get(0).getTransferPacketDetailId());
                    resp.get().getInsideUsedAccountInfo().setAcceptedAccount(esRedPacketDetails.getHits().get(0).getAcceptedAccount());

                    // 红包已发放
                    if (PacketTransferStatusEnum.SUCCESS.getValue().equals(esRedPacketDetails.getHits().get(0).getDeliverStatus())) {
                        resp.get().setDeliverStatus(esRedPacketDetails.getHits().get(0).getDeliverStatus());
                    }
                }


                // 获取领取的奖励金金额
                SearchRsp<SearchBonusHit> esBonusAmount = getEsBonusAmount(packetId, uid, year);
                if (CollectionUtils.isNotEmpty(esBonusAmount.getHits())) {
                    resp.get().setBonusAmount(esBonusAmount.getHits().get(0).getBonusAmount());
                    resp.get().setBonusExpireTime(LocalDateTime.parse(esBonusAmount.getHits().get(0).getExpiredTime(), DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SSS"))
                            .atZone(ZoneId.systemDefault()).toInstant().toEpochMilli());
                }
            }
        }

        // 发送人信息
        Optional.ofNullable(imUserService.getUserProfile(resp.get().getUid()).getData())
                .ifPresent(u -> {
                    resp.get().setNickname(u.getNickName());
                    resp.get().setAvatar(u.getAvatar());
                    Optional.ofNullable(friendManager.getFriendDetails(uid, resp.get().getUid()))
                            .ifPresent(x -> resp.get().setRemark(x.getRemark()));
                });


        setGroupChatInfo(resp.get());
        setTransactionDetail(req.getUid(), resp.get());

        resp.get().setExternalPacketId(PacketIdUtil.encryptPacketId(packetId));
        return ApiResponse.succ(resp.get());
    }

    /**
     * @description: 设置红包群组信息
     */
    private void setGroupChatInfo(RedPacketInfoQueryResp redPacketInfoQueryResp) {
        Optional.ofNullable(redPacketInfoQueryResp).ifPresent(x -> {
            if (RedPacketTypeEnum.SINGLE.getValue().equals(redPacketInfoQueryResp.getPacketType())) {
                return;
            }

            if (!Objects.isNull(redPacketInfoQueryResp.getContactType())
                    && RedPacketSendTargetEnum.WHATSAPP.getValue().equals(redPacketInfoQueryResp.getContactType())) {
                ALResponse<Boolean> notCreateGroup = redPacketImService.isNotCreateGroup(redPacketInfoQueryResp.getPacketId());
                if (!notCreateGroup.resultIsSuccess() || notCreateGroup.getData()) {
                    x.setGroupCreated(false);
                }
            }

            if (x.isGroupCreated()) {
                try {
                    x.setGroupName(imGroupService.fetchGroupInfo(new GroupBaseRequest(redPacketInfoQueryResp.getGroupId(), redPacketInfoQueryResp.getUid()))
                            .getData().getName());
                } catch (Exception e) {
                    LOGGER.warn("Failed to fetch group info,groupId:{},uid:{}", redPacketInfoQueryResp.getGroupId(), redPacketInfoQueryResp.getUid());
                    x.setGroupName("Group chat");
                }
            }
        });
    }

    /**
     * 查询es 红包信息
     *
     * @param packetId
     * @param uid
     * @param from
     * @param size
     * @return
     */
    private SearchRsp<SearchRedPacketSendHit> getEsRedPackets(Long packetId, Long uid, Integer packetType, String year, int from, int size) {
        SearchReq searchReq4Send = new SearchReq();
        SearchFilter searchFilter = new SearchFilter();
        SearchFilter.RedPacketSend redPacketSend = new SearchFilter.RedPacketSend();
        redPacketSend.setPacketId(packetId);
        redPacketSend.setUid(uid);
        redPacketSend.setPacketType(packetType);
        searchFilter.setRedPacketSend(redPacketSend);
        searchReq4Send.setFilter(searchFilter);
        searchReq4Send.setOffset(from);
        searchReq4Send.setCount(size);
        searchReq4Send.setYear(year);
        return esRedPacketService.searchRedPacketSend(searchReq4Send);
    }

    /**
     * 获取单个奖励金金额
     *
     * @param packetId
     * @param uid
     * @return
     */
    private SearchRsp<SearchBonusHit> getEsBonusAmount(long packetId, Long uid, String year) {
        return getEsBonusAmount(new long[]{packetId}, uid, year);
    }

    /**
     * 获取多个红包的奖励金额
     *
     * @param packetIds
     * @param uid
     * @return
     */
    private SearchRsp<SearchBonusHit> getEsBonusAmount(long[] packetIds, Long uid, String year) {
        SearchReq req = new SearchReq();
        SearchFilter searchFilter44Accept = new SearchFilter();
        SearchFilter.RedPacketBonus packetBonus = new SearchFilter.RedPacketBonus();
        packetBonus.setPacketIds(packetIds);
        packetBonus.setUid(uid);
        searchFilter44Accept.setRedPacketBonus(packetBonus);
        req.setFilter(searchFilter44Accept);
        req.setYear(year);
        return esRedPacketService.searchRedPacketBonus(req);
    }

    /**
     * @param packetId
     * @param uid
     * @param year
     * @param from
     * @param size
     * @return
     */
    private SearchRsp<SearchRedPacketAcceptHit> getEsRedPacketDetails(Long packetId, Long uid, String year, int from, int size) {
        SearchReq searchReq4Accept = new SearchReq();
        SearchFilter searchFilter44Accept = new SearchFilter();
        SearchFilter.RedPacketAccept redPacketAccept = new SearchFilter.RedPacketAccept();
        redPacketAccept.setPacketId(packetId);
        redPacketAccept.setUid(uid);
        searchFilter44Accept.setRedPacketAccept(redPacketAccept);
        searchReq4Accept.setFilter(searchFilter44Accept);
        searchReq4Accept.setOffset(from);
        searchReq4Accept.setCount(size);
        searchReq4Accept.setYear(year);
        return esRedPacketService.searchRedPacketAccept(searchReq4Accept);
    }

    /**
     * 查询某一用户的红包领取记录，只会有一条记录
     *
     * @param packetId
     * @param uid
     * @return
     */
    private SearchRedPacketAcceptHit getEsRedPacketDetail(Long packetId, Long uid) {
        // 解析红包id，得到红包的创建时间和年份
        long redPacketCreateTime = IdFactory.retrieveTimestampFromId(packetId);
        LocalDateTime time = LocalDateTime.ofInstant(Instant.ofEpochMilli(redPacketCreateTime), ZoneId.systemDefault());
        String year = String.valueOf(time.getYear());

        SearchRsp<SearchRedPacketAcceptHit> esRedPacketDetails = getEsRedPacketDetails(packetId, uid, year, 0, 1);
        if (CollectionUtils.isNotEmpty(esRedPacketDetails.getHits())) {
            return esRedPacketDetails.getHits().get(0);
        }
        return null;
    }

    public RedPacketInfoQueryResp exchange2RedPacketInfoQueryResp(RedPacketInfoQueryResp resp, SearchRedPacketSendHit redPacket) {
        resp.setUid(redPacket.getUid());
        resp.setPacketType(redPacket.getPacketType());
        resp.setType(redPacket.getPacketAllocateType());
        resp.setBlessing(redPacket.getBlessingWords());
        resp.setAmount(redPacket.getTotalAmount());
        resp.setNumber(redPacket.getTotalQty());
        resp.setStatus(redPacket.getPacketStatus());
        //红包已发放
        resp.setDeliverStatus(1);
        resp.setAccepted(redPacket.getAcceptedQty());
        resp.setRemainAmount(redPacket.getTotalAmount().subtract(redPacket.getAcceptTotalAmount()));
        resp.setClaimed(null);
        resp.getInsideUsedAccountInfo().setTransferPacketId(redPacket.getTransferPacketId());
        resp.getInsideUsedAccountInfo().setRefundTraxId(redPacket.getRefundTraxId());
        resp.getInsideUsedAccountInfo().setAwardAccount(redPacket.getAwardAccount());
        resp.getInsideUsedAccountInfo().setEncryption(true);
        resp.setPacketId(redPacket.getPacketId());
        if (redPacket.getPacketStatus() == 1) {
            DateTimeFormatter df = DateTimeFormatter.ofPattern(DateTimeUtil.Pattern.YEAR_TO_MILLIS_WITH_STRIKE.getFormat());
            resp.setTook(Duration.between(LocalDateTime.parse(redPacket.getCreateTime(), df), LocalDateTime.parse(redPacket.getPacketFinishTime(), df)).toMillis() / 1000L);
        }

        resp.setContactType(redPacket.getContactType());
        resp.setGroupId(redPacket.getAcceptScope());

        return resp;
    }


    @Override
    public ApiResponse<RedPacketDetailQueryResp> getRedPacketDetailList(RedPacketDetailQueryReq req) {
        Long packetId = req.getPacketId();
        RedPacketDetailQueryResp resp = new RedPacketDetailQueryResp();

        // 超过5d查询ES
        long createTime = IdFactory.retrieveTimestampFromId(packetId);
        if (System.currentTimeMillis() - createTime > HISTORY_SECTION) {
            LocalDateTime time = LocalDateTime.ofInstant(Instant.ofEpochMilli(createTime), ZoneId.systemDefault());
            String year = String.valueOf(time.getYear());
            // 领取明细列表
            SearchRsp<SearchRedPacketAcceptHit> esRedPacketDetails = getEsRedPacketDetails(packetId, null, year,
                    (req.getCurrentPage() - 1) * req.getPageSize(), req.getPageSize());

            // 奖励金列表
            Map<Long, BigDecimal> bonusMap = getEsBonusAmount(packetId, null, year)
                    .getHits().stream()
                    .collect(Collectors.toMap(SearchBonusHit::getAcceptedUid, SearchBonusHit::getBonusAmount));
            if (CollectionUtils.isNotEmpty(esRedPacketDetails.getHits())) {
                List<RedPacketDetailQueryResp.ReceiveDetail> collect = esRedPacketDetails.getHits().stream().map(e -> {
                    RedPacketDetailQueryResp.ReceiveDetail detail = RedPacketDetailQueryResp.buildReceiveDetail();
                    detail.setUid(e.getAcceptedUid());
                    detail.setAmount(e.getAcceptedAmount());
                    DateTimeFormatter df = DateTimeFormatter.ofPattern(DateTimeUtil.Pattern.YEAR_TO_MILLIS_WITH_STRIKE.getFormat());
                    detail.setAcceptedTime(LocalDateTime.parse(e.getAcceptedTime(), df).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli());
                    detail.setOptimum(e.getIsOptimum() == 1);
                    if (!Objects.isNull(bonusMap))
                        detail.setBonusAmount(Optional.ofNullable(bonusMap.get(detail.getUid())).orElse(BigDecimal.ZERO));
                    return detail;
                }).collect(Collectors.toList());
                resp.setList(collect);

                // 添加用户信息
                Map<Long, UserProfileResp> userProfiles = imUserService.getUserProfiles(resp.getList().stream()
                        .map(r -> r.getUid())
                        .collect(Collectors.toList()))
                        .getData().stream()
                        .collect(Collectors.toMap(UserProfileResp::getUid, u -> u));
                resp.getList().forEach(x -> {
                    x.setAvatar(userProfiles.get(x.getUid()).getAvatar());
                    x.setNickname(userProfiles.get(x.getUid()).getNickName());
                });
                resp.setCurrentPage(req.getCurrentPage());
                resp.setPages(((int) esRedPacketDetails.getTotal() + req.getPageSize() - 1) / req.getPageSize());
                resp.setHasMore(!Objects.equals(req.getCurrentPage(), resp.getPages()));
                resp.setTotal(esRedPacketDetails.getTotal());
                resp.setPageSize(req.getPageSize());
            }
        } else {
            ALResponse<RedPacketDetailQueryResp> response = redPacketService.getRedPacketDetailList(req);
            resp = response.getData();
        }

        // 如果结果为空，大概率是归档或是未有领取记录，看如何处理TODO
        if (com.amazonaws.util.CollectionUtils.isNullOrEmpty(resp.getList())) {
            resp.setHasMore(false);
            resp.setCurrentPage(req.getCurrentPage());
            resp.setPageSize(req.getPageSize());
            resp.setTotal(0L);
            resp.setTotal(0L);
            resp.setList(new ArrayList<>(0));
        }
        List<Long> receivers = CollectionUtils.emptyIfNull(resp.getList())
                .stream().map(RedPacketDetailQueryResp.ReceiveDetail::getUid)
                .filter(receiver -> !Objects.equals(receiver, RequestWrap.getUid()))
                .collect(Collectors.toList());
        if (CollectionUtils.isNotEmpty(receivers)) {
            RedPacketDetailQueryResp finalResp = resp;
            CollectionUtils.emptyIfNull(friendManager.getFriendDetails(RequestWrap.getUid(), receivers))
                    .forEach(x -> finalResp.getList().stream().filter(y -> Objects.equals(x.getUid(), y.getUid()))
                            .findAny().ifPresent(matched -> matched.setRemark(x.getRemark())));
        }
        return ApiResponse.succ(resp);
    }

    /**
     * @description: 拆红包
     * @author: zouxy@akulaku.com
     * @date: 2022/1/17
     */
    @Override
    public ApiResponse<?> openRedPacket(RedPacketBasicReq req) {
        if (setOpenRedPacketResultCacheToPending(req.getUid(), req.getPacketId())) {

            boolean added = requestEnqueue(req.getPacketId(), req.getUid(), req.getSource());
            if (!added) {
                removeOpenRedPacketResultCache(req.getUid(), req.getPacketId());
                return ApiResponse.error(RedPacketErrorCode.REQUEST_EXCEEDED);
            }
        }

        return ApiResponse.succ();
    }

    @Override
    public ApiResponse<RedPacketStatusQueryResp> getRedPacketStatus4Grab(RedPacketStatusQueryReq req) {
        Preconditions.checkArgument(Objects.nonNull(req.getUid()));
        RedPacketStatusQueryResp resp = new RedPacketStatusQueryResp();
        Long packetId = req.getPacketId(), uid = req.getUid();
        long createTime = IdFactory.retrieveTimestampFromId(packetId);
        Integer redPacketStatus = Optional.ofNullable(redisManager.get(RedisKeys.RED_PACKET_STATUS, packetId, Integer.class))
                .orElseGet(() -> {
                    Integer status = null;
                    // 超过30天查询ES
                    if (System.currentTimeMillis() - createTime >= DB_ARCHIVE) {
                        LOGGER.info("user {} obtain red packet {} info record from es", uid, packetId);

                        LocalDateTime time = LocalDateTime.ofInstant(Instant.ofEpochMilli(createTime), ZoneId.systemDefault());
                        String year = String.valueOf(time.getYear());

                        // 获取红包发送记录对象
                        SearchRedPacketSendHit redPacketHit = esRedPacketService.redPacketSendDetail(year, packetId);
                        if (null != redPacketHit) {
                            LOGGER.info("user {} obtain red packet {} info record from es success", uid, packetId);
                            status = redPacketHit.getPacketStatus();
                        }
                    } else {
                        // 30天内从数据库里获取
                        status = redPacketService.getRedPacketStatus(packetId).getData();
                    }

                    // 防止缓存淘汰，刷新到缓存，用于领红包流程
                    if (!Objects.isNull(status)) {
                        if (isStatusKeyExpire(createTime, status)) {
                            status = PacketStatusEnum.EXPIRED.getValue();
                        }
                        redisManager.set(RedisKeys.RED_PACKET_STATUS, packetId, status, 24L, TimeUnit.HOURS);
                    }
                    return status;
                });
        LOGGER.info("redPacketStatus = {}, req = {}", redPacketStatus, req);
        if (Objects.isNull(redPacketStatus)) {
            LOGGER.error("[getRedPacketStatus] result is empty, packetId = {}", packetId);
            return ApiResponse.succ(resp);
        }

        RedPacketResultResp userRedStatus = Optional.ofNullable(redisManager.get(RedisKeys.RED_PACKET_USER_RESULT,
                packetId.toString() + "_" + uid.toString(), RedPacketResultResp.class))
                .orElseGet(() -> {

                    // 超过30天查询ES
                    if (System.currentTimeMillis() - createTime >= DB_ARCHIVE) {
                        LOGGER.info("user {} obtain red packet {} accepted record from es", uid, packetId);
                        SearchRedPacketAcceptHit redPacketAcceptHit = getEsRedPacketDetail(packetId, uid);
                        if (null != redPacketAcceptHit) {
                            LOGGER.info("user {} obtain red packet {} accepted record from es success", uid, packetId);
                            RedPacketResultResp resultResp = new RedPacketResultResp();
                            resultResp.setResult(redPacketAcceptHit.getAcceptedStatus());
                            resultResp.setAmount(redPacketAcceptHit.getAcceptedAmount().longValue());
                            return resultResp;
                        }
                        LOGGER.info("user {} obtain red packet {} accepted record from es error", uid, packetId);
                        return null;
                    }

                    // 超过23h才查询DB
                    if (System.currentTimeMillis() - createTime > CACHE_FORWARD_EXPIRE_SECTION) {
                        return redPacketService.getUserRedPacketStatus(packetId, uid).getData();
                    }
                    return null;
                });

        // 如果不可抢则直接返回不可抢
        if (!Objects.isNull(userRedStatus) && Objects.equals(OpenRedPacketResultEnum.DENY.getValue(), userRedStatus.getResult())) {
            resp.setStatus(GrabRedPacketEnum.DENY.getValue());
            return ApiResponse.succ(resp);
        }

        // 定时任务更新过期状态有延迟
        if (isStatusKeyExpire(createTime, redPacketStatus)) {
            redPacketStatus = PacketStatusEnum.EXPIRED.getValue();
        }

        // 红包可领取状态
        if (Objects.equals(redPacketStatus, PacketStatusEnum.AVAILABLE.getValue())) {
            if (unclaimedRedPacket(userRedStatus)) {
                resp.setStatus(GrabRedPacketEnum.AVAILABLE.getValue());
            } else {
                resp.setStatus(GrabRedPacketEnum.ACQUIRED.getValue());
                resp.setAmount(BigDecimal.valueOf(userRedStatus.getAmount()));
            }

            // 红包已领完状态
        } else if (Objects.equals(redPacketStatus, PacketStatusEnum.CLAIMED.getValue())) {
            if (unclaimedRedPacket(userRedStatus)) {
                resp.setStatus(GrabRedPacketEnum.CLAIMED.getValue());
            } else {
                resp.setStatus(GrabRedPacketEnum.ACQUIRED.getValue());
                resp.setAmount(BigDecimal.valueOf(userRedStatus.getAmount()));
            }

            // 红包已过期状态
        } else if (Objects.equals(redPacketStatus, PacketStatusEnum.EXPIRED.getValue())) {
            if (unclaimedRedPacket(userRedStatus)) {
                resp.setStatus(GrabRedPacketEnum.EXPIRED.getValue());
            } else {
                resp.setStatus(GrabRedPacketEnum.ACQUIRED.getValue());
                resp.setAmount(BigDecimal.valueOf(userRedStatus.getAmount()));
            }
        } else {
            // 可能未查询到结果  todo
            LOGGER.error("[getUserRedPacketStatus] result is empty, packetId = {}", packetId);
        }

        return ApiResponse.succ(resp);
    }

    /**
     * 红包状态是否已经失效
     *
     * @param createTime
     * @param status
     * @return
     */
    private boolean isStatusKeyExpire(long createTime, Integer status) {
        return System.currentTimeMillis() - createTime >= CACHE_EXPIRE_SECTION && status.equals(PacketStatusEnum.AVAILABLE.getValue());
    }

    /**
     * 是否领取到红包
     *
     * @param userRedPacketStatus
     * @return
     */
    boolean unclaimedRedPacket(RedPacketResultResp userRedPacketStatus) {
        return userRedPacketStatus == null
                || userRedPacketStatus.getResult() == null || userRedPacketStatus.getResult() == 0
                || userRedPacketStatus.getAmount() == null || userRedPacketStatus.getAmount() <= 0L;
    }

    @Override
    public ApiResponse<ReceivedStatisticsQueryResp> getReceivedStatistics(ReceivedStatisticsQueryReq req) {
        return ApiResponse.wapRpcResult(redPacketService.getReceivedStatistics(req));
    }

    @Override
    public ApiResponse<RedPacketReceivedQueryResp> getRedPacketReceivedList(RedPacketReceivedQueryReq req) {
        Long uid = req.getUid();
        RedPacketReceivedQueryResp resp = new RedPacketReceivedQueryResp();
        String year = StringUtils.isBlank(req.getPacketYear()) ? String.valueOf(LocalDateTime.now().getYear()) : req.getPacketYear();
        SearchRsp<SearchRedPacketAcceptHit> esRedPacketDetails = getEsRedPacketDetails(null, uid, year, (req.getCurrentPage() - 1) * req.getPageSize(), req.getPageSize());

        if (CollectionUtils.isNotEmpty(esRedPacketDetails.getHits())) {

            // 奖励金列表
            Map<Long, BigDecimal> bonusMap = getEsBonusAmount(esRedPacketDetails.getHits().stream()
                    .map(SearchRedPacketAcceptHit::getPacketId)
                    .mapToLong(p -> p.longValue()).toArray(), req.getUid(), req.getPacketYear())
                    .getHits().stream()
                    .collect(Collectors.toMap(SearchBonusHit::getPacketId, SearchBonusHit::getBonusAmount));
            resp.setList(esRedPacketDetails.getHits().stream()
                    .map(e -> exchangeRedPacketDetail2RedPacketReceived(e, bonusMap))
                    .collect(Collectors.toList()));

            // 添加用户信息
            Map<Long, UserProfileResp> userProfiles = imUserService.getUserProfiles(resp.getList().stream()
                    .map(r -> r.getUid())
                    .collect(Collectors.toList()))
                    .getData().stream()
                    .collect(Collectors.toMap(UserProfileResp::getUid, u -> u));
            resp.getList().forEach(x -> {
                x.setAvatar(userProfiles.get(x.getUid()).getAvatar());
                x.setNickname(userProfiles.get(x.getUid()).getNickName());
            });
            resp.setCurrentPage(req.getCurrentPage());
            resp.setPages(((int) esRedPacketDetails.getTotal() + req.getPageSize() - 1) / req.getPageSize());
            resp.setHasMore(!req.getCurrentPage().equals(resp.getPages()));
            resp.setTotal(esRedPacketDetails.getTotal());
            resp.setPageSize(req.getPageSize());

            // remark信息
            List<Long> sends = CollectionUtils.emptyIfNull(resp.getList())
                    .stream().map(RedPacketReceivedQueryResp.RedPacketReceived::getUid)
                    .filter(sender -> !Objects.equals(req.getUid(), sender))
                    .collect(Collectors.toList());
            LOGGER.info("sends = {}", sends);
            if (CollectionUtils.isNotEmpty(sends)) {
                CollectionUtils.emptyIfNull(friendManager.getFriendDetails(req.getUid(), sends))
                        .forEach(x -> resp.getList().stream().filter(y -> Objects.equals(x.getUid(), y.getUid()))
                                .findAny().ifPresent(matched -> matched.setRemark(x.getRemark())));
            }
        } else {
            resp.setHasMore(false);
            resp.setCurrentPage(req.getCurrentPage());
            resp.setPageSize(req.getPageSize());
            resp.setTotal(0L);
            resp.setTotal(0L);
            resp.setList(new ArrayList<>(0));
        }
        return ApiResponse.succ(resp);
    }

    public RedPacketReceivedQueryResp.RedPacketReceived exchangeRedPacketDetail2RedPacketReceived(SearchRedPacketAcceptHit hit, Map<Long, BigDecimal> bonusMap) {
        RedPacketReceivedQueryResp.RedPacketReceived packetReceived = RedPacketReceivedQueryResp.buildRedPacketReceived();
        packetReceived.setPacketId(hit.getPacketId().toString());
        packetReceived.setAmount(hit.getAcceptedAmount());
        DateTimeFormatter df = DateTimeFormatter.ofPattern(DateTimeUtil.Pattern.YEAR_TO_MILLIS_WITH_STRIKE.getFormat());
        packetReceived.setAcceptedTime(LocalDateTime.parse(hit.getAcceptedTime(), df).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli());
        packetReceived.setOptimum(hit.getIsOptimum() == 1);
        packetReceived.setType(hit.getPacketAllocateType());
        packetReceived.setUid(hit.getOwnerUid());
        packetReceived.setPacketType(hit.getPacketType());
        Optional.ofNullable(bonusMap)
                .ifPresent(b -> {
                    packetReceived.setBonusAmount(Optional.ofNullable(bonusMap.get(hit.getPacketId())).orElse(BigDecimal.ZERO));
                });
        return packetReceived;
    }

    @Override
    public ApiResponse<SendOutStatisticsQueryResp> getSendOutStatistics(SendOutStatisticsQueryReq req) {
        return ApiResponse.wapRpcResult(redPacketService.getSendOutStatistics(req));
    }

    @Override
    public ApiResponse<SendOutRedPacketListQueryResp> getSendOutRedPacketList(SendOutRedPacketListQueryReq req) {
        Long uid = req.getUid();
        SendOutRedPacketListQueryResp resp = new SendOutRedPacketListQueryResp();
        String year = StringUtils.isBlank(req.getPacketYear()) ? String.valueOf(LocalDateTime.now().getYear()) : req.getPacketYear();
        SearchRsp<SearchRedPacketSendHit> esRedPackets = getEsRedPackets(null, uid, null, year,
                (req.getCurrentPage() - 1) * req.getPageSize(), req.getPageSize());
        if (CollectionUtils.isNotEmpty(esRedPackets.getHits())) {
            resp.setList(esRedPackets.getHits().stream()
                    .map(RedPacketManagerImpl::exchangeRedPacket2SendOutRedPacket)
                    .collect(Collectors.toList()));
            resp.setCurrentPage(req.getCurrentPage());
            resp.setPages(((int) esRedPackets.getTotal() + req.getPageSize() - 1) / req.getPageSize());
            resp.setHasMore(!Objects.equals(req.getCurrentPage(), resp.getPages()));
            resp.setTotal(esRedPackets.getTotal());
            resp.setPageSize(req.getPageSize());
        } else {
            resp.setHasMore(false);
            resp.setCurrentPage(req.getCurrentPage());
            resp.setPageSize(req.getPageSize());
            resp.setTotal(0L);
            resp.setTotal(0L);
            resp.setList(new ArrayList<>(0));
        }
        return ApiResponse.succ(resp);
    }

    @Override
    public ApiResponse<Void> deliverySingleRedPacket(SingleRedPacketDeliveryReq req) {
        Long senderUid = req.getSenderUid();
        ALResponse<AccountInfoResp> userRes = productService.getUserInfoFromCache(senderUid);

        // 1、前置校验
        ApiResponse<Void> checkResp = redPacketBiz.deliverySinglePreCheck(req, userRes.getData());
        if (!checkResp.isSuccess()) {
            return checkResp;
        }

        // 2、生成红包信息记录
        Long redPacketId = IdFactory.getId();
        ApiResponse<RedPacketResp> saveRedPacketResp = redPacketBiz.saveRedPacketRecord(req, redPacketId, userRes.getData().getCustomerName());
        if (!saveRedPacketResp.isSuccess()) {
            return ApiResponse.error(saveRedPacketResp.getErrCode());
        }


        // 3、调用转账接口
        OpenTransferReq openTransferReq = new OpenTransferReq();
        openTransferReq.setPin(req.getPin());
        openTransferReq.setUid(req.getSenderUid());
        openTransferReq.setTransferAmount(req.getAmount());
        openTransferReq.setSettlementAccount(req.getAwardAccount());
        openTransferReq.setExternalTraxId(String.valueOf(redPacketId));
        openTransferReq.setTraxIdSource(TransferTraxIdSourceEnum.LIVECHAT_REDPKG_TRANSFER.toValue());
        openTransferReq.setAppId(redPacketAppId);
        ALResponse<OpenTransferResp> transferResp = null;
        LOGGER.info("single red packet transfer req = {}", openTransferReq);
        try {
            transferResp = transferService.transferByExternalTraxId(openTransferReq);
        } catch (Exception e) {
            LOGGER.error("call Icore transfer interface fail, req = {}, e = {}", req, e.getMessage());
            // 结果未知，更新红包信息为待退款
        }
        LOGGER.info("single red packet transfer resp = {}", transferResp);

        // 4、转账结果处理
        return resultHandler.handleRedPacketTransferResult(transferResp, req, saveRedPacketResp.getData());
    }

    @Override
    public ApiResponse<Void> deliverySingleRedPacketV2(SingleRedPacketDeliveryV2Req req) {
        // 取acceptBncAccount，查询用户，转换成uid，然后复用原来的方法
        String acceptUserAccount = req.getAcceptBncAccount();
        if (StringUtils.isBlank(acceptUserAccount)) {
            LOGGER.error("user {} acceptUserAccount is null", req.getSenderUid());
            return ApiResponse.error(ErrorCode.USER_NOT_FOUND);
        }

        ALResponse<UserProfileResp> acceptorInfo = imUserService.getUserProfileByAccount(acceptUserAccount);
        if (Objects.isNull(acceptorInfo) || Objects.isNull(acceptorInfo.getData()) || !acceptorInfo.getData().getHasEcif()) {
            LOGGER.error("acceptUserAccount {} obtain UserProfileResp error", acceptUserAccount);
            return ApiResponse.error(ErrorCode.USER_NOT_OPEN_ACCOUNT);
        }

        // 拷贝属性
        SingleRedPacketDeliveryReq deliveryReq = new SingleRedPacketDeliveryReq();
        BeanUtils.copyProperties(req, deliveryReq);

        deliveryReq.setAcceptUid(acceptorInfo.getData().getUid());

        // 继续调用原有的逻辑
        return deliverySingleRedPacket(deliveryReq);
    }

    @Override
    public ApiResponse<?> openSingleRedPacket(RedPacketBasicReq req) {

        if (Instant.now().minus(24L, ChronoUnit.HOURS).toEpochMilli()
                - IdFactory.retrieveTimestampFromId(req.getPacketId()) > 0) {
            return ApiResponse.succ();
        }

        if (redisManager.isExist(RedisKeys.RED_PACKET_USER_RESULT + req.getPacketId() + "_", req.getUid())) {
            return ApiResponse.succ();
        }

        if (setOpenRedPacketResultCacheToPending(req.getUid(), req.getPacketId())) {
            if (!sendOpenRedPacketMessage(req.getUid(), req.getPacketId(), req.getSource())) {
                resendOpenRedPacketMessageAsync(req.getUid(), req.getPacketId(), req.getSource());
            }
        }

        return ApiResponse.succ();
    }

    @Override
    public ApiResponse<ToBeExpireRedPacketQueryResp> searchToBeExpireRedPacket(ToBeExpireRedPacketQueryReq req) {
        return ApiResponse.wapRpcResult(redPacketService.searchToBeExpireRedPacket(req));
    }

    @Override
    public ApiResponse<RedPacketFinishedQueryResp> getNotFinishRedPacket(RedPacketFinishedQueryReq req) {
        Preconditions.checkArgument(Objects.nonNull(req.getUid()));
        Preconditions.checkArgument(Objects.nonNull(req.getGroupId()));
        return ApiResponse.wapRpcResult(redPacketService.getNotFinishRedPacket(req));
    }

    @Override
    public ApiResponse<ExternalRedPacketDetailResp> getRedPacketDetail(Long packetId) {
        RedPacketInfoQueryReq req = new RedPacketInfoQueryReq();
        req.setPacketId(packetId);
        req.setUid(null);
        ExternalRedPacketDetailResp externalRedPacketDetailResp = new ExternalRedPacketDetailResp();
        ALResponse<RedPacketInfoQueryResp> redPacketResponse;
        try {
            redPacketResponse = redPacketService.getRedPacketInfoById(req);
            if (Objects.nonNull(redPacketResponse) && redPacketResponse.resultIsSuccess()) {
                BeanUtils.copyProperties(redPacketResponse.getData(), externalRedPacketDetailResp);
            }

            setGroupId(redPacketResponse.getData(), externalRedPacketDetailResp);

            // 发送人信息
            Optional.ofNullable(imUserService.getUserProfile(redPacketResponse.getData().getUid()).getData())
                    .ifPresent(u -> {
                        externalRedPacketDetailResp.setNickname(u.getNickName());
                        externalRedPacketDetailResp.setAvatar(u.getAvatar());
                    });
        } catch (Exception ignored) {
        }

        return ApiResponse.succ(externalRedPacketDetailResp);
    }

    @Override
    public ApiResponse<RedPacketSendOutList4ActivityWebResp> getRedPacketSendOutList4ActivityWebResp(RedPacketSendOutList4ActivityWebReq req) {

        // 活动启停时间
        LotteryTemplateQuery templateQuery = new LotteryTemplateQuery();
        templateQuery.setActivityId(ActivityIdEnum.RED_PACKET_BONUS.getActivityId());
        ALResponse<LotteryTemplateConfigResp> activityResp = lotteryQueryService.queryConfigByActivityId(templateQuery);
        String activityStartTime = DateTimeUtil.format(DateTimeUtil.timestampToDate(activityResp.getData().getActivityStartTimestamp()),
                DateTimeUtil.Pattern.YEAR_TO_MILLIS_WITH_STRIKE);
        String activityEndTime = DateTimeUtil.format(DateTimeUtil.timestampToDate(activityResp.getData().getActivityEndTimestamp()),
                DateTimeUtil.Pattern.YEAR_TO_MILLIS_WITH_STRIKE);
        Long uid = req.getUid();
        RedPacketSendOutList4ActivityWebResp resp = new RedPacketSendOutList4ActivityWebResp();
        String year = StringUtils.isBlank(req.getPacketYear()) ? String.valueOf(LocalDateTime.now().getYear()) : req.getPacketYear();
        SearchRsp<SearchRedPacketSendHit> esRedPackets = esRedPacketService.searchRedPacketSend(new SearchReq()
                .setYear(year)
                .setOffset((req.getCurrentPage() - 1) * req.getPageSize())
                .setCount(req.getPageSize())
                .setFilter(new SearchFilter()
                        .setRedPacketSend(new SearchFilter.RedPacketSend()
                                .setUid(uid)
                                .setPacketType(1)
                                .setStartTime(activityStartTime)
                                .setEndTime(activityEndTime)
                        )));
        if (CollectionUtils.isEmpty(esRedPackets.getHits())) {
            resp.setHasMore(false);
            resp.setCurrentPage(req.getCurrentPage());
            resp.setPageSize(req.getPageSize());
            resp.setTotal(0L);
            resp.setTotal(0L);
            resp.setList(new ArrayList<>(0));
            return ApiResponse.succ(resp);
        }
        resp.setList(esRedPackets.getHits().stream()
                .map(e -> generateSendOutRedPacket4ActivityWeb(e))
                .collect(Collectors.toList()));
        resp.setCurrentPage(req.getCurrentPage());
        resp.setPages(((int) esRedPackets.getTotal() + req.getPageSize() - 1) / req.getPageSize());
        resp.setHasMore(!Objects.equals(req.getCurrentPage(), resp.getPages()));
        resp.setTotal(esRedPackets.getTotal());
        resp.setPageSize(req.getPageSize());
        return ApiResponse.succ(resp);
    }

    @Override
    public ApiResponse<RedPacketReceivedQueryResp> getRedPacketAcceptedList4ActivityWebResp(RedPacketReceivedQueryReq req) {
        LOGGER.info("getRedPacketAcceptedList4ActivityWebResp req = {}", req);

        // 活动启停时间
        LotteryTemplateQuery templateQuery = new LotteryTemplateQuery();
        templateQuery.setActivityId(ActivityIdEnum.RED_PACKET_BONUS.getActivityId());
        ALResponse<LotteryTemplateConfigResp> activityResp = lotteryQueryService.queryConfigByActivityId(templateQuery);
        String activityStartTime = DateTimeUtil.format(DateTimeUtil.timestampToDate(activityResp.getData().getActivityStartTimestamp()),
                DateTimeUtil.Pattern.YEAR_TO_MILLIS_WITH_STRIKE);
        String activityEndTime = DateTimeUtil.format(DateTimeUtil.timestampToDate(activityResp.getData().getActivityEndTimestamp()),
                DateTimeUtil.Pattern.YEAR_TO_MILLIS_WITH_STRIKE);
        RedPacketReceivedQueryResp resp = new RedPacketReceivedQueryResp();
        String year = StringUtils.isBlank(req.getPacketYear()) ? String.valueOf(LocalDateTime.now().getYear()) : req.getPacketYear();
        SearchRsp<SearchRedPacketAcceptHit> searchResp = esRedPacketService.searchRedPacketAccept(new SearchReq()
                .setYear(year)
                .setOffset((req.getCurrentPage() - 1) * req.getPageSize())
                .setCount(req.getPageSize())
                .setFilter(new SearchFilter()
                        .setRedPacketAccept(new SearchFilter.RedPacketAccept()
                                .setUid(req.getUid())
                                .setStartTime(activityStartTime)
                                .setEndTime(activityEndTime)
                        )));
        if (CollectionUtils.isEmpty(searchResp.getHits())) {
            resp.setHasMore(false);
            resp.setCurrentPage(req.getCurrentPage());
            resp.setPageSize(req.getPageSize());
            resp.setTotal(0L);
            resp.setTotal(0L);
            resp.setList(new ArrayList<>(0));
            return ApiResponse.succ(resp);
        }

        // 奖励金列表
        Map<Long, BigDecimal> bonusMap = getEsBonusAmount(searchResp.getHits().stream()
                .map(SearchRedPacketAcceptHit::getPacketId)
                .mapToLong(p -> p.longValue()).toArray(), req.getUid(), req.getPacketYear())
                .getHits().stream()
                .collect(Collectors.toMap(SearchBonusHit::getPacketId, SearchBonusHit::getBonusAmount));
        resp.setList(searchResp.getHits().stream()
                .map(e -> exchangeRedPacketDetail2RedPacketReceived(e, bonusMap))
                .collect(Collectors.toList()));

        // 添加用户信息
        Map<Long, UserProfileResp> userProfiles = imUserService.getUserProfiles(resp.getList().stream()
                .map(r -> r.getUid())
                .collect(Collectors.toList()))
                .getData().stream()
                .collect(Collectors.toMap(UserProfileResp::getUid, u -> u));
        resp.getList().forEach(x -> {
            x.setAvatar(userProfiles.get(x.getUid()).getAvatar());
            x.setNickname(userProfiles.get(x.getUid()).getNickName());
        });
        resp.setCurrentPage(req.getCurrentPage());
        resp.setPages(((int) searchResp.getTotal() + req.getPageSize() - 1) / req.getPageSize());
        resp.setHasMore(!req.getCurrentPage().equals(resp.getPages()));
        resp.setTotal(searchResp.getTotal());
        resp.setPageSize(req.getPageSize());

        // remark信息
        List<Long> sends = CollectionUtils.emptyIfNull(resp.getList())
                .stream().map(RedPacketReceivedQueryResp.RedPacketReceived::getUid)
                .filter(sender -> !Objects.equals(req.getUid(), sender))
                .collect(Collectors.toList());
        if (CollectionUtils.isNotEmpty(sends)) {
            CollectionUtils.emptyIfNull(friendManager.getFriendDetails(req.getUid(), sends))
                    .forEach(x -> resp.getList().stream().filter(y -> Objects.equals(x.getUid(), y.getUid()))
                            .findAny().ifPresent(matched -> matched.setRemark(x.getRemark())));
        }
        return ApiResponse.succ(resp);
    }

    public static SendOutRedPacketListQueryResp.SendOutRedPacket exchangeRedPacket2SendOutRedPacket(SearchRedPacketSendHit redPacket) {
        SendOutRedPacketListQueryResp.SendOutRedPacket sendOutRedPacket = SendOutRedPacketListQueryResp.buildSendOutRedPacket();
        sendOutRedPacket.setPacketId(redPacket.getPacketId());
        sendOutRedPacket.setAccepted(redPacket.getAcceptedQty());
        sendOutRedPacket.setNumber(redPacket.getTotalQty());
        DateTimeFormatter df = DateTimeFormatter.ofPattern(DateTimeUtil.Pattern.YEAR_TO_MILLIS_WITH_STRIKE.getFormat());
        sendOutRedPacket.setCreatedTime(LocalDateTime.parse(redPacket.getCreateTime(), df).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli());
        sendOutRedPacket.setStatus(redPacket.getPacketStatus());
        sendOutRedPacket.setType(redPacket.getPacketAllocateType());
        sendOutRedPacket.setAmount(redPacket.getTotalAmount());
        Optional.ofNullable(redPacket.getTotalBonus()).ifPresent(e -> {
            sendOutRedPacket.setAmount(redPacket.getTotalAmount().subtract(e));
        });
        sendOutRedPacket.setPacketType(redPacket.getPacketType());
        sendOutRedPacket.setAcceptedTotalBonus(Optional.ofNullable(redPacket.getAcceptedTotalBonus()).orElse(BigDecimal.ZERO));
        return sendOutRedPacket;
    }

    public RedPacketSendOutList4ActivityWebResp.SendOutRedPacket4ActivityWeb generateSendOutRedPacket4ActivityWeb(SearchRedPacketSendHit redPacket) {
        RedPacketSendOutList4ActivityWebResp.SendOutRedPacket4ActivityWeb sendOutRedPacket = RedPacketSendOutList4ActivityWebResp.buildSendOutRedPacket();
        sendOutRedPacket.setPacketId(redPacket.getPacketId().toString());
        sendOutRedPacket.setAccepted(redPacket.getAcceptedQty());
        sendOutRedPacket.setNumber(redPacket.getTotalQty());
        sendOutRedPacket.setStatus(redPacket.getPacketStatus());
        sendOutRedPacket.setType(redPacket.getPacketAllocateType());
        sendOutRedPacket.setAmount(redPacket.getTotalAmount().subtract(redPacket.getTotalBonus()));
        sendOutRedPacket.setPacketType(redPacket.getPacketType());
        sendOutRedPacket.setAcceptedTotalBonus(Optional.ofNullable(redPacket.getAcceptedTotalBonus()).orElse(BigDecimal.ZERO));
        sendOutRedPacket.setGroupId(redPacket.getAcceptScope());
        if (!Objects.isNull(redPacket.getContactType()) && RedPacketSendTargetEnum.WHATSAPP.getValue().equals(redPacket.getContactType())) {
            ALResponse<Boolean> notCreateGroup = redPacketImService.isNotCreateGroup(redPacket.getPacketId());
            if (!notCreateGroup.resultIsSuccess() || notCreateGroup.getData()) {
                sendOutRedPacket.setGroupCreated(false);
            }
        }
        LocalDateTime createTime = DateTimeUtil.parseToLocalDateTime(redPacket.getCreateTime(), DateTimeUtil.Pattern.YEAR_TO_MILLIS_WITH_STRIKE);
        LocalDateTime pastDay = createTime.plus(1, ChronoUnit.DAYS);
        LocalDateTime now = LocalDateTime.now();
        if (PacketStatusEnum.AVAILABLE.getValue().equals(sendOutRedPacket.getStatus()) && pastDay.isAfter(now)) {
            sendOutRedPacket.setExpired_interval(DateTimeUtil.format2HHmm(now, pastDay));
        } else if (PacketStatusEnum.AVAILABLE.getValue().equals(sendOutRedPacket.getStatus()) && pastDay.isBefore(now)) {
            sendOutRedPacket.setStatus(PacketStatusEnum.EXPIRED.getValue());
        }
        sendOutRedPacket.setGroupName(getGroupName(redPacket.getUid(), redPacket.getAcceptScope()));
        return sendOutRedPacket;
    }

    private String getGroupName(Long uid, String groupId) {
        String groupName = redisManager.get(GROUP_NAME, groupId, String.class);
        if (StringUtils.isBlank(groupName)) {
            GroupDetailReq req = new GroupDetailReq();
            req.setGroupId(groupId);
            ALResponse<GroupInfo> resp = imGroupService.fetchGroupInfo(new GroupBaseRequest(groupId, uid));
            if (resp.resultIsSuccess()) {
                groupName = resp.getData().getName();

                // 设置到缓存
                redisManager.set(GROUP_NAME, groupId, groupName);
                int randomNum = ThreadLocalRandom.current().nextInt(1, 5 + 1);
                redisManager.setKeyExpireTime(GROUP_NAME, groupId, randomNum, TimeUnit.HOURS);
            }
        }
        return groupName;
    }

    @Override
    public ApiResponse<RedPacketResultResp> getRedPacketOpeningResult(RedPacketBasicReq req) {
        String key = RedisKeys.RED_PACKET_USER_RESULT + req.getPacketId() + "_";
        RedPacketResultResp result = Optional.ofNullable(redisManager.get(key, req.getUid(), RedPacketResultResp.class))
                .orElse(new RedPacketResultResp(OpenRedPacketResultEnum.OOPS.getValue(), 0L));

        if (OpenRedPacketResultEnum.DENY.getValue().equals(result.getResult()) && result.getClaimExceed()) {
            return ApiResponse.error(RedPacketErrorCode.CLAIM_PACKETS_EXCEED);
        }

        return ApiResponse.succ(result);
    }

    /**
     * @description: 拆红包请求入列
     * @author: zouxy@akulaku.com
     * @date: 2022/1/17
     */
    private boolean requestEnqueue(Long packetId, Long uid, Integer source) {
        Long count;
        RedisScript<Long> script = RedisScript.of(LuaScripts.RED_PACKET_ENQUEUE_SCRIPT, Long.TYPE);
        String queue = RedisKeys.RED_PACKET_QUEUE + packetId;
        String packetQty = RedisKeys.RED_PACKET_CAPACITY + packetId;
        try {
            count = redisTemplate.execute(script, Arrays.asList(queue, packetQty), uid);
        } catch (Exception e) {
            LOGGER.error("Failed to enqueue {} {}", packetId, uid, e);
            return false;
        }

        if (Objects.isNull(count)) {
            LOGGER.error("Failed to enqueue {} {}", packetId, uid);
            return false;
        }

        if (count > 0) {
            LOGGER.info("Request enqueue {} {} {}", count, packetId, uid);

            if (!sendOpenRedPacketMessage(uid, packetId, source)) {
                resendOpenRedPacketMessageAsync(uid, packetId, source);
            }

            return true;
        } else if (count == -1) {
            //用户请求已经在队列中
            LOGGER.info("Request already enqueue {} {} {}", count, packetId, uid);
            return true;
        } else {
            LOGGER.warn("Request denied due to queue is full {} {} {}", uid, packetId, count);
            return false;
        }
    }

    /**
     * @description: 设置用户领取红包结果缓存
     */
    private boolean setOpenRedPacketResultCacheToPending(Long uid, Long packetId) {
        RedPacketResultResp result = new RedPacketResultResp();
        result.setAmount(0L);
        result.setResult(OpenRedPacketResultEnum.PENDING.getValue());
        //使用setnx防止状态被覆盖
        return redisManager.setIfAbsent(RedisKeys.RED_PACKET_USER_RESULT + packetId + "_", uid, result, 24L, TimeUnit.HOURS);
    }

    /**
     * @description: 删除用户领取红包结果缓存
     */
    private void removeOpenRedPacketResultCache(Long uid, Long packetId) {
        redisManager.delete(RedisKeys.RED_PACKET_USER_RESULT + packetId + "_", uid);
    }

    private boolean sendOpenRedPacketMessage(Long uid, Long packetId, Integer source) {
        OpenRedPacketMessage msg = new OpenRedPacketMessage(uid, packetId);
        msg.setSource(source);
        try {
            return openRedPacketMessageSender.sendMessage(msg);
        } catch (Exception e) {
            LOGGER.error("Failed to send open red packet message {} {}", uid, packetId, e);
            return false;
        }
    }

    /**
     * @description: 发消息报错，异步重试
     * @author: zouxy@akulaku.com
     * @date: 2022/1/21
     */
    private void resendOpenRedPacketMessageAsync(Long uid, Long packetId, Integer source) {
        try {
            openRedPacketMessageSender.sendMessageAsync(new OpenRedPacketMessage(uid, packetId));
        } catch (Exception e) {
            LOGGER.error("Failed to resend open red packet message {} {}", uid, packetId, e);
        }
    }

    /**
     * @param: uid
     * @param: redPacketInfo
     * @description: 设置红包流水详情跳转链接(退款和领取)
     * @return: void
     * @author: zouxy@akulaku.com
     * @date: 2022/2/15
     */
    private void setTransactionDetail(Long uid, RedPacketInfoQueryResp redPacketInfo) {
        if (unclaimed(uid, redPacketInfo) || transferIsPending(redPacketInfo) || ownerUnclaimedAndNotRefund(uid, redPacketInfo)) {
            redPacketInfo.setInsideUsedAccountInfo(null);
            redPacketInfo.setTransactionDetail("");
            return;
        }

        if (refunded(uid, redPacketInfo)) {
            setRefundTransactionDetail(redPacketInfo);
        } else {
            setAcceptTransactionDetail(uid, redPacketInfo);
        }

        redPacketInfo.setInsideUsedAccountInfo(null);
    }


    private boolean unclaimed(Long uid, RedPacketInfoQueryResp redPacketInfo) {
        //未领取红包且不是发送人
        return !Objects.equals(uid, redPacketInfo.getUid()) && (Objects.isNull(redPacketInfo.getClaimed()) ||
                redPacketInfo.getClaimed().compareTo(BigDecimal.ZERO) <= 0);
    }

    private boolean ownerUnclaimedAndNotRefund(Long uid, RedPacketInfoQueryResp redPacketInfo) {
        //红包owner未领取红包且过期未退款
        return Objects.equals(uid, redPacketInfo.getUid()) && (Objects.isNull(redPacketInfo.getClaimed()) ||
                redPacketInfo.getClaimed().compareTo(BigDecimal.ZERO) <= 0) &&
                StringUtils.isBlank(redPacketInfo.getInsideUsedAccountInfo().getRefundTraxId());
    }

    private boolean transferIsPending(RedPacketInfoQueryResp redPacketInfo) {
        //已领取红包还未到账
        return Objects.nonNull(redPacketInfo.getClaimed())
                && redPacketInfo.getClaimed().compareTo(BigDecimal.ZERO) > 0
                && Objects.equals(redPacketInfo.getDeliverStatus(), 1);
    }

    private boolean refunded(Long uid, RedPacketInfoQueryResp redPacketInfo) {
        //红包过期退款已到账
        return Objects.equals(uid, redPacketInfo.getUid())
                && StringUtils.isNotBlank(redPacketInfo.getInsideUsedAccountInfo().getRefundTraxId());
    }

    private void setRefundTransactionDetail(RedPacketInfoQueryResp redPacketInfo) {
        String refundTransactionDetail = loadTransactionDetailFromCache(redPacketInfo.getInsideUsedAccountInfo().getRefundTraxId());

        if (StringUtils.isBlank(refundTransactionDetail)) {
            try {
                refundTransactionDetail = getTransferAppLink(redPacketInfo.getInsideUsedAccountInfo().getRefundTraxId(), redPacketInfo.getUid(),
                        redPacketInfo.getInsideUsedAccountInfo().isEncryption(), redPacketInfo.getInsideUsedAccountInfo().getAwardAccount());
            } catch (Exception e) {
                LOGGER.error("Get transfer data error", e);
                refundTransactionDetail = "";
            }
        }

        if (StringUtils.isNotBlank(refundTransactionDetail)) {
            cacheTransactionDetailFrom(redPacketInfo.getInsideUsedAccountInfo().getRefundTraxId(), refundTransactionDetail);
        }

        redPacketInfo.setTransactionDetail(refundTransactionDetail);
    }

    private void setAcceptTransactionDetail(Long uid, RedPacketInfoQueryResp redPacketInfo) {
        String acceptTransactionDetail = loadTransactionDetailFromCache(redPacketInfo.getInsideUsedAccountInfo().getTransferPacketDetailId());

        if (StringUtils.isBlank(acceptTransactionDetail)) {
            try {
                acceptTransactionDetail = getTransferAppLink(redPacketInfo.getInsideUsedAccountInfo().getTransferPacketDetailId(), uid,
                        redPacketInfo.getInsideUsedAccountInfo().isEncryption(), redPacketInfo.getInsideUsedAccountInfo().getAcceptedAccount());
            } catch (Exception e) {
                LOGGER.error("Get transfer data error", e);
                acceptTransactionDetail = "";
            }
        }

        if (StringUtils.isNotBlank(acceptTransactionDetail)) {
            cacheTransactionDetailFrom(redPacketInfo.getInsideUsedAccountInfo().getTransferPacketDetailId(), acceptTransactionDetail);
        }

        redPacketInfo.setTransactionDetail(acceptTransactionDetail);
    }

    private String getTransferAppLink(String traxId, Long uid, boolean accountEncrypted, String account) throws Exception {
        ALResponse<TransferBasicData> transferBasicData = transferMessageService.getRedPacketTransferBasicDataByTraxId(traxId, uid,
                accountEncrypted ? kmsManager.decrypt(account) : account);

        if (Objects.nonNull(transferBasicData) && Objects.nonNull(transferBasicData.getData())) {
            return MessageFormat.format(groupRedPacketTransferAppLink, transferBasicData.getData().getSerialNo(),
                    transferBasicData.getData().getAesAccountNo(), transferBasicData.getData().getSubAcctSeq());
        } else {
            return "";
        }
    }

    private String loadTransactionDetailFromCache(String traxId) {
        return redisManager.get(RedisKeys.TRANSACTION_DETAIL, traxId, String.class);

    }

    private void cacheTransactionDetailFrom(String traxId, String transactionDetail) {
        redisManager.set(RedisKeys.TRANSACTION_DETAIL, traxId, transactionDetail, groupRedPacketTransferAppLinkTtl, TimeUnit.DAYS);
    }

    private void setGroupId(RedPacketInfoQueryResp redPacketResponse, ExternalRedPacketDetailResp externalRedPacketDetailResp) {
        if (Objects.isNull(redPacketResponse) || Objects.isNull(externalRedPacketDetailResp)) {
            return;
        }

        if (RedPacketTypeEnum.SINGLE.getValue().equals(redPacketResponse.getPacketType())) {
            return;
        }

        String groupId = redPacketResponse.getGroupId();

        //whatsapp红包
        if (RedPacketSendTargetEnum.WHATSAPP.getValue().equals(redPacketResponse.getContactType())) {
            try {
                ALResponse<GroupInfo> groupMetaInfo = imGroupService.fetchGroupInfo(new GroupBaseRequest(groupId, redPacketResponse.getUid()));
                LOGGER.info("Fetch group info groupId:{}, groupMetaInfo:{}", groupId, groupMetaInfo);
                if (!(Objects.nonNull(groupMetaInfo) && groupMetaInfo.resultIsSuccess())) {
                    groupId = "";
                }
            } catch (Exception e) {
                LOGGER.error("Get group meta info fail, groupId = {}, e = {}", groupId, e);
                groupId = "";
            }
        }


        externalRedPacketDetailResp.setGroupId(groupId);
    }
}
