package com.bnc.livechat.server.manager.impl;

import com.akulaku.chat.service.api.client.IGroupService;
import com.akulaku.chat.service.api.client.ITxService;
import com.akulaku.chat.service.api.constant.MsgPriorityEnum;
import com.akulaku.chat.service.api.domain.vo.account.UserInfo;
import com.akulaku.chat.service.api.domain.vo.group.SendGroupCustomMsgContent;
import com.akulaku.chat.service.api.domain.vo.group.SendGroupCustomMsgRequest;
import com.akulaku.chat.service.api.domain.vo.message.BusinessMessageRequest;
import com.akulaku.chat.service.api.domain.vo.message.OfflinePushInfo;
import com.akulaku.platform.components.serviceframework.client.annotations.ALClient;
import com.alibaba.fastjson.JSONObject;
import com.bnc.livechat.api.constant.FieldConstants;
import com.bnc.livechat.api.dto.FriendDetailsResp;
import com.bnc.livechat.api.dto.UserProfileResp;
import com.bnc.livechat.api.dto.group.GroupInfo;
import com.bnc.livechat.api.dto.group.basic.GroupBaseRequest;
import com.bnc.livechat.api.dto.message.MessageSource;
import com.bnc.livechat.api.eum.ConversationTypeEnum;
import com.bnc.livechat.api.eum.MessageTypeEnum;
import com.bnc.livechat.api.service.ImGroupService;
import com.bnc.livechat.api.service.ImUserService;
import com.bnc.livechat.red.packet.api.constant.MessageSendStatusEnum;
import com.bnc.livechat.red.packet.api.constant.SplitBillContactTypeEnum;
import com.bnc.livechat.red.packet.api.core.bill.BillUtil;
import com.bnc.livechat.red.packet.api.dto.SaveSplitBillReq;
import com.bnc.livechat.server.dto.red.packet.RedPacketGroupMsgReq;
import com.bnc.livechat.server.dto.red.packet.RedPacketMsgReq;
import com.bnc.livechat.server.dto.split.bill.SplitBillMsgReq;
import com.bnc.livechat.server.manager.FriendManager;
import com.bnc.livechat.server.manager.InstantMessageManager;
import com.bnc.livechat.server.mq.producer.MessagePipeSender;
import com.bnc.livechat.server.util.LivechatMessageUtils;
import com.google.common.base.Preconditions;
import org.apache.commons.collections4.CollectionUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.text.MessageFormat;
import java.time.OffsetDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

import static com.bnc.livechat.api.constant.FieldConstants.*;
import static com.bnc.livechat.server.util.CommonUtil.uidToAccount;

/**
 * @description: 提供发送红包消息的方法
 * @author: zouxy@akulaku.com
 * @date: 2022/1/6
 */
@Service
public class InstantMessageManagerImpl implements InstantMessageManager {

    @ALClient
    private IGroupService iGroupService;

    @ALClient
    private ImGroupService imGroupService;

    @ALClient
    private ITxService akuLivechatService;

    @ALClient
    private ImUserService imUserService;

    @Resource
    private FriendManager friendManager;


    /**
     * 红包消息透出文案
     */
    @Value("${red.packet.group.message.prompt:#{null}}")
    private String redPacketGroupMessagePrompt;

    /**
     * 红包消息离线推送文案
     */
    @Value("${red.packet.group.message.push.desc:#{null}}")
    private String redPacketGroupMessagePushDesc;

    /**
     * 一对一红包消息透出文案
     */
    @Value("${red.packet.message.prompt:#{null}}")
    private String redPacketMessagePrompt;

    /**
     * 一对一红包消息离线推送title
     */
    @Value("${red.packet.message.push.title:#{null}}")
    private String redPacketMessagePushTitle;

    /**
     * 一对一红包消息离线推送文案
     */
    @Value("${red.packet.message.push.desc:#{null}}")
    private String redPacketMessagePushDesc;

    @Value("${split.bill.prompt.in:<font color=\"#FFAA00\">[Bagi Tagihan]</font><font color=\"#ACACAC\">membuat tagihan</font>}")
    private String splitBillPromptIn;

