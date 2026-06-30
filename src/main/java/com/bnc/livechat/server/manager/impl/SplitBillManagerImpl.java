package com.bnc.livechat.server.manager.impl;

import com.akulaku.platform.components.base.util.domain.ALResponse;
import com.akulaku.platform.components.mq.annotations.AlMQProducer;
import com.akulaku.platform.components.mq.common.producer.AlMessageProducer;
import com.akulaku.platform.components.mq.common.producer.MQSMessage;
import com.akulaku.platform.components.mq.constants.MQType;
import com.akulaku.platform.components.serviceframework.client.annotations.ALClient;
import com.bnc.account.api.dto.AccountInfoResp;
import com.bnc.account.api.service.CurrentProductService;
import com.bnc.livechat.api.constant.MqConstant;
import com.bnc.livechat.api.dto.UserProfileResp;
import com.bnc.livechat.api.dto.group.GroupAddReq;
import com.bnc.livechat.api.dto.group.GroupAddResp;
import com.bnc.livechat.api.dto.group.GroupInfo;
import com.bnc.livechat.api.dto.group.GroupMemberInfo;
import com.bnc.livechat.api.dto.group.basic.GroupBaseRequest;
import com.bnc.livechat.api.exception.ErrorCode;
import com.bnc.livechat.api.service.GroupService;
import com.bnc.livechat.api.service.ImGroupService;
import com.bnc.livechat.api.service.ImUserService;
import com.bnc.livechat.red.packet.api.constant.BillAllocateTypeEnum;
import com.bnc.livechat.red.packet.api.constant.BillPayStatusEnum;
import com.bnc.livechat.red.packet.api.constant.RedisKeys;
import com.bnc.livechat.red.packet.api.constant.SplitBillContactTypeEnum;
import com.bnc.livechat.red.packet.api.core.IdFactory;
import com.bnc.livechat.red.packet.api.core.bill.BillSplittingFactory;
import com.bnc.livechat.red.packet.api.core.bill.BillUtil;
import com.bnc.livechat.red.packet.api.core.model.BillSplitting;
import com.bnc.livechat.red.packet.api.dto.PageQueryReq;
import com.bnc.livechat.red.packet.api.dto.SaveSplitBillReq;
import com.bnc.livechat.red.packet.api.dto.split.bill.*;
import com.bnc.livechat.red.packet.api.exception.SplitBillErrorCode;
import com.bnc.livechat.red.packet.api.service.SplitBillService;
import com.bnc.livechat.server.common.ThreadPoolFactory;
import com.bnc.livechat.server.config.SplitBillConfig;
import com.bnc.livechat.server.dto.split.bill.*;
import com.bnc.livechat.server.manager.InstantMessageManager;
import com.bnc.livechat.server.manager.SplitBillManager;
import com.bnc.livechat.server.manager.proxy.RiskBlockCodeManagerProxy;
import com.bnc.livechat.server.manager.proxy.TransferManagerProxy;
import com.bnc.livechat.server.util.CommonUtil;
import com.bnc.livechat.server.util.DateTimeUtil;
import com.bnc.livechat.server.util.ValidateUtil;
import com.bnc.neith.basic.page.BNCPageHelper;
import com.bnc.neith.basic.response.dto.ApiResponse;
import com.bnc.neith.cache.redis.RedisManager;
import com.bnc.neith.message.enums.LanguageEnum;
import com.bnc.risk.event.api.dto.req.BlockCodeReq;
import com.bnc.risk.event.api.dto.resp.BlockCodeResp;
import com.bnc.transaction.api.dto.comm.CommonOrderTransferReq;
import com.bnc.transaction.api.dto.comm.CommonOrderTransferResp;
import com.bnc.transaction.api.eum.TransactionOrderPayStatusEnum;
import com.byb.api.constant.FieldConstants;
import org.apache.commons.lang3.StringUtils;
import org.jetbrains.annotations.Nullable;
import org.joda.time.Interval;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Service
public class SplitBillManagerImpl implements SplitBillManager {

    private static final Logger LOGGER = LoggerFactory.getLogger(SplitBillManagerImpl.class);

    @Resource
    private SplitBillConfig splitBillConfig;

    @Resource
    private RedisManager redisManager;

    @ALClient(timeout = FieldConstants.RPC_TIME_OUT)
    private GroupService groupService;

    @Resource
    private InstantMessageManager instantMessageManager;

    @ALClient(timeout = FieldConstants.RPC_TIME_OUT)
    private ImGroupService imGroupService;

    @ALClient(timeout = FieldConstants.RPC_TIME_OUT)
    private ImUserService imUserService;

    @ALClient(timeout = FieldConstants.RPC_TIME_OUT)
    private SplitBillService splitBillService;

    @Resource
    private RiskBlockCodeManagerProxy riskBlockCodeManagerProxy;

    @ALClient(timeout = FieldConstants.RPC_TIME_OUT)
    private CurrentProductService productService;

    @Resource
    private TransferManagerProxy transferManagerProxy;

    @AlMQProducer(producerGroup = MqConstant.LAUNCH_AA_COLLECTION_GROUP, mqType = MQType.ROCKETMQ)
    private AlMessageProducer producer;