    @Value("${split.bill.prompt.en:<font color=\"#FFAA00\">[Split Bill]</font><font color=\"#ACACAC\">initiated a split bill</font>}")
    private String splitBillPromptEn;

    @Value("${split.bill.prompt.for.initiator.in:<font color=\"#FFAA00\">[Bagi Tagihan]</font><font color=\"#ACACAC\">Kamu membuat tagihan</font>}")
    private String splitBillPromptForInitiatorIn;

    @Value("${split.bill.prompt.for.initiator.en:<font color=\"#FFAA00\">[Split Bill]</font><font color=\"#ACACAC\">You initiated a Split Bill</font>}")
    private String splitBillPromptForInitiatorEn;

    @Value("${split.bill.push.desc:[Bagi Tagihan]membuat tagihan}")
    private String splitBillPushDesc;

    @Resource
    private MessagePipeSender messagePipeSender;

    private static final org.slf4j.Logger LOGGER = org.slf4j.LoggerFactory.getLogger(InstantMessageManagerImpl.class);

    /**
     * @param: packetId
     * @description: 发送群红包消息，该方法包含重试逻辑，外部无需重复调用
     * @return: int 发送结果 1 发送成功 2 发送失败 3 发送结果未知(接口超时)
     * @author: zouxy@akulaku.com
     * @date: 2022/1/6
     */
    @Override
    public Integer sendGroupRedPacketMessage(RedPacketGroupMsgReq req) {
        SendGroupCustomMsgRequest request = new SendGroupCustomMsgRequest();
        UserProfileResp userProfile;
        GroupInfo groupInfo;
        try {
            userProfile = imUserService.getUserProfile(req.getUid()).getData();
            groupInfo = imGroupService.fetchGroupInfo(new GroupBaseRequest(req.getGroupId(), req.getUid())).getData();
            Preconditions.checkArgument(Objects.nonNull(userProfile) && Objects.nonNull(groupInfo));
        } catch (Exception e) {
            LOGGER.error("Failed to fetch user profile or group info while sending red packet message uid {}", req.getUid(), e);
            return MessageSendStatusEnum.FAILED.getValue();
        }

        request.setGroupId(req.getGroupId());
        request.setIsStore(1);
        request.setFromUser(setSenderInfo(userProfile));
        request.setContent(buildRedPacketGroupMsgContent(req));
        request.setOfflinePushInfo(buildRedPacketGroupGroupOfflinePush(req, userProfile, groupInfo));
        request.setMsgPriority(MsgPriorityEnum.High.getCode());

        return LivechatMessageUtils.sendGroupMessageWithRetries(request, 3, 500);
    }

    /**
     * @param: packetId
     * @description: 发送一对一红包消息，该方法包含重试逻辑，外部无需重复调用
     * @return: int 发送结果 1 发送成功 2 发送失败 3 发送结果未知(接口超时)
     * @author: zouxy@akulaku.com
     * @date: 2022/2/23
     */
    @Override
    public Integer sendRedPacketMessage(RedPacketMsgReq req) {
        if (Objects.equals(req.getAcceptedUid(), req.getUid())) {
            LOGGER.error("Abort message,fromUid and toUid Cannot be the same");
            return MessageSendStatusEnum.FAILED.getValue();
        }

        BusinessMessageRequest request = new BusinessMessageRequest();
        request.setFromAccount(uidToAccount(req.getUid(), true));
        request.setToAccount(uidToAccount(req.getAcceptedUid(), true));
        request.setSyncOtherMachine(FieldConstants.SYNC_OTHER_MACHINE);
        request.setType(MessageTypeEnum.RED_PACKET.getValue());
        request.setContent(buildRedPacketMsgContent(req));
        request.setOfflinePushInfo(buildRedPacketOfflinePush(req));
        request.setIsStore(1);

        return LivechatMessageUtils.sendMessageWithRetries(request, 3, 200);
    }

    @Override
    public Integer sendSplitBillMessage(SplitBillMsgReq req) {
        if (SplitBillContactTypeEnum.SINGLE.getValue().equals(req.getContactType())) {
            return sendSingleSplitBillMessage(req);
        } else {
            return sendGroupSplitBillMessage(req);
        }
    }