    @Override
    public ApiResponse<SplitBillConfigResp> getSplitBillConfig(Long uid) {
        SplitBillConfigResp configResp = new SplitBillConfigResp();
        // 设置单日发起收款次数是否超出上限 默认值
        configResp.setDailyLimitExceeded(false);

        // 判断当前用户，是否超过每日发起收款
        Boolean exist = redisManager.isExist(RedisKeys.SPLIT_BILL_USER_LIMIT, uid);
        if (exist) {
            Integer userCnt = redisManager.get(RedisKeys.SPLIT_BILL_USER_LIMIT, uid, Integer.class);
            if (null != userCnt && userCnt >= splitBillConfig.getDailyLimit()) {
                configResp.setDailyLimitExceeded(true);
            }
        }

        // 拷贝属性
        BeanUtils.copyProperties(splitBillConfig, configResp);
        return ApiResponse.succ(configResp);
    }

    @Override
    public ApiResponse<SplitBillResp> createSplitBill(Long uid, SplitBillReq req) {
        // 校验参数
        ApiResponse<SplitBillResp> checkRes = checkSplitBillReq(uid, req);
        if (!checkRes.isSuccess()) {
            // 校验不通过
            LOGGER.error("user {} split bill check error", uid);
            return checkRes;
        }

        // 因调用风控校验时需要用到billId，此处从校验方法中传递billId
        Long billId = Long.parseLong(checkRes.getData().getBillId());

        // 执行业务逻辑编排
        List<UserProfileResp> userList = new ArrayList<>();

        // 解析收款人列表，重新填充信息
        List<SaveSplitBillReq.Participant> participantList = parseParticipantList(uid, req, userList);
        if (participantList.size() == 0) {
            LOGGER.error("user {} split bill participant is empty", uid);
            return ApiResponse.error(SplitBillErrorCode.OPERATOR_LIST_EMPTY);
        }

        String scopeBncAccount = "";
        if (userList.size() > 0) {
            // 单聊时，设置对方bncAccount作为scope
            if (SplitBillContactTypeEnum.SINGLE.getValue().equals(req.getContactType())) {
                for (UserProfileResp info : userList) {
                    if (!info.getUid().equals(uid)) {
                        req.setScope(String.valueOf(info.getUid()));
                        scopeBncAccount = info.getBncAccount();
                    }
                }
            }

            // 多人时，创建群聊
            if (SplitBillContactTypeEnum.MULTIPLE.getValue().equals(req.getContactType())) {
                // 选择多人场景，需要创建群，获取群ID
                // 提取bncAccount或phoneNumber
                ALResponse<GroupAddResp> groupRes = createMultiGroup(uid, req, userList);
                if (!groupRes.resultIsSuccess()) {
                    return ApiResponse.error(groupRes.getCode());
                }
            }
        }


        ALResponse<SaveSplitBillReq> storeResp = storeSplitBillInfo(uid, req, billId, participantList);

        if (storeResp.resultIsSuccess() && Objects.nonNull(storeResp.getData())) {
            SplitBillResp resp = storeInfoSuccessHandle(uid, billId, scopeBncAccount, storeResp.getData());
            return ApiResponse.succ(resp);
        } else {
            // 将错误信息返回
            return ApiResponse.error(storeResp.getCode());
        }
    }

    /**
     * 保存收款单
     *
     * @param uid
     * @param req
     * @param billId
     * @param participantList
     * @return
     */
    private ALResponse<SaveSplitBillReq> storeSplitBillInfo(Long uid, SplitBillReq req, Long billId, List<SaveSplitBillReq.Participant> participantList) {
        // 调用数据保存RPC接口，获取收款单ID
        SaveSplitBillReq splitBillReq = new SaveSplitBillReq();
        // 拷贝属性
        BeanUtils.copyProperties(req, splitBillReq);

        splitBillReq.setBillId(billId);
        splitBillReq.setBillAllocateType(req.getAllocateType());
        splitBillReq.setInitiator(uid);
        splitBillReq.setEstimateTotalAmount(req.getTotalAmount());
        splitBillReq.setParticipants(participantList);
        splitBillReq.setImage(CommonUtil.replaceCdnDomain(req.getImage(), req.getImageKey()));

        ALResponse<Long> result = splitBillService.saveSplitBill(splitBillReq);
        if (result.resultIsSuccess()) {
            return ALResponse.success(splitBillReq);
        }
        return ALResponse.error(result.getCode());
    }