    private Integer sendSingleSplitBillMessage(SplitBillMsgReq req) {
        MessageSource<Map<String, Object>> source = new MessageSource<>();
        source.setFrom(req.getInitiator());
        source.setTo(req.getScope());
        source.setConversationType(ConversationTypeEnum.CHAT.getValue());
        source.setMessageType(MessageTypeEnum.SPLIT_BILL.getValue());
        source.setSyncMsgToSender(true);
        source.setPayload(buildSplitBillMsgContent(req));
        MessageSource.Push push = new MessageSource.Push();
        push.setDesc(splitBillPushDesc);
        source.setPush(push);
        messagePipeSender.sendMessage(source);

        return MessageSendStatusEnum.SUCCESS.getValue();
    }

    private Integer sendGroupSplitBillMessage(SplitBillMsgReq req) {
        MessageSource<Map<String, Object>> source = new MessageSource<>();
        source.setFrom(req.getInitiator());
        source.setTo(req.getScope());
        source.setConversationType(ConversationTypeEnum.GROUP.getValue());
        source.setMessageType(MessageTypeEnum.SPLIT_BILL.getValue());
        source.setPayload(buildSplitBillMsgContent(req));
        MessageSource.Push push = new MessageSource.Push();
        push.setDesc(splitBillPushDesc);
        source.setPush(push);
        messagePipeSender.sendMessage(source);

        return MessageSendStatusEnum.SUCCESS.getValue();
    }

    private OfflinePushInfo buildRedPacketOfflinePush(RedPacketMsgReq req) {
        OfflinePushInfo pushInfo = new OfflinePushInfo();
        try {
            pushInfo.setPushFlag(DO_PUSH_OFFLINE);
            pushInfo.setTitle(redPacketMessagePushTitle);
            pushInfo.setDesc(MessageFormat.format(redPacketMessagePushDesc, req.getBlessing()));
            pushInfo.setExt(getPushExt(req.getUid(), getFriendNickname(req.getUid(), req.getAcceptedUid()), ConversationTypeEnum.CHAT));
        } catch (Throwable t) {
            LOGGER.error("setOfflinePushInfo errors,set flag to DO_NOT_PUSH_OFFLINE", t);
            pushInfo.setPushFlag(DO_NOT_PUSH_OFFLINE);
        }

        return pushInfo;
    }

    private String getFriendNickname(Long from, Long to) {
        return Optional.ofNullable(friendManager.getFriendDetails(to, from)).filter(friend -> Objects.nonNull(friend.getRemark())).map(FriendDetailsResp::getRemark).orElseGet(() -> imUserService.getUserProfile(from).getData().getNickName());
    }

    private UserInfo setSenderInfo(UserProfileResp userProfile) {
        UserInfo userInfo = new UserInfo();
        userInfo.setUserId(userProfile.getUid());
        userInfo.setFaceUrl(userProfile.getAvatar());
        userInfo.setNickname(userProfile.getNickName());
        return userInfo;
    }

    /**
     * @param req
     * @description: 构造群红包消息内容
     * @date: 2022/1/6
     */
    private SendGroupCustomMsgContent buildRedPacketGroupMsgContent(RedPacketGroupMsgReq req) {

        SendGroupCustomMsgContent sendGroupCustomMsgContent = new SendGroupCustomMsgContent();
        sendGroupCustomMsgContent.setType(MessageTypeEnum.GROUP_RED_PACKET_MESSAGE.getValue());
        Map<String, Object> content = new HashMap<>(6);
        content.put("id", req.getPacketId());
        content.put("uid", req.getUid());
        content.put("blessing", req.getBlessing());
        content.put("expiration", req.getExpiredTime().toInstant(OffsetDateTime.now().getOffset()).toEpochMilli());
        content.put("type", req.getPacketAllocateType());
        content.put("prompt", MessageFormat.format(redPacketGroupMessagePrompt, req.getBlessing()));
        Optional.ofNullable(req.getCoverId()).ifPresent(x -> content.put("coverId", x));

        sendGroupCustomMsgContent.setContent(content);
        return sendGroupCustomMsgContent;
    }