    /**
     * 收款单保存成功后的处理逻辑
     *
     * @param uid
     * @param billId
     * @param scopeBncAccount
     * @param splitBillReq
     * @return
     */
    private SplitBillResp storeInfoSuccessHandle(Long uid, Long billId, String scopeBncAccount, SaveSplitBillReq splitBillReq) {
        // 更新发起收款单次数+1
        Boolean userCntExist = redisManager.isExist(RedisKeys.SPLIT_BILL_USER_LIMIT, uid);
        if (userCntExist) {
            redisManager.increment(RedisKeys.SPLIT_BILL_USER_LIMIT, uid, 1);
        } else {
            // 需要指定过期时间，不能直接使用increment方法
            long ttl = new Interval(Instant.now().toEpochMilli(),
                    LocalDate.now().atStartOfDay().toInstant(OffsetDateTime.now().getOffset()).plus(1L, ChronoUnit.DAYS)
                            .toEpochMilli()).toDurationMillis();
            redisManager.set(RedisKeys.SPLIT_BILL_USER_LIMIT, uid, 1, ttl, TimeUnit.MILLISECONDS);
        }

        // 发送收款消息
        SplitBillMsgReq msgReq = new SplitBillMsgReq();
        // 拷贝属性
        BeanUtils.copyProperties(splitBillReq, msgReq);

        msgReq.setBillId(billId);
        msgReq.setAmount(splitBillReq.getEstimateTotalAmount().longValue());
        instantMessageManager.sendSplitBillMessage(msgReq);
        addBillNotice(billId);

        // 组装成功的响应
        SplitBillResp resp = new SplitBillResp();
        resp.setBillId(BillUtil.encryptBillId(billId));
        resp.setContactType(String.valueOf(splitBillReq.getContactType()));
        resp.setScope(splitBillReq.getScope());

        // 单聊时，设置对方bncAccount作为scope返回给移动端
        if (SplitBillContactTypeEnum.SINGLE.getValue().equals(splitBillReq.getContactType()) && StringUtils.isNotBlank(scopeBncAccount)) {
            resp.setScope(scopeBncAccount);
        }
        return resp;
    }

    @Nullable
    private ALResponse<GroupAddResp> createMultiGroup(Long uid, SplitBillReq req, List<UserProfileResp> userList) {
        List<GroupMemberInfo> memberList = userList.stream().flatMap(user -> {
            GroupMemberInfo memberInfo = new GroupMemberInfo();
            memberInfo.setName(user.getNickName());
            memberInfo.setPhoneNumber(user.getPhoneNumber());

            return Stream.of(memberInfo);
        }).collect(Collectors.toList());

        LOGGER.info("uid {} create split bill group start...", uid);
        GroupAddReq groupReq = new GroupAddReq();
        groupReq.setPhoneList(memberList);
        ALResponse<GroupAddResp> groupResponse = groupService.addGroup(uid, groupReq);
        LOGGER.info("uid {} create split bill group complete", uid);

        if (groupResponse.resultIsSuccess() && Objects.nonNull(groupResponse.getData())) {
            String groupId = groupResponse.getData().getGroupId();
            // 设置群id
            req.setScope(groupId);
        }
        return groupResponse;
    }

    /**
     * 解析收款人列表
     *
     * @param uid
     * @param req
     * @param userList
     * @return
     */
    private List<SaveSplitBillReq.Participant> parseParticipantList(Long uid, SplitBillReq req, List<UserProfileResp> userList) {
        List<SaveSplitBillReq.Participant> participantList = new ArrayList<>();
        String scopeBncAccount = "";

        List<Long> uidList = new ArrayList<>();
        List<String> accountList = new ArrayList<>();
        List<String> phoneList = new ArrayList<>();
        Map<String, BigDecimal> participantMap = new HashMap<>();
        // 均摊模式，直接批量获取用户信息
        req.getParticipants().stream().forEach(info -> {
            if (StringUtils.isNotBlank(info.getBncAccount())) {
                // 优先使用bncAccount
                accountList.add(info.getBncAccount());
                participantMap.put(info.getBncAccount(), info.getAmount());
            } else if (StringUtils.isNotBlank(info.getPhoneNumber())) {
                // 进行手机号清洗
                String phoneNumber = ValidateUtil.removeMobilePrefix(info.getPhoneNumber());
                phoneList.add(phoneNumber);
                participantMap.put(phoneNumber, info.getAmount());
            } else {
                return;
            }
        });

        if (accountList.size() > 0) {
            userList.addAll(imUserService.mgetUserProfilesByAccount(accountList).getData());
        }
        if (phoneList.size() > 0) {
            userList.addAll(imUserService.mgetUserProfilesByPhoneNumber(phoneList).getData());
        }

        for (UserProfileResp info : userList) {
            uidList.add(info.getUid());

            if (BillAllocateTypeEnum.SPLIT_EXACTLY.getValue().equals(req.getAllocateType())) {
                // 按人填金额模式
                SaveSplitBillReq.Participant participant = new SaveSplitBillReq.Participant();
                participant.setUid(info.getUid());
                // bncAccount或phoneNumber取一个不为空的对象
                BigDecimal amount = participantMap.get(info.getBncAccount()) != null ? participantMap.get(info.getBncAccount()) : participantMap.get(info.getPhoneNumber());
                participant.setAmount(amount);
                participantList.add(participant);
            }

            // 单聊时，设置对方bncAccount作为scope
            if (SplitBillContactTypeEnum.SINGLE.getValue().equals(req.getContactType())) {
                if (!info.getUid().equals(uid)) {
                    req.setScope(String.valueOf(info.getUid()));
                    scopeBncAccount = info.getBncAccount();
                }
            }
        }

        if (BillAllocateTypeEnum.SPLIT_EQUALLY.getValue().equals(req.getAllocateType())) {
            // 均摊金额模式
            if (uidList.size() > 0) {
                // 调用金额均摊算法
                Set<BillSplitting> billSplittingSet = BillSplittingFactory.splitBill(req.getTotalAmount(), uidList);

                // 填充分摊金额
                List<SaveSplitBillReq.Participant> participants = billSplittingSet.stream().flatMap(info -> {
                    SaveSplitBillReq.Participant participant = new SaveSplitBillReq.Participant();
                    participant.setUid(info.getParticipant());
                    participant.setAmount(info.getAmount());
                    return Stream.of(participant);
                }).collect(Collectors.toList());

                participantList.addAll(participants);
            }
        }
        return participantList;
    }

    /**
     * 校验收款单的参数
     *
     * @param uid
     * @param req
     * @return
     */
    private ApiResponse<SplitBillResp> checkSplitBillReq(Long uid, SplitBillReq req) {
        if (null == req.getParticipants() || req.getParticipants().size() == 0) {
            return ApiResponse.error(ErrorCode.INVALID_PARAMS);
        }

        BigDecimal maxAmt = splitBillConfig.getMaximumSplitBillAmount().multiply(new BigDecimal(req.getParticipants().size()));
        if (maxAmt.compareTo(req.getTotalAmount()) < 0) {
            // 收款金额超过上限
            return ApiResponse.error(SplitBillErrorCode.SPLIT_BILL_AMOUNT_UPPER_EXCEEDED);
        }
        if (splitBillConfig.getMinimumSplitBillAmount().compareTo(req.getTotalAmount()) > 0) {
            // 收款金额低于下限
            return ApiResponse.error(SplitBillErrorCode.SPLIT_BILL_AMOUNT_LOWER_EXCEEDED);
        }

        if (BillAllocateTypeEnum.SPLIT_EXACTLY.getValue().equals(req.getAllocateType())) {
            // 按人填金额模式
            // 重新核对明细金额与总金额
            BigDecimal amt = req.getParticipants().stream().map(ParticipantInfo::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
            if (req.getTotalAmount().compareTo(amt) != 0) {
                // 明细金额合计和提交的总金额对不上，报错
                return ApiResponse.error(SplitBillErrorCode.TOTAL_AMOUNT_NOT_MATCH_DETAIL);
            }

            // 校验每项金额是否超过限制
            Optional<ParticipantInfo> participantInfo = req.getParticipants().stream().filter(info -> {
                if (splitBillConfig.getMaximumSplitBillAmount().compareTo(info.getAmount()) < 0 || splitBillConfig.getMinimumSplitBillAmount().compareTo(info.getAmount()) > 0) {
                    // 收款金额超过上限
                    return true;
                }
                return false;
            }).findFirst();

            if (null != participantInfo && participantInfo.isPresent()) {
                if (splitBillConfig.getMaximumSplitBillAmount().compareTo(participantInfo.get().getAmount()) < 0) {
                    // 收款金额超过上限
                    return ApiResponse.error(SplitBillErrorCode.SPLIT_BILL_AMOUNT_UPPER_EXCEEDED);
                }
                if (splitBillConfig.getMinimumSplitBillAmount().compareTo(participantInfo.get().getAmount()) > 0) {
                    // 收款金额低于下限
                    return ApiResponse.error(SplitBillErrorCode.SPLIT_BILL_AMOUNT_LOWER_EXCEEDED);
                }
            }
        }

        // 校验发起收款单次数是否达到上限
        Boolean exist = redisManager.isExist(RedisKeys.SPLIT_BILL_USER_LIMIT, uid);
        if (exist) {
            Integer userCnt = redisManager.get(RedisKeys.SPLIT_BILL_USER_LIMIT, uid, Integer.class);
            if (null != userCnt && userCnt >= splitBillConfig.getDailyLimit()) {
                return ApiResponse.error(SplitBillErrorCode.DAILY_LIMIT_EXCEEDED);
            }
        }

        if (req.getParticipants().size() == 1 && SplitBillContactTypeEnum.MULTIPLE.getValue().equals(req.getContactType())) {
            // 收款发送对象范围错误
            return ApiResponse.error(SplitBillErrorCode.CONTACT_TYPE_ERROR);
        }

        if (req.getParticipants().size() > 2 && SplitBillContactTypeEnum.SINGLE.getValue().equals(req.getContactType())) {
            // 收款发送对象范围错误
            return ApiResponse.error(SplitBillErrorCode.CONTACT_TYPE_ERROR);
        }

        // 付款列表只有1个人时，检测是否为发起人自己
        if (req.getParticipants().size() == 1) {
            // 获取发起人信息
            ALResponse<UserProfileResp> userRes = imUserService.getUserProfile(uid);
            UserProfileResp operator = userRes.getData();
            if (!userRes.resultIsSuccess() || Objects.isNull(operator)) {
                // 用户不存在
                return ApiResponse.error(ErrorCode.USER_NOT_FOUND);
            }

            ParticipantInfo participantInfo = req.getParticipants().get(0);
            if ((Objects.nonNull(participantInfo.getBncAccount()) && participantInfo.getBncAccount().equals(operator.getBncAccount())) || (Objects.nonNull(participantInfo.getPhoneNumber()) && ValidateUtil.removeMobilePrefix(participantInfo.getPhoneNumber()).equals(operator.getPhoneNumber()))) {
                // 收款列表只包含自己
                return ApiResponse.error(SplitBillErrorCode.OPERATOR_SINGLE_ERROR);
            }
        }

        // 付款列表只有2个人时，如果其中一个是自己，校验contactType不能为3(多人)
        if (req.getParticipants().size() == 2) {
            // 获取发起人信息
            ALResponse<UserProfileResp> userRes = imUserService.getUserProfile(uid);
            UserProfileResp operator = userRes.getData();
            if (!userRes.resultIsSuccess() || Objects.isNull(operator)) {
                // 用户不存在
                return ApiResponse.error(ErrorCode.USER_NOT_FOUND);
            }

            // 校验bncAccount或手机号是否超过限制
            Optional<ParticipantInfo> participantInfo = req.getParticipants().stream().filter(info -> {
                if (operator.getBncAccount().equals(info.getBncAccount()) || operator.getPhoneNumber().equals(ValidateUtil.removeMobilePrefix(info.getPhoneNumber()))) {
                    // 收款列表包含自己
                    return true;
                }
                return false;
            }).findFirst();

            if (null != participantInfo && participantInfo.isPresent()) {
                if (SplitBillContactTypeEnum.MULTIPLE.getValue().equals(req.getContactType())) {
                    // 收款发送对象范围
                    return ApiResponse.error(SplitBillErrorCode.CONTACT_TYPE_ERROR);
                }
            }
        }

        // 校验用户是否开户
        ALResponse<AccountInfoResp> accountRes = productService.getUserInfoFromCache(uid);
        if (accountRes.resultIsSuccess() && Objects.nonNull(accountRes.getData())) {
            AccountInfoResp userInfo = accountRes.getData();
            if (null == userInfo || !userInfo.getHasCa()) {
                // 校验用户是否开户
                return ApiResponse.error(ErrorCode.USER_NOT_OPEN_ACCOUNT);
            }
        } else {
            LOGGER.error("user service invoke error uid {}", uid);
            return ApiResponse.error(ErrorCode.USER_NOT_FOUND);
        }

        if (SplitBillContactTypeEnum.GROUP.getValue().equals(req.getContactType())) {
            // 判断用户是否在群里
            ALResponse<GroupInfo> response = imGroupService.fetchGroupInfo(new GroupBaseRequest(req.getScope(), uid));
            response.setCode("0");
            if (!response.resultIsSuccess()) {
                // 不在群里查询会报错
                LOGGER.error("user {} not in group {}", uid, req.getScope());
                return ApiResponse.error(ErrorCode.USER_IS_NOT_MEMBER);
            }
        }

        // 雪花ID算法获取红包ID
        Long billId = IdFactory.getId();

        // 生成收款单ID，调用风控BlockCode服务
        BlockCodeReq blockCodeReq = new BlockCodeReq();
        blockCodeReq.setUid(uid);
        blockCodeReq.setSceneId(splitBillConfig.getBlockSceneId());
        blockCodeReq.setOrderId(String.valueOf(billId));
        ALResponse<BlockCodeResp> blockCodeResp = riskBlockCodeManagerProxy.queryRiskBlockCode(blockCodeReq);
        if (!blockCodeResp.resultIsSuccess()) {
            // 调用失败，返回错误信息
            return ApiResponse.error(blockCodeResp.getCode());
        }
        // 校验完成

        SplitBillResp billResp = new SplitBillResp();
        billResp.setBillId(String.valueOf(billId));
        return ApiResponse.succ(billResp);
    }

    private void addBillNotice(Long billId) {
        try {
            CompletableFuture.runAsync(() -> splitBillService.addNoticeEventsForBill(billId),
                    ThreadPoolFactory.getInstance().getThreadPoolExecutor());
        } catch (Exception e) {
            LOGGER.error("Failed to add bill notice {}", billId, e);
        }
    }

    @Override
    public ApiResponse<SplitBillInfo> splitBillInfo(Long uid, SplitBillDetailReq req) {
        Long billId = Long.parseLong(req.getBillId());
        // 获取基本的收款单信息
        ALResponse<BillBriefInfo> briefRes = splitBillService.getSplitBillBriefInfo(billId);
        if (!briefRes.resultIsSuccess() || Objects.isNull(briefRes.getData())) {
            // 收款单不存在
            return ApiResponse.error(SplitBillErrorCode.SPLIT_BILL_NOT_FOUND);
        }
        BillBriefInfo billBriefInfo = briefRes.getData();

        // 获取发起人信息
        ALResponse<UserProfileResp> userRes = imUserService.getUserProfile(billBriefInfo.getInitiator());
        if (!userRes.resultIsSuccess() || Objects.isNull(userRes.getData())) {
            // 用户不存在
            return ApiResponse.error(ErrorCode.USER_NOT_FOUND);
        }
        UserProfileResp userInfo = userRes.getData();

        SplitBillInfo info = new SplitBillInfo();
        info.setBillId(BillUtil.encryptBillId(billId));
        info.setInitiatorBncAccount(userInfo.getBncAccount());
        info.setNickname(userInfo.getNickName());
        info.setAvatar(userInfo.getAvatar());
        info.setNote(billBriefInfo.getNote());
        info.setImage(billBriefInfo.getImage());
        info.setTotal(billBriefInfo.getTotalAmount());
        info.setDue(billBriefInfo.getTotalAmount());
        info.setExpiredAt(billBriefInfo.getExpiredTime().toInstant(ZoneOffset.ofHours(7)).toEpochMilli());

        if (Objects.equals(uid, billBriefInfo.getInitiator())) {
            // 操作人与发起人为同一人时
            InitiatorDto initiatorDto = new InitiatorDto();
            initiatorDto.setStatus(billBriefInfo.getStatus());
            initiatorDto.setReceived(billBriefInfo.getReceivedAmount());

            info.setInitiator(initiatorDto);
            info.setRole(1);
        }

        ALResponse<BillPayInfo> currentUser = splitBillService.getSplitBillPayInfoByParticipant(billId, uid);
        if (currentUser.resultIsSuccess() && Objects.nonNull(currentUser.getData())) {
            if (BillPayStatusEnum.NO_NEED_T0_PAY.getValue().equals(currentUser.getData().getPayStatus())) {
                Optional.ofNullable(info.getInitiator()).ifPresent(i -> i.setReceived(i.getReceived().subtract(currentUser.getData().getAmount())));
            } else {
                // 操作人属于待支付的人员范围内
                BillPayInfo billPayInfo = currentUser.getData();
                ParticipantDto participant = new ParticipantDto();
                participant.setNeedToPay(billPayInfo.getAmount());
                participant.setStatus(billPayInfo.getPayStatus());

                info.setParticipant(participant);
                info.setRole(2);
            }
        }

        ALResponse<BillPayInfo> initiatorInfo = splitBillService.getSplitBillPayInfoByParticipant(billBriefInfo.getBillId(), billBriefInfo.getInitiator());
        info.setPaid(Objects.nonNull(initiatorInfo.getData()) ? billBriefInfo.getReceivedQty() - 1 : billBriefInfo.getReceivedQty());
        info.setUnpaid(billBriefInfo.getTotalQty() - billBriefInfo.getReceivedQty());
        Optional.ofNullable(initiatorInfo.getData()).ifPresent(i -> info.setDue(info.getDue().subtract(i.getAmount())));

        return ApiResponse.succ(info);
    }


    public ApiResponse<PaymentDetailsResp> getBillPaymentDetails(PaymentDetailsReq req) {
        return ApiResponse.wapRpcResult(splitBillService.getBillPaymentDetails(req));
    }

    @Override
    public ApiResponse<SplitBillPayResp> splitBillPay(Long uid, SplitBillPayReq req) {
        // 校验开始
        ALResponse<AccountInfoResp> userRes = productService.getUserInfoFromCache(uid);
        if (userRes.resultIsSuccess() && Objects.nonNull(userRes.getData())) {
            AccountInfoResp userInfo = userRes.getData();
            if (null == userInfo || !userInfo.getHasCa()) {
                // 校验用户是否开户
                return ApiResponse.error(ErrorCode.USER_NOT_OPEN_ACCOUNT);
            }

        } else {
            LOGGER.error("user service invoke error uid {}", uid);
            return ApiResponse.error(ErrorCode.USER_NOT_FOUND);
        }

        // 校验收款单、用户是否匹配、收款单是否过期，状态是否为待支付
        Long billId = Long.parseLong(BillUtil.decryptBillId(req.getBillId()));
        ALResponse<BillPayInfo> splitBillPayRes = splitBillService.getSplitBillPayInfoByParticipant(billId, uid);
        BillPayInfo billPayInfo = null;
        AccountInfoResp initiatorInfo = null;
        if (splitBillPayRes.resultIsSuccess() && Objects.nonNull(splitBillPayRes.getData())) {
            // 操作人属于待支付的人员范围内
            billPayInfo = splitBillPayRes.getData();

            // 校验是否过期
            if (billPayInfo.getExpiredTime().compareTo(LocalDateTime.now()) < 0) {
                // 已过期
                LOGGER.error("split bill {} had expired", billId);
                return ApiResponse.error(SplitBillErrorCode.SPLIT_BILL_EXPIRED);
            }

            if (!Objects.equals(BillPayStatusEnum.UNPAID.getValue(), billPayInfo.getPayStatus()) && !Objects.equals(BillPayStatusEnum.TRANSFER_FAILED.getValue(), billPayInfo.getPayStatus())) {
                // 1为已支付状态，其他状态均可以继续支付
                LOGGER.error("split bill detail {} had paid", billId + "-" + billPayInfo.getDetailId());
                return ApiResponse.error(SplitBillErrorCode.SPLIT_BILL_DETAIL_NOT_UN_PAY);
            }

            // 提取发起人的收款信息
            ALResponse<AccountInfoResp> initiatorRes = productService.getUserInfoFromCache(billPayInfo.getInitiator());
            if (initiatorRes.resultIsSuccess() && Objects.nonNull(initiatorRes.getData())) {
                initiatorInfo = initiatorRes.getData();
                if (null == initiatorInfo || !initiatorInfo.getHasCa()) {
                    // 校验收款用户是否开户，一般不存在此情况
                    LOGGER.error("uid {} split bill initiator not open account", uid);
                    return ApiResponse.error(ErrorCode.USER_NOT_OPEN_ACCOUNT);
                }
            }
        } else {
            LOGGER.error("{} split bill detail is empty", uid);
            return ApiResponse.error(SplitBillErrorCode.SPLIT_BILL_DETAIL_NOT_FOUND);
        }
        // 校验结束

        String billDetailId = billId + "-" + billPayInfo.getDetailId();
        // 编排收银台转账接口
        CommonOrderTransferReq transferReq = new CommonOrderTransferReq();
        transferReq.setBusiProductId(splitBillConfig.getProductId());
        transferReq.setAppId(splitBillConfig.getAppId());
        transferReq.setTraxIdSource(splitBillConfig.getTraxIdSource());
        transferReq.setExternalOrderNo(billDetailId);
        transferReq.setOrderAmount(billPayInfo.getAmount());
        transferReq.setTransferAmount(billPayInfo.getAmount());
        transferReq.setTransferFee(BigDecimal.ZERO);
        transferReq.setReceiverAccountNo(initiatorInfo.getCaNo());
        transferReq.setReceiverAccountName(initiatorInfo.getCustomerName());
        transferReq.setUid(uid);

        transferReq.setSettlementAccountNo(req.getSettlementAccountNo());
        transferReq.setSettlementAccountName(req.getSettlementAccountName());
        transferReq.setPin(req.getPin());

        LOGGER.info("transfer start, request: {}", transferReq);
        ALResponse<CommonOrderTransferResp> transferResp = transferManagerProxy.orderTransferSubmit(transferReq);
        LOGGER.info("transfer complete, response: {}", transferResp);
        if (transferResp.resultIsSuccess() && Objects.nonNull(transferResp.getData())) {
            // 转账成功，记录转账流水号和状态
            CommonOrderTransferResp transferInfo = transferResp.getData();

            SplitBillPayResp payResp = new SplitBillPayResp();
            payResp.setTraxId(transferInfo.getTraxId());
            payResp.setBillId(billId);
            if (Objects.equals(TransactionOrderPayStatusEnum.PROCESSING.getValue(), transferInfo.getPayStatus())) {
                // 处理中的单独返回该字段
                payResp.setTransState(0);
            }

            // 更新支付状态：当转账为成功或处理中的，此节点统一更新为处理中
            if (Objects.equals(TransactionOrderPayStatusEnum.PROCESSING.getValue(), transferInfo.getPayStatus()) || Objects.equals(TransactionOrderPayStatusEnum.SUCCESS.getValue(), transferInfo.getPayStatus())) {
                // 处理中的单独返回该字段
                splitBillService.updateUnpaidBillDetailPayStatus(billId, billPayInfo.getDetailId(), BillPayStatusEnum.TRANSFER_PENDING.getValue());
            }

            // 发起AA收款成功，发送MQ消息给招财猫，要控制一笔AA收款单，只发一次消息
            // redis key策略：AA收款单创建时间(yyyyMMdd) + _ + uid
            String cacheKeyPrefix = billPayInfo.getCreateTime().format(DateTimeFormatter.ofPattern("yyyyMMdd")) + "_";
            if (redisManager.isExist(cacheKeyPrefix, billPayInfo.getInitiator())) {
                // redis 对象已经存在，不发送MQ消息
                LOGGER.info("user {} already send {} mq message", billPayInfo.getInitiator(), billId);
            } else {
                // 发送MQ消息
                String template = "{\"uid\":%s,\"createTime\":%s}";
                String message = String.format(template, billPayInfo.getInitiator(), billPayInfo.getCreateTime().toInstant(OffsetDateTime.now().getOffset()).toEpochMilli());
                producer.sendMessage(new MQSMessage(MqConstant.LAUNCH_AA_COLLECTION_TOPIC, message));
                LOGGER.info("user {} send message: {}", billPayInfo.getInitiator(), message);

                // 补充redis对象，时间为48小时
                redisManager.set(cacheKeyPrefix, billPayInfo.getInitiator(), 1, 48L, TimeUnit.HOURS);
            }
            // TODO 安全数据上报，待业务风控组提供接口

            return ApiResponse.succ(payResp);
        }

        // 响应通知
        LOGGER.error("transfer fail: {},{}", transferResp.getCode(), transferResp.getMessage());
        return ApiResponse.error(transferResp.getCode());
    }

    @Override
    public ApiResponse<ExternalBillResp> getExternalBillDetails(ExternalBillReq req) {
        return ApiResponse.wapRpcResult(splitBillService.getExternalBillDetails(Long.valueOf(req.getBillId())));
    }

    @Override
    public ApiResponse<BNCPageHelper<SplitBillRecord>> splitBillRecords(Long uid, String languageId, PageQueryReq req) {
        BNCPageHelper<SplitBillRecord> helper = new BNCPageHelper<>();

        ALResponse<BNCPageHelper<BillBriefInfo>> briefRes = splitBillService.splitBillList(uid, req);
        if (briefRes.resultIsSuccess() && Objects.nonNull(briefRes.getData())) {
            List<BillBriefInfo> briefList = briefRes.getData().getList();
            if (null != briefList && briefList.size() > 0) {
                // 组装响应
                List<SplitBillRecord> list = new ArrayList<>(briefList.size());
                SplitBillRecord billRecord;
                for (BillBriefInfo briefInfo : briefList) {
                    billRecord = new SplitBillRecord();

                    // 判断付款收款对象范围是群还是个人
                    if (Objects.equals(SplitBillContactTypeEnum.SINGLE.getValue(), briefInfo.getContactType())) {
                        // 付款对象为单个人
                        Long payUid = Long.parseLong(briefInfo.getScope());

                        // 获取收款人信息
                        ALResponse<UserProfileResp> userRes = imUserService.getUserProfile(payUid);
                        if (!userRes.resultIsSuccess() || Objects.isNull(userRes.getData())) {
                            // 用户不存在
                            return ApiResponse.error(ErrorCode.USER_NOT_FOUND);
                        }
                        UserProfileResp userInfo = userRes.getData();
                        billRecord.setTitle(userInfo.getNickName());
                        billRecord.setAvatar(userInfo.getAvatar());
                    } else {
                        // 多人收款或群收款，均按群的方式处理
                        ALResponse<GroupInfo> groupRes = imGroupService.fetchGroupInfo(new GroupBaseRequest(briefInfo.getScope(), uid));
                        if (groupRes.resultIsSuccess() && Objects.nonNull(groupRes.getData())) {
                            billRecord.setTitle(groupRes.getData().getName());
                        } else {
                            // 群已解散或者操作人不在群里，无法查询群信息，设置默认值
                            if (Objects.equals(LanguageEnum.EN.getLanguageId(), languageId)) {
                                billRecord.setTitle(splitBillConfig.getGroupDefaultNameEn());
                            } else {
                                billRecord.setTitle(splitBillConfig.getGroupDefaultNameIn());
                            }
                        }

                        billRecord.setAvatar(splitBillConfig.getGroupDefaultAvatar());
                    }
                    // 收款订单号加密处理
                    billRecord.setBillId(BillUtil.encryptBillId(briefInfo.getBillId()));
                    billRecord.setNote(briefInfo.getNote());
                    billRecord.setReceivedAmount(briefInfo.getReceivedAmount());
                    billRecord.setStatus(briefInfo.getStatus());
                    billRecord.setContactType(briefInfo.getContactType());
                    list.add(billRecord);
                }
                helper.setList(list);
            }
            BeanUtils.copyProperties(briefRes.getData(), helper, "list");
        }
        return ApiResponse.succ(helper);
    }

    @Override
    public ApiResponse<BNCPageHelper<SplitBillPayment>> splitBillPayments(Long uid, String languageId, PageQueryReq req) {
        BNCPageHelper<SplitBillPayment> helper = new BNCPageHelper<>();

        ALResponse<BNCPageHelper<BillPayResp>> billPayRes = splitBillService.splitBillDetailList(uid, req);
        if (billPayRes.resultIsSuccess() && Objects.nonNull(billPayRes.getData())) {
            List<BillPayResp> briefList = billPayRes.getData().getList();
            if (null != briefList && briefList.size() > 0) {
                // 组装响应
                List<SplitBillPayment> list = new ArrayList<>(briefList.size());
                SplitBillPayment billPayment;
                for (BillPayResp payResp : briefList) {
                    billPayment = new SplitBillPayment();
                    billPayment.setContactType(payResp.getContactType());

                    // 判断付款收款对象范围是群还是个人
                    if (Objects.equals(SplitBillContactTypeEnum.SINGLE.getValue(), payResp.getContactType())) {
                        // 获取发起人信息
                        ALResponse<UserProfileResp> userRes = imUserService.getUserProfile(payResp.getInitiator());
                        if (!userRes.resultIsSuccess() || Objects.isNull(userRes.getData())) {
                            // 用户不存在
                            return ApiResponse.error(ErrorCode.USER_NOT_FOUND);
                        }
                        UserProfileResp userInfo = userRes.getData();
                        billPayment.setTitle(userInfo.getNickName());
                        billPayment.setAvatar(userInfo.getAvatar());
                    } else {
                        // 多人收款或群收款，均按群的方式处理
                        ALResponse<GroupInfo> groupRes = imGroupService.fetchGroupInfo(new GroupBaseRequest(payResp.getScope(), uid));
                        if (groupRes.resultIsSuccess() && Objects.nonNull(groupRes.getData())) {
                            billPayment.setTitle(groupRes.getData().getName());
                        } else {
                            // 群已解散或者操作人不在群里，无法查询群信息，设置默认值
                            if (Objects.equals(LanguageEnum.EN.getLanguageId(), languageId)) {
                                billPayment.setTitle(splitBillConfig.getGroupDefaultNameEn());
                            } else {
                                billPayment.setTitle(splitBillConfig.getGroupDefaultNameIn());
                            }
                        }

                        billPayment.setAvatar(splitBillConfig.getGroupDefaultAvatar());
                    }
                    // 收款订单号加密处理
                    billPayment.setBillId(BillUtil.encryptBillId(payResp.getBillId()));
                    billPayment.setNote(payResp.getNote());
                    billPayment.setSplitBillAmount(payResp.getSplitBillAmount());
                    billPayment.setPayStatus(payResp.getPayStatus());
                    list.add(billPayment);
                }
                helper.setList(list);
            }
            BeanUtils.copyProperties(billPayRes.getData(), helper, "list");
        }
        return ApiResponse.succ(helper);
    }

    @Override
    public ApiResponse<Void> sendNoticeToUnpaidParticipants(BillNoticeReq req) {
        return ApiResponse.wapRpcResult(splitBillService.sendNoticeToUnpaidParticipants(Long.valueOf(req.getBillId()), req.getUid()));
    }
}