    /**
     * @param req
     * @param userProfile
     * @description: 构造群红包消息离线推送内容
     * @date: 2022/1/6
     */
    private OfflinePushInfo buildRedPacketGroupGroupOfflinePush(RedPacketGroupMsgReq req, UserProfileResp userProfile, GroupInfo groupInfo) {

        OfflinePushInfo pushInfo = new OfflinePushInfo();
        pushInfo.setPushFlag(FieldConstants.DO_PUSH_OFFLINE);
        pushInfo.setTitle(groupInfo.getName());
        pushInfo.setDesc(MessageFormat.format(redPacketGroupMessagePushDesc, userProfile.getNickName(), req.getBlessing()));
        pushInfo.setExt(getGroupMessagePushExt(groupInfo.getId(), userProfile.getNickName(), req.getUid()));

        return pushInfo;
    }

    private String getGroupMessagePushExt(String groupId, String nickname, Long uid) {
        JSONObject ext = new JSONObject();
        ext.put(OFFLINE_EXTRA_KEY_LIVECHAT_PUSH, OFFLINE_EXTRA_VALUE_LIVECHAT_PUSH);
        ext.put(OFFLINE_EXTRA_KEY_SENDER_ID, String.valueOf(uid));
        ext.put(OFFLINE_EXTRA_KEY_SENDER_NAME, nickname);
        ext.put(OFFLINE_EXTRA_KEY_GROUP_ID, groupId);
        ext.put(OFFLINE_EXTRA_KEY_CONVERSATION_TYPE, ConversationTypeEnum.GROUP.getValue());

        return ext.toJSONString();
    }

    /**
     * @description: 填充离线消息推送透传字段 ext
     * 用于控制从离线推送消息跳转到聊天框
     * @date: 2021/9/16
     */
    private String getPushExt(Long fromUid, String fromUsername, ConversationTypeEnum conversationType) {
        JSONObject ext = new JSONObject();
        ext.put(OFFLINE_EXTRA_KEY_LIVECHAT_PUSH, OFFLINE_EXTRA_VALUE_LIVECHAT_PUSH);
        ext.put(OFFLINE_EXTRA_KEY_SENDER_ID, String.valueOf(fromUid));
        ext.put(OFFLINE_EXTRA_KEY_SENDER_NAME, fromUsername);
        ext.put(OFFLINE_EXTRA_KEY_CONVERSATION_TYPE, conversationType.getValue());
        return ext.toJSONString();
    }

    /**
     * @param req
     * @description: 构造一对一红包消息内容
     * @date: 2022/1/6
     */
    private Map<String, Object> buildRedPacketMsgContent(RedPacketMsgReq req) {
        Map<String, Object> content = new HashMap<>(6);
        content.put("id", req.getPacketId());
        content.put("uid", req.getUid());
        content.put("blessing", req.getBlessing());
        content.put("expiration", req.getExpiredTime().toInstant(OffsetDateTime.now().getOffset()).toEpochMilli());
        content.put("prompt", MessageFormat.format(redPacketMessagePrompt, req.getBlessing()));
        content.put("coverId", req.getCoverId());

        return content;
    }


    /**
     * @description: 构造收款消息内容
     */
    private Map<String, Object> buildSplitBillMsgContent(SplitBillMsgReq req) {
        Map<String, Object> content = new HashMap<>(6);
        content.put("billId", BillUtil.encryptBillId(req.getBillId()));
        content.put("initiator", req.getInitiator());
        content.put("note", req.getNote());
        content.put("amount", req.getAmount());
        Map<String, Object> i18n = new HashMap<>(2);
        content.put("i18n", i18n);

        Map<String, String> promptIn = new HashMap<>(2);
        Map<String, String> promptEn = new HashMap<>(2);
        i18n.put("in", promptIn);
        i18n.put("en", promptEn);

        promptIn.put("prompt", splitBillPromptIn);
        promptIn.put("promptForInitiator", splitBillPromptForInitiatorIn);
        promptEn.put("prompt", splitBillPromptEn);
        promptEn.put("promptForInitiator", splitBillPromptForInitiatorEn);

        if (CollectionUtils.isNotEmpty(req.getParticipants())) {
            content.put("participants", req.getParticipants().stream()
                    .collect(Collectors.toMap(SaveSplitBillReq.Participant::getUid, SaveSplitBillReq.Participant::getAmount)));
        }

        return content;
    }
}
