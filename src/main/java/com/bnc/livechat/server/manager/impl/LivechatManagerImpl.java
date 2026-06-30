package com.bnc.livechat.server.manager.impl;

import com.akulaku.chat.service.api.client.IGroupService;
import com.akulaku.chat.service.api.client.IMessageService;
import com.akulaku.chat.service.api.domain.vo.PagerReponse;
import com.akulaku.chat.service.api.domain.vo.group.GetJoinedGroupInfoResponse;
import com.akulaku.chat.service.api.domain.vo.group.GetJoinedGroupListRequest;
import com.akulaku.chat.service.api.domain.vo.group.GroupBaseInfo;
import com.akulaku.chat.service.api.domain.vo.group.GroupIdRequest;
import com.akulaku.chat.service.api.domain.vo.message.HybridMessageRequest;
import com.akulaku.chat.service.api.domain.vo.message.MessageInfoResponse;
import com.akulaku.chat.service.api.util.AccountUtil;
import com.akulaku.platform.components.base.util.domain.ALResponse;
import com.akulaku.platform.components.serviceframework.client.annotations.ALClient;
import com.bnc.data.api.dto.im.*;
import com.bnc.data.api.service.im.TransferService;
import com.bnc.livechat.api.dto.FriendDetailsResp;
import com.bnc.livechat.api.dto.UserProfileResp;
import com.bnc.livechat.api.dto.client.DialogReq;
import com.bnc.livechat.api.dto.client.DialogResp;
import com.bnc.livechat.api.dto.message.MessageRequest;
import com.bnc.livechat.api.dto.message.MessageResponse;
import com.bnc.livechat.api.dto.message.parse.MessageInnerDto;
import com.bnc.livechat.api.dto.message.parse.MessageOutDto;
import com.bnc.livechat.api.eum.ConversationTypeEnum;
import com.bnc.livechat.api.eum.MessageTypeEnum;
import com.bnc.livechat.api.eum.MsgRequestTypeEnum;
import com.bnc.livechat.api.service.client.LivechatService;
import com.bnc.livechat.red.packet.api.constant.GrabRedPacketEnum;
import com.bnc.livechat.red.packet.api.constant.RedPacketTypeEnum;
import com.bnc.livechat.red.packet.api.constant.SplitBillContactTypeEnum;
import com.bnc.livechat.red.packet.api.core.bill.BillUtil;
import com.bnc.livechat.red.packet.api.dto.RedPacketStatusQueryReq;
import com.bnc.livechat.red.packet.api.dto.RedPacketStatusQueryResp;
import com.bnc.livechat.red.packet.api.dto.split.bill.BillPayInfo;
import com.bnc.livechat.red.packet.api.service.RedPacketService;
import com.bnc.livechat.red.packet.api.service.SplitBillService;
import com.bnc.livechat.server.common.GuavaRateLimiter;
import com.bnc.livechat.server.dto.msg.MessageQueryReq;
import com.bnc.livechat.server.dto.msg.RedPacketMsgQueryResp;
import com.bnc.livechat.server.dto.msg.SplitBillMsgQueryResp;
import com.bnc.livechat.server.dto.msg.TransferMsgQueryResp;
import com.bnc.livechat.server.manager.*;
import com.bnc.neith.basic.page.BNCPageHelper;
import com.bnc.neith.basic.response.dto.ApiResponse;
import com.bnc.neith.basic.utils.JsonUtil;
import com.bnc.neith.message.enums.LanguageEnum;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.time.*;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

@Slf4j
@Service
public class LivechatManagerImpl implements LivechatManager {

    @ALClient
    private LivechatService livechatService;

    @ALClient
    private RedPacketService redPacketService;

    @Resource
    private MembershipManager membershipManager;

    @ALClient
    private IMessageService iMessageService;

    @ALClient
    private IGroupService iGroupService;

    @Resource
    private UserManager userManager;

    @Resource
    private FriendManager friendManager;

    @ALClient
    private SplitBillService splitBillService;

    @ALClient
    private TransferService transferService;

    @ALClient
    private com.bnc.data.api.service.im.RedPacketService dbRed;

    @ALClient
    private com.bnc.data.api.service.im.SplitBillService dbSplitBill;

    @Resource
    private RedPacketManager redPacketManager;

    @Value("${message.recent.hours:48}")
    private Integer recentHours;

    @Value("${message.group.recent.limit:2000}")
    private Integer groupLimit;

    @Value("${message.group.default.name.en:Neo Group Chat}")
    private String defaultGroupNameEn;

    @Value("${message.group.default.name.in:Neo Grup Chat}")
    private String defaultGroupNameIn;

    @Override
    public ApiResponse<DialogResp> getDialogWindow(DialogReq req) {
        ALResponse<DialogResp> response = livechatService.getDialogWindow(req);

        if (Objects.nonNull(response) && response.resultIsSuccess()) {
            setupMembership(response.getData());
        }

        return ApiResponse.wapRpcResult(response);
    }

    @Override
    public ApiResponse<?> messageList(Long uid, MessageRequest req) {
        // 根据不同的类型，调用不同场景的流程编排接口
        List<MessageResponse> msgResList = new ArrayList<>(req.getPageSize());

        PagerReponse<MessageInfoResponse> pagerResponse = new PagerReponse<>();
        Instant bizStart = Instant.now();
        if (MsgRequestTypeEnum.TRANSFER.getValue().equals(req.getMsgType())) {
            // 转账消息直接查询电商侧接口，不需要关注所在群组信息
            pagerResponse = queryTransferMsg(uid, req);
        } else if (MsgRequestTypeEnum.SPLIT_BILL.getValue().equals(req.getMsgType())) {
            // 查询AA收款的消息，包括单聊和群聊消息
            pagerResponse = querySplitBillMsg(uid, req);
        } else if (MsgRequestTypeEnum.GROUP_MESSAGE.getValue().equals(req.getMsgType())) {
            // 根据uid过滤groupId集合，48小时内的
            List<String> groupIdList = queryRecentGroupId(uid);
            if (null != groupIdList && groupIdList.size() > 0) {
                pagerResponse = queryGroupMsg(uid, groupIdList, req);
            }
        } else if (MsgRequestTypeEnum.RED_PACKET_MESSAGE.getValue().equals(req.getMsgType())) {
            // 根据uid过滤groupId集合，48小时内的
            List<String> groupIdList = queryRecentGroupId(uid);

            pagerResponse = queryRedPacketMsg(uid, groupIdList, req);
        } else {
            return ApiResponse.succ(msgResList);
        }
        Instant msgQueryFinish = Instant.now();

        // 对数据进行属性补充，通用
        // 补充当前操作人的IM Account信息
        String toUserAccount = AccountUtil.getUserAccount(uid);
        List<MessageInfoResponse> resList = pagerResponse.getResList();
        if (null != resList && resList.size() > 0) {
            resList.stream().forEach(info -> {
                MessageResponse response = new MessageResponse();

                response.setId(info.getId());
                response.setChatUserAccount(info.getFromAccount());

                // 获取消息发送人的uid; 如果是群消息，fromUid为null
                Long fromUid = AccountUtil.getIdByAccount(info.getFromAccount());
                if (null != fromUid) {
                    ApiResponse<UserProfileResp> userProfile = userManager.getUserProfile(fromUid);
                    if (userProfile.isSuccess() && null != userProfile.getData()) {
                        UserProfileResp userInfo = userProfile.getData();
                        response.setChatBncAccount(userInfo.getBncAccount());
                        response.setChatName(userInfo.getNickName());
                        response.setChatPhoneNumber(userInfo.getPhoneNumber());
                        response.setUserIcon(userInfo.getAvatar());

                        FriendDetailsResp friendInfo = friendManager.getFriendDetails(uid, fromUid);
                        if (null != friendInfo) {
                            // 双方为好友关系，提取好友备注
                            response.setChatRemark(friendInfo.getRemark());
                        }

                        response.setMembership(membershipManager.getMembershipDetail(fromUid));
                    }
                }

                response.setMsg(info.getMsgContent());

                if (StringUtils.isNotBlank(info.getGroupId())) {
                    response.setConversationType(ConversationTypeEnum.GROUP.getValue());
                    response.setGroupId(info.getGroupId());

                    try {
                        GroupIdRequest request = new GroupIdRequest();
                        request.setGroupId(info.getGroupId());

                        ALResponse<com.akulaku.chat.service.api.domain.vo.group.GroupInfo> groupInfoResp = iGroupService.queryGroupDetail(request);
                        if (null != groupInfoResp.getData()) {
                            response.setGroupName(groupInfoResp.getData().getName());
                        }
                        log.info("Original group info -> {}", groupInfoResp);
                    } catch (Throwable t) {
                        log.error("Failed to invoke queryGroupDetail", t);
                    }
                } else {
                    // 单聊消息把接收人的account也加上，方便移动端使用，群聊消息不需要此信息
                    response.setToUserAccount(toUserAccount);

                    response.setConversationType(ConversationTypeEnum.CHAT.getValue());
                }

                // 解析消息内容，提取conversationType和bncType
                if (!parseMessage(response)) {
                    log.info("business process message {} parse error, skip", response.getId());
                    return;
                }
                msgResList.add(response);
            });
        }

        Instant msgFillFinish = Instant.now();
        log.info("business process 1 msg query cost {} ms", Duration.between(bizStart, msgQueryFinish).toMillis());
        log.info("business process 2 msg fill cost {} ms", Duration.between(msgQueryFinish, msgFillFinish).toMillis());

        PagerReponse<MessageResponse> msgResponse = new PagerReponse<>();
        msgResponse.setResList(msgResList);
        msgResponse.setNextSeq(pagerResponse.getNextSeq());
        return ApiResponse.succ(msgResponse);
    }

    @Override
    public ApiResponse<?> messageListV2(Long uid, MessageRequest req) {
        // 根据不同的类型，调用不同场景的流程编排接口
        List<MessageResponse> msgResList = new ArrayList<>(req.getPageSize());

        PagerReponse<MessageInfoResponse> pagerResponse = new PagerReponse<>();
        Instant bizStart = Instant.now();
        if (MsgRequestTypeEnum.TRANSFER.getValue().equals(req.getMsgType())) {
            // 转账消息直接查询电商侧接口，不需要关注所在群组信息
            pagerResponse = queryTransferMsg(uid, req);
        } else if (MsgRequestTypeEnum.SPLIT_BILL.getValue().equals(req.getMsgType())) {
            // 查询AA收款的消息，包括单聊和群聊消息
            pagerResponse = querySplitBillMsg(uid, req);
        } else if (MsgRequestTypeEnum.GROUP_MESSAGE.getValue().equals(req.getMsgType())) {
            // 根据uid过滤groupId集合，48小时内的
            List<String> groupIdList = queryRecentGroupId(uid);
            if (null != groupIdList && groupIdList.size() > 0) {
                pagerResponse = queryGroupMsg(uid, groupIdList, req);
            }
        } else if (MsgRequestTypeEnum.RED_PACKET_MESSAGE.getValue().equals(req.getMsgType())) {
            // 根据uid过滤groupId集合，48小时内的
            List<String> groupIdList = queryRecentGroupId(uid);

            pagerResponse = queryRedPacketMsg(uid, groupIdList, req);
        } else {
            return ApiResponse.succ(msgResList);
        }
        Instant msgQueryFinish = Instant.now();

        // 对数据进行属性补充，通用
        // 补充当前操作人的IM Account信息
        String toUserAccount = AccountUtil.getUserAccount(uid);
        List<MessageInfoResponse> resList = pagerResponse.getResList();
        if (null != resList && resList.size() > 0) {
            // 先轮结果集，获取对方uid集合
            Set<Long> fromUidSet = new HashSet<>(resList.size());
            resList.stream().forEach(info -> {
                Long fromUid = AccountUtil.getIdByAccount(info.getFromAccount());
                if (null != fromUid) {
                    fromUidSet.add(fromUid);
                }
            });

            List<Long> fromUidList = new ArrayList<>(fromUidSet);
            // 改成批量查询
            Instant userObtainStart = Instant.now();
            Map<Long, UserProfileResp> userMap = userManager.getUserProfiles(fromUidList);
            Instant userObtainEnd = Instant.now();
            log.info("chat message userList {} batch obtain cost {} ms", fromUidList, Duration.between(userObtainStart, userObtainEnd).toMillis());

            // 改成批量查询
            Instant friendObtainStart = Instant.now();
            Map<Long, FriendDetailsResp> friendMap = friendManager.getFriendDetailMap(uid, fromUidList);
            Instant friendObtainEnd = Instant.now();
            log.info("chat message friendList {}-{} batch obtain cost {} ms", uid, fromUidList, Duration.between(friendObtainStart, friendObtainEnd).toMillis());

            resList.stream().forEach(info -> {
                MessageResponse response = new MessageResponse();

                response.setId(info.getId());
                response.setChatUserAccount(info.getFromAccount());

                // 获取消息发送人的uid; 如果是群消息，fromUid为null
                Long fromUid = AccountUtil.getIdByAccount(info.getFromAccount());
                if (null != fromUid) {
                    UserProfileResp userInfo = userMap.get(fromUid);
                    if (null != userInfo) {
                        response.setChatBncAccount(userInfo.getBncAccount());
                        response.setChatName(userInfo.getNickName());
                        response.setChatPhoneNumber(userInfo.getPhoneNumber());
                        response.setUserIcon(userInfo.getAvatar());

                        FriendDetailsResp friendInfo = friendMap.get(fromUid);
                        if (null != friendInfo) {
                            // 双方为好友关系，提取好友备注
                            response.setChatRemark(friendInfo.getRemark());
                        }

                        response.setMembership(membershipManager.getMembershipDetail(fromUid));
                    }
                }

                response.setMsg(info.getMsgContent());

                if (StringUtils.isNotBlank(info.getGroupId())) {
                    response.setConversationType(ConversationTypeEnum.GROUP.getValue());
                    response.setGroupId(info.getGroupId());

                    try {
                        GroupIdRequest request = new GroupIdRequest();
                        request.setGroupId(info.getGroupId());

                        ALResponse<com.akulaku.chat.service.api.domain.vo.group.GroupInfo> groupInfoResp = iGroupService.queryGroupDetail(request);
                        if (null != groupInfoResp.getData()) {
                            response.setGroupName(groupInfoResp.getData().getName());
                        }
                        log.info("Original group info -> {}", groupInfoResp);
                    } catch (Throwable t) {
                        log.error("Failed to invoke queryGroupDetail", t);
                    }
                } else {
                    // 单聊消息把接收人的account也加上，方便移动端使用，群聊消息不需要此信息
                    response.setToUserAccount(toUserAccount);

                    response.setConversationType(ConversationTypeEnum.CHAT.getValue());
                }

                // 解析消息内容，提取conversationType和bncType
                if (!parseMessage(response)) {
                    log.info("business process message {} parse error, skip", response.getId());
                    return;
                }
                msgResList.add(response);
            });
        }

        Instant msgFillFinish = Instant.now();
        log.info("business process 1 msg query cost {} ms", Duration.between(bizStart, msgQueryFinish).toMillis());
        log.info("business process 2 msg fill cost {} ms", Duration.between(msgQueryFinish, msgFillFinish).toMillis());

        PagerReponse<MessageResponse> msgResponse = new PagerReponse<>();
        msgResponse.setResList(msgResList);
        msgResponse.setNextSeq(pagerResponse.getNextSeq());
        return ApiResponse.succ(msgResponse);
    }

    @Override
    public ApiResponse<BNCPageHelper<TransferMsgQueryResp>> transferMessageList(Long uid, MessageQueryReq req) {
        // 组装查询对象
        TransferRecordReq recordReq = new TransferRecordReq();
        recordReq.setUid(uid);
        recordReq.setCurrentPage(req.getCurrentPage());
        recordReq.setPageSize(req.getPageSize());

        // 开始查询
        Instant bizStart = Instant.now();
        ALResponse<BNCPageHelper<TransferRecordResp>> response = transferService.queryLastThreeMonthsTransferPaging(recordReq);
        Instant msgQueryFinish = Instant.now();

        if (response.resultIsSuccess() && null != response.getData()) {
            BNCPageHelper<TransferRecordResp> data = response.getData();
            List<TransferRecordResp> list = response.getData().getList();
            if (null != list && list.size() > 0) {
                // 对数据进行属性补充
                List<TransferMsgQueryResp> transferMsgQueryRespList = new ArrayList<>(list.size());
                list.stream().forEach(info -> {
                    TransferMsgQueryResp msgResp = new TransferMsgQueryResp();

                    // 设置会话类型和聊天类型
                    msgResp.setBncType(MessageTypeEnum.TRANSFER.getValue());
                    msgResp.setConversationType(ConversationTypeEnum.CHAT.getValue());

                    // 设置转账相关的信息
                    msgResp.setTraxId(info.getTraxId());
                    msgResp.setAmount(info.getTransferAmount());
                    msgResp.setTransactionTime(info.getTransactionTime());

                    // 对方的uid
                    Long chatUid = 0L;
                    if (uid.equals(info.getUid())) {
                        // 当前操作人为转账发起人，收款人uid即为chatUid
                        msgResp.setTransferType(1);
                        chatUid = info.getReceiverUid();
                    } else {
                        // 当前操作为收款人，转账发起人uid即为chatUid
                        msgResp.setTransferType(2);
                        chatUid = info.getUid();
                    }
                    // 设置对方uid
                    msgResp.setChatUid(chatUid);
                    try {
                        Instant userObtainStart = Instant.now();
                        ApiResponse<UserProfileResp> userProfile = userManager.getUserProfile(chatUid);
                        Instant userObtainEnd = Instant.now();
                        log.info("transfer message foreach 1 user {} obtain cost {} ms", chatUid, Duration.between(userObtainStart, userObtainEnd).toMillis());
                        if (userProfile.isSuccess() && null != userProfile.getData()) {
                            UserProfileResp userInfo = userProfile.getData();
                            msgResp.setChatBncAccount(userInfo.getBncAccount());
                            msgResp.setChatNickname(userInfo.getNickName());
                            msgResp.setChatPhoneNumber(userInfo.getPhoneNumber());
                            msgResp.setChatUserIcon(userInfo.getAvatar());

                            Instant friendObtainStart = Instant.now();
                            FriendDetailsResp friendInfo = friendManager.getFriendDetails(uid, chatUid);
                            Instant friendObtainEnd = Instant.now();
                            log.info("transfer message foreach 2 friend {}-{} obtain cost {} ms", uid, chatUid, Duration.between(friendObtainStart, friendObtainEnd).toMillis());
                            if (null != friendInfo) {
                                // 双方为好友关系，提取好友备注
                                msgResp.setChatRemark(friendInfo.getRemark());
                            }
                        }
                    } catch (Exception e) {
                        log.error("user {} invoke getUserProfile error: {}", chatUid, e);
                    }

                    transferMsgQueryRespList.add(msgResp);

                });

                Instant msgFillFinish = Instant.now();
                // 组装响应
                BNCPageHelper<TransferMsgQueryResp> pageHelper = new BNCPageHelper<>();
                pageHelper.setCurrentPage(data.getCurrentPage());
                pageHelper.setPageSize(data.getPageSize());
                pageHelper.setHasMore(data.isHasMore());
                pageHelper.setIsDownload(data.getIsDownload());
                pageHelper.setTotal(data.getTotal());
                pageHelper.setPages(data.getPages());
                pageHelper.setList(transferMsgQueryRespList);

                log.info("transfer message process 1 query cost {} ms", Duration.between(bizStart, msgQueryFinish).toMillis());
                log.info("transfer message process 2 fill cost {} ms", Duration.between(msgQueryFinish, msgFillFinish).toMillis());
                return ApiResponse.succ(pageHelper);
            }
        }
        return ApiResponse.succ();
    }

    @Override
    public ApiResponse<BNCPageHelper<TransferMsgQueryResp>> transferMessageListV2(Long uid, MessageQueryReq req) {
        // 组装查询对象
        TransferRecordReq recordReq = new TransferRecordReq();
        recordReq.setUid(uid);
        recordReq.setCurrentPage(req.getCurrentPage());
        recordReq.setPageSize(req.getPageSize());

        // 开始查询
        Instant bizStart = Instant.now();
        ALResponse<BNCPageHelper<TransferRecordResp>> response = transferService.queryLastThreeMonthsTransferPaging(recordReq);
        Instant msgQueryFinish = Instant.now();

        if (response.resultIsSuccess() && null != response.getData()) {
            BNCPageHelper<TransferRecordResp> data = response.getData();
            List<TransferRecordResp> list = response.getData().getList();
            if (null != list && list.size() > 0) {
                // 先轮结果集，获取对方uid集合
                Set<Long> chatUidSet = new HashSet<>(list.size());
                list.stream().forEach(info -> {
                    // 对方的uid
                    Long chatUid = 0L;
                    if (uid.equals(info.getUid())) {
                        // 当前操作人为转账发起人，收款人uid即为chatUid
                        chatUid = info.getReceiverUid();
                    } else {
                        // 当前操作为收款人，转账发起人uid即为chatUid
                        chatUid = info.getUid();
                    }
                    chatUidSet.add(chatUid);
                });

                List<Long> chatUidList = new ArrayList<>(chatUidSet);
                // 改成批量查询
                Instant userObtainStart = Instant.now();
                Map<Long, UserProfileResp> userMap = userManager.getUserProfiles(chatUidList);
                Instant userObtainEnd = Instant.now();
                log.info("transfer message userList {} batch obtain cost {} ms", chatUidList, Duration.between(userObtainStart, userObtainEnd).toMillis());

                // 改成批量查询
                Instant friendObtainStart = Instant.now();
                Map<Long, FriendDetailsResp> friendMap = friendManager.getFriendDetailMap(uid, chatUidList);
                Instant friendObtainEnd = Instant.now();
                log.info("transfer message friendList {}-{} batch obtain cost {} ms", uid, chatUidList, Duration.between(friendObtainStart, friendObtainEnd).toMillis());

                // 对数据进行属性补充
                List<TransferMsgQueryResp> transferMsgQueryRespList = new ArrayList<>(list.size());
                list.stream().forEach(info -> {
                    TransferMsgQueryResp msgResp = new TransferMsgQueryResp();

                    // 设置会话类型和聊天类型
                    msgResp.setBncType(MessageTypeEnum.TRANSFER.getValue());
                    msgResp.setConversationType(ConversationTypeEnum.CHAT.getValue());

                    // 设置转账相关的信息
                    msgResp.setTraxId(info.getTraxId());
                    msgResp.setAmount(info.getTransferAmount());
                    msgResp.setTransactionTime(info.getTransactionTime());

                    // 对方的uid
                    Long chatUid = 0L;
                    if (uid.equals(info.getUid())) {
                        // 当前操作人为转账发起人，收款人uid即为chatUid
                        msgResp.setTransferType(1);
                        chatUid = info.getReceiverUid();
                    } else {
                        // 当前操作为收款人，转账发起人uid即为chatUid
                        msgResp.setTransferType(2);
                        chatUid = info.getUid();
                    }
                    // 设置对方uid
                    msgResp.setChatUid(chatUid);
                    try {

                        UserProfileResp userInfo = userMap.get(chatUid);
                        if (null != userInfo) {
                            msgResp.setChatBncAccount(userInfo.getBncAccount());
                            msgResp.setChatNickname(userInfo.getNickName());
                            msgResp.setChatPhoneNumber(userInfo.getPhoneNumber());
                            msgResp.setChatUserIcon(userInfo.getAvatar());


                            FriendDetailsResp friendInfo = friendMap.get(chatUid);
                            if (null != friendInfo) {
                                // 双方为好友关系，提取好友备注
                                msgResp.setChatRemark(friendInfo.getRemark());
                            }
                        }
                    } catch (Exception e) {
                        log.error("user {} invoke getUserProfile error: {}", chatUid, e);
                    }

                    transferMsgQueryRespList.add(msgResp);

                });

                Instant msgFillFinish = Instant.now();
                // 组装响应
                BNCPageHelper<TransferMsgQueryResp> pageHelper = new BNCPageHelper<>();
                pageHelper.setCurrentPage(data.getCurrentPage());
                pageHelper.setPageSize(data.getPageSize());
                pageHelper.setHasMore(data.isHasMore());
                pageHelper.setIsDownload(data.getIsDownload());
                pageHelper.setTotal(data.getTotal());
                pageHelper.setPages(data.getPages());
                pageHelper.setList(transferMsgQueryRespList);

                log.info("transfer message process 1 query cost {} ms", Duration.between(bizStart, msgQueryFinish).toMillis());
                log.info("transfer message process 2 fill cost {} ms", Duration.between(msgQueryFinish, msgFillFinish).toMillis());
                return ApiResponse.succ(pageHelper);
            }
        }
        return ApiResponse.succ();
    }

    @Override
    public ApiResponse<BNCPageHelper<RedPacketMsgQueryResp>> redPacketMessageList(Long uid, String languageId, MessageQueryReq req) {
        // 组装查询对象
        RelatedRedPacketReq redPacketReq = new RelatedRedPacketReq();
        redPacketReq.setUid(uid);
        redPacketReq.setAcceptedUid(uid);
        redPacketReq.setCurrentPage(req.getCurrentPage());
        redPacketReq.setPageSize(req.getPageSize());

        // 开始查询
        Instant bizStart = Instant.now();
        // 根据uid过滤groupId集合，48小时内的
        List<String> groupIdList = queryRecentGroupId(uid);
        redPacketReq.setGroupIdList(groupIdList);

        Instant groupQueryFinish = Instant.now();

        ALResponse<BNCPageHelper<RelatedRedPacketResp>> response = dbRed.queryRedRecordsInRecentThreeMPaging(redPacketReq);
        Instant msgQueryFinish = Instant.now();

        if (response.resultIsSuccess() && null != response.getData()) {
            BNCPageHelper<RelatedRedPacketResp> data = response.getData();
            List<RelatedRedPacketResp> list = response.getData().getList();
            if (null != list && list.size() > 0) {
                // 对数据进行属性补充
                List<RedPacketMsgQueryResp> redPacketMsgQueryRespList = new ArrayList<>(list.size());
                list.stream().forEach(info -> {
                    RedPacketMsgQueryResp redPacketResp = new RedPacketMsgQueryResp();

                    redPacketResp.setPacketId(String.valueOf(info.getPacketId()));
                    redPacketResp.setPacketStatus(info.getPacketStatus());
                    redPacketResp.setBlessing(info.getBlessingWords());
                    redPacketResp.setCoverId(info.getCoverId());
                    redPacketResp.setCreateTime(info.getTransferTime().getTime());
                    // 计算红包剩余可领取金额
                    if (Objects.nonNull(info.getTotalAmount()) && Objects.nonNull(info.getAcceptTotalAmount())) {
                        redPacketResp.setTotalAmount(info.getTotalAmount());
                        redPacketResp.setAvailableAmount(info.getTotalAmount().subtract(info.getAcceptTotalAmount()));
                    }

                    // 判断是否为群红包
                    if (!Objects.equals(RedPacketTypeEnum.SINGLE.getValue(), info.getPacketType())) {
                        redPacketResp.setBncType(MessageTypeEnum.GROUP_RED_PACKET_MESSAGE.getValue());
                        redPacketResp.setConversationType(ConversationTypeEnum.GROUP.getValue());

                        // 获取群id
                        String groupId = info.getAcceptScope();
                        redPacketResp.setGroupId(groupId);

                        boolean useDefaultGroupName = false;
                        try {
                            GroupIdRequest groupIdRequest = new GroupIdRequest();
                            groupIdRequest.setGroupId(groupId);
                            Instant groupInfoStart = Instant.now();
                            ALResponse<GroupBaseInfo> groupBaseInfoRes = iGroupService.queryGroupBaseInfo(groupIdRequest);
                            Instant groupInfoEnd = Instant.now();
                            log.info("red packet foreach 1 group {} info cost {} ms", groupId, Duration.between(groupInfoStart, groupInfoEnd).toMillis());
                            if (groupBaseInfoRes.resultIsSuccess() && null != groupBaseInfoRes.getData()) {
                                GroupBaseInfo groupInfo = groupBaseInfoRes.getData();
                                redPacketResp.setGroupName(groupInfo.getName());
                                redPacketResp.setChatUserIcon(groupInfo.getFaceUrl());
                            } else {
                                useDefaultGroupName = true;
                                log.error("fetch group {} info error", groupId);
                            }
                        } catch (Exception e) {
                            useDefaultGroupName = true;
                            log.error("group {} invoke queryGroupBaseInfo error", groupId);
                        }

                        if (useDefaultGroupName) {
                            if (LanguageEnum.EN.getLanguageId().equals(languageId)) {
                                redPacketResp.setGroupName(defaultGroupNameEn);
                            } else {
                                redPacketResp.setGroupName(defaultGroupNameIn);
                            }
                        }
                    } else {
                        // 单聊红包设置会话信息
                        redPacketResp.setBncType(MessageTypeEnum.RED_PACKET.getValue());
                        redPacketResp.setConversationType(ConversationTypeEnum.CHAT.getValue());

                        // 判断红包是自己发的，还是别人发的，设置对方的uid信息
                        Long oppositeUid;
                        Long scopeUid = Long.parseLong(info.getAcceptScope());
                        if (Objects.equals(uid, scopeUid)) {
                            // 如果当前操作人是红包接收人，取红包的发送人作为对方uid
                            oppositeUid = info.getUid();
                        } else {
                            oppositeUid = scopeUid;
                        }

                        Instant userObtainStart = Instant.now();
                        ApiResponse<UserProfileResp> receiverProfile = userManager.getUserProfile(oppositeUid);
                        Instant userObtainEnd = Instant.now();
                        log.info("red packet foreach 2 user {} obtain cost {} ms", oppositeUid, Duration.between(userObtainStart, userObtainEnd).toMillis());
                        if (receiverProfile.isSuccess() && null != receiverProfile.getData()) {
                            UserProfileResp oppositeInfo = receiverProfile.getData();
                            redPacketResp.setOppositeUid(oppositeUid);
                            redPacketResp.setOppositeBncAccount(oppositeInfo.getBncAccount());
                            redPacketResp.setOppositeNickname(oppositeInfo.getNickName());
                            redPacketResp.setOppositePhoneNumber(oppositeInfo.getPhoneNumber());
                            redPacketResp.setOppositeUserIcon(oppositeInfo.getAvatar());

                            // 取自己给对方的备注信息
                            Instant friendObtainStart = Instant.now();
                            FriendDetailsResp friendInfo = friendManager.getFriendDetails(uid, oppositeUid);
                            Instant friendObtainEnd = Instant.now();
                            log.info("red packet foreach 3 friend {}-{} obtain cost {} ms", uid, oppositeUid, Duration.between(friendObtainStart, friendObtainEnd).toMillis());
                            if (null != friendInfo) {
                                // 双方为好友关系，提取好友备注
                                redPacketResp.setOppositeRemark(friendInfo.getRemark());
                            }
                        }
                    }

                    // 补充红包发送人信息
                    redPacketResp.setChatUid(info.getUid());
                    Instant chatUserObtainStart = Instant.now();
                    ApiResponse<UserProfileResp> userProfile = userManager.getUserProfile(info.getUid());
                    Instant chatUserObtainEnd = Instant.now();
                    log.info("red packet foreach 4 chatUser {} obtain cost {} ms", info.getUid(), Duration.between(chatUserObtainStart, chatUserObtainEnd).toMillis());
                    if (userProfile.isSuccess() && null != userProfile.getData()) {
                        UserProfileResp userInfo = userProfile.getData();
                        redPacketResp.setChatBncAccount(userInfo.getBncAccount());
                        redPacketResp.setChatNickname(userInfo.getNickName());
                        redPacketResp.setChatPhoneNumber(userInfo.getPhoneNumber());
                        redPacketResp.setChatUserIcon(userInfo.getAvatar());

                        // 判断红包是自己发的，还是别人发的
                        if (!Objects.equals(uid, info.getUid())) {
                            // 别人发的红包，尝试提取备注信息
                            Instant chatFriendObtainStart = Instant.now();
                            FriendDetailsResp friendInfo = friendManager.getFriendDetails(uid, info.getUid());
                            Instant chatFriendObtainEnd = Instant.now();
                            log.info("red packet foreach 5 chatFriend {}-{} obtain cost {} ms", uid, info.getUid(), Duration.between(chatFriendObtainStart, chatFriendObtainEnd).toMillis());
                            if (null != friendInfo) {
                                // 双方为好友关系，提取好友备注
                                redPacketResp.setChatRemark(friendInfo.getRemark());
                            }
                        }
                    }

                    // 查看当前操作人，这个红包的领取状态
                    RedPacketStatusQueryReq statusQueryReq = new RedPacketStatusQueryReq();
                    statusQueryReq.setPacketId(info.getPacketId());
                    statusQueryReq.setUid(uid);
                    Instant redPacketQueryStart = Instant.now();
                    ApiResponse<RedPacketStatusQueryResp> redPacketStatus4Grab = redPacketManager.getRedPacketStatus4Grab(statusQueryReq);
                    Instant redPacketQueryEnd = Instant.now();
                    log.info("red packet foreach 6 RedPacket {} query cost {} ms", info.getPacketId(), Duration.between(redPacketQueryStart, redPacketQueryEnd).toMillis());
                    if (redPacketStatus4Grab.isSuccess() && null != redPacketStatus4Grab.getData() && null != redPacketStatus4Grab.getData().getStatus()) {
                        redPacketResp.setStatus(redPacketStatus4Grab.getData().getStatus());
                        redPacketResp.setAcceptedAmount(redPacketStatus4Grab.getData().getAmount());
                    } else {
                        // 红包状态查询失败时，设置兜底状态为2
                        redPacketResp.setStatus(GrabRedPacketEnum.EXPIRED.getValue());
                    }

                    redPacketMsgQueryRespList.add(redPacketResp);
                });

                Instant msgFillFinish = Instant.now();
                // 组装响应
                BNCPageHelper<RedPacketMsgQueryResp> pageHelper = new BNCPageHelper<>();
                pageHelper.setCurrentPage(data.getCurrentPage());
                pageHelper.setPageSize(data.getPageSize());
                pageHelper.setHasMore(data.isHasMore());
                pageHelper.setIsDownload(data.getIsDownload());
                pageHelper.setTotal(data.getTotal());
                pageHelper.setPages(data.getPages());
                pageHelper.setList(redPacketMsgQueryRespList);

                log.info("red packet process 1 group query cost {} ms", Duration.between(bizStart, groupQueryFinish).toMillis());
                log.info("red packet process 2 message query cost {} ms", Duration.between(groupQueryFinish, msgQueryFinish).toMillis());
                log.info("red packet process 3 fill cost {} ms", Duration.between(msgQueryFinish, msgFillFinish).toMillis());
                return ApiResponse.succ(pageHelper);
            }
        }
        return ApiResponse.succ();
    }

    @Override
    public ApiResponse<BNCPageHelper<RedPacketMsgQueryResp>> redPacketMessageListV2(Long uid, String languageId, MessageQueryReq req) {
        // 组装查询对象
        RelatedRedPacketReq redPacketReq = new RelatedRedPacketReq();
        redPacketReq.setUid(uid);
        redPacketReq.setAcceptedUid(uid);
        redPacketReq.setCurrentPage(req.getCurrentPage());
        redPacketReq.setPageSize(req.getPageSize());

        // 开始查询
        Instant bizStart = Instant.now();
        // 根据uid过滤groupId集合，48小时内的
        List<String> groupIdList = queryRecentGroupId(uid);
        redPacketReq.setGroupIdList(groupIdList);

        Instant groupQueryFinish = Instant.now();

        ALResponse<BNCPageHelper<RelatedRedPacketResp>> response = dbRed.queryRedRecordsInRecentThreeMPaging(redPacketReq);
        Instant msgQueryFinish = Instant.now();

        if (response.resultIsSuccess() && null != response.getData()) {
            BNCPageHelper<RelatedRedPacketResp> data = response.getData();
            List<RelatedRedPacketResp> list = response.getData().getList();
            if (null != list && list.size() > 0) {
                // 先轮结果集，获取对方uid集合
                Set<Long> oppositeUidSet = new HashSet<>(list.size());
                list.stream().forEach(info -> {
                    if (Objects.equals(RedPacketTypeEnum.SINGLE.getValue(), info.getPacketType())) {
                        // 单聊场景才需要获取对方信息
                        // 判断红包是自己发的，还是别人发的，设置对方的uid信息
                        Long oppositeUid;
                        Long scopeUid = Long.parseLong(info.getAcceptScope());
                        if (Objects.equals(uid, scopeUid)) {
                            // 如果当前操作人是红包接收人，取红包的发送人作为对方uid
                            oppositeUid = info.getUid();
                        } else {
                            oppositeUid = scopeUid;
                        }
                        oppositeUidSet.add(oppositeUid);
                    }
                    oppositeUidSet.add(info.getUid());
                });

                List<Long> oppositeUidList = new ArrayList<>(oppositeUidSet);
                // 改成批量查询
                Instant userObtainStart = Instant.now();
                Map<Long, UserProfileResp> userMap = userManager.getUserProfiles(oppositeUidList);
                Instant userObtainEnd = Instant.now();
                log.info("red packet message userList {} batch obtain cost {} ms", oppositeUidList, Duration.between(userObtainStart, userObtainEnd).toMillis());

                // 改成批量查询
                Instant friendObtainStart = Instant.now();
                Map<Long, FriendDetailsResp> friendMap = friendManager.getFriendDetailMap(uid, oppositeUidList);
                Instant friendObtainEnd = Instant.now();
                log.info("red packet message friendList {}-{} batch obtain cost {} ms", uid, oppositeUidList, Duration.between(friendObtainStart, friendObtainEnd).toMillis());


                // 对数据进行属性补充
                List<RedPacketMsgQueryResp> redPacketMsgQueryRespList = new ArrayList<>(list.size());
                list.stream().forEach(info -> {
                    RedPacketMsgQueryResp redPacketResp = new RedPacketMsgQueryResp();

                    redPacketResp.setPacketId(String.valueOf(info.getPacketId()));
                    redPacketResp.setPacketStatus(info.getPacketStatus());
                    redPacketResp.setBlessing(info.getBlessingWords());
                    redPacketResp.setCoverId(info.getCoverId());
                    redPacketResp.setCreateTime(info.getTransferTime().getTime());
                    // 计算红包剩余可领取金额
                    if (Objects.nonNull(info.getTotalAmount()) && Objects.nonNull(info.getAcceptTotalAmount())) {
                        redPacketResp.setTotalAmount(info.getTotalAmount());
                        redPacketResp.setAvailableAmount(info.getTotalAmount().subtract(info.getAcceptTotalAmount()));
                    }

                    // 判断是否为群红包
                    if (!Objects.equals(RedPacketTypeEnum.SINGLE.getValue(), info.getPacketType())) {
                        redPacketResp.setBncType(MessageTypeEnum.GROUP_RED_PACKET_MESSAGE.getValue());
                        redPacketResp.setConversationType(ConversationTypeEnum.GROUP.getValue());

                        // 获取群id
                        String groupId = info.getAcceptScope();
                        redPacketResp.setGroupId(groupId);

                        boolean useDefaultGroupName = false;
                        try {
                            GroupIdRequest groupIdRequest = new GroupIdRequest();
                            groupIdRequest.setGroupId(groupId);
                            Instant groupInfoStart = Instant.now();
                            ALResponse<GroupBaseInfo> groupBaseInfoRes = iGroupService.queryGroupBaseInfo(groupIdRequest);
                            Instant groupInfoEnd = Instant.now();
                            log.info("red packet foreach 1 group {} info cost {} ms", groupId, Duration.between(groupInfoStart, groupInfoEnd).toMillis());
                            if (groupBaseInfoRes.resultIsSuccess() && null != groupBaseInfoRes.getData()) {
                                GroupBaseInfo groupInfo = groupBaseInfoRes.getData();
                                redPacketResp.setGroupName(groupInfo.getName());
                                redPacketResp.setChatUserIcon(groupInfo.getFaceUrl());
                            } else {
                                useDefaultGroupName = true;
                                log.error("fetch group {} info error", groupId);
                            }
                        } catch (Exception e) {
                            useDefaultGroupName = true;
                            log.error("group {} invoke queryGroupBaseInfo error", groupId);
                        }

                        if (useDefaultGroupName) {
                            if (LanguageEnum.EN.getLanguageId().equals(languageId)) {
                                redPacketResp.setGroupName(defaultGroupNameEn);
                            } else {
                                redPacketResp.setGroupName(defaultGroupNameIn);
                            }
                        }
                    } else {
                        // 单聊红包设置会话信息
                        redPacketResp.setBncType(MessageTypeEnum.RED_PACKET.getValue());
                        redPacketResp.setConversationType(ConversationTypeEnum.CHAT.getValue());

                        // 判断红包是自己发的，还是别人发的，设置对方的uid信息
                        Long oppositeUid;
                        Long scopeUid = Long.parseLong(info.getAcceptScope());
                        if (Objects.equals(uid, scopeUid)) {
                            // 如果当前操作人是红包接收人，取红包的发送人作为对方uid
                            oppositeUid = info.getUid();
                        } else {
                            oppositeUid = scopeUid;
                        }

                        UserProfileResp oppositeInfo = userMap.get(oppositeUid);
                        if (null != oppositeInfo) {
                            redPacketResp.setOppositeUid(oppositeUid);
                            redPacketResp.setOppositeBncAccount(oppositeInfo.getBncAccount());
                            redPacketResp.setOppositeNickname(oppositeInfo.getNickName());
                            redPacketResp.setOppositePhoneNumber(oppositeInfo.getPhoneNumber());
                            redPacketResp.setOppositeUserIcon(oppositeInfo.getAvatar());

                            // 取自己给对方的备注信息
                            FriendDetailsResp friendInfo = friendMap.get(oppositeUid);
                            if (null != friendInfo) {
                                // 双方为好友关系，提取好友备注
                                redPacketResp.setOppositeRemark(friendInfo.getRemark());
                            }
                        }
                    }

                    // 补充红包发送人信息
                    redPacketResp.setChatUid(info.getUid());
                    UserProfileResp userInfo = userMap.get(info.getUid());
                    if (null != userInfo) {
                        redPacketResp.setChatBncAccount(userInfo.getBncAccount());
                        redPacketResp.setChatNickname(userInfo.getNickName());
                        redPacketResp.setChatPhoneNumber(userInfo.getPhoneNumber());
                        redPacketResp.setChatUserIcon(userInfo.getAvatar());

                        // 判断红包是自己发的，还是别人发的
                        if (!Objects.equals(uid, info.getUid())) {
                            // 别人发的红包，尝试提取备注信息
                            FriendDetailsResp friendInfo = friendMap.get(info.getUid());
                            if (null != friendInfo) {
                                // 双方为好友关系，提取好友备注
                                redPacketResp.setChatRemark(friendInfo.getRemark());
                            }
                        }
                    }

                    // 查看当前操作人，这个红包的领取状态
                    RedPacketStatusQueryReq statusQueryReq = new RedPacketStatusQueryReq();
                    statusQueryReq.setPacketId(info.getPacketId());
                    statusQueryReq.setUid(uid);
                    Instant redPacketQueryStart = Instant.now();
                    ApiResponse<RedPacketStatusQueryResp> redPacketStatus4Grab = redPacketManager.getRedPacketStatus4Grab(statusQueryReq);
                    Instant redPacketQueryEnd = Instant.now();
                    log.info("red packet foreach 6 RedPacket {} query cost {} ms", info.getPacketId(), Duration.between(redPacketQueryStart, redPacketQueryEnd).toMillis());
                    if (redPacketStatus4Grab.isSuccess() && null != redPacketStatus4Grab.getData() && null != redPacketStatus4Grab.getData().getStatus()) {
                        redPacketResp.setStatus(redPacketStatus4Grab.getData().getStatus());
                        redPacketResp.setAcceptedAmount(redPacketStatus4Grab.getData().getAmount());
                    } else {
                        // 红包状态查询失败时，设置兜底状态为2
                        redPacketResp.setStatus(GrabRedPacketEnum.EXPIRED.getValue());
                    }

                    redPacketMsgQueryRespList.add(redPacketResp);
                });

                Instant msgFillFinish = Instant.now();
                // 组装响应
                BNCPageHelper<RedPacketMsgQueryResp> pageHelper = new BNCPageHelper<>();
                pageHelper.setCurrentPage(data.getCurrentPage());
                pageHelper.setPageSize(data.getPageSize());
                pageHelper.setHasMore(data.isHasMore());
                pageHelper.setIsDownload(data.getIsDownload());
                pageHelper.setTotal(data.getTotal());
                pageHelper.setPages(data.getPages());
                pageHelper.setList(redPacketMsgQueryRespList);

                log.info("red packet process 1 group query cost {} ms", Duration.between(bizStart, groupQueryFinish).toMillis());
                log.info("red packet process 2 message query cost {} ms", Duration.between(groupQueryFinish, msgQueryFinish).toMillis());
                log.info("red packet process 3 fill cost {} ms", Duration.between(msgQueryFinish, msgFillFinish).toMillis());
                return ApiResponse.succ(pageHelper);
            }
        }
        return ApiResponse.succ();
    }

    @Override
    public ApiResponse<BNCPageHelper<SplitBillMsgQueryResp>> splitBillMessageList(Long uid, String languageId, MessageQueryReq req) {
        // 组装查询对象
        SplitBillReq splitBillReq = new SplitBillReq();
        splitBillReq.setUid(uid);
        splitBillReq.setCurrentPage(req.getCurrentPage());
        splitBillReq.setPageSize(req.getPageSize());
        // 开始查询
        Instant bizStart = Instant.now();
        ALResponse<BNCPageHelper<SplitBillResp>> response = dbSplitBill.querySplitBillRecThreeMPaging(splitBillReq);
        Instant msgQueryFinish = Instant.now();

        if (response.resultIsSuccess() && null != response.getData()) {
            BNCPageHelper<SplitBillResp> data = response.getData();
            List<SplitBillResp> list = response.getData().getList();
            if (null != list && list.size() > 0) {
                // 对数据进行属性补充
                List<SplitBillMsgQueryResp> splitBillMsgQueryRespList = new ArrayList<>(list.size());
                list.stream().forEach(info -> {
                    SplitBillMsgQueryResp msgResp = new SplitBillMsgQueryResp();

                    msgResp.setBillId(BillUtil.encryptBillId(info.getBillId()));
                    msgResp.setStatus(info.getStatus());
                    msgResp.setAmount(info.getTotalAmount());
                    msgResp.setCreateTime(info.getCreateTime().getTime());
                    msgResp.setBncType(MessageTypeEnum.SPLIT_BILL.getValue());

                    // 判断是否为群收款或多人收款
                    if (!Objects.equals(SplitBillContactTypeEnum.SINGLE.getValue(), info.getContactType())) {
                        msgResp.setConversationType(ConversationTypeEnum.GROUP.getValue());

                        // 获取群id
                        String groupId = info.getScope();
                        msgResp.setGroupId(groupId);

                        boolean useDefaultGroupName = false;
                        try {
                            GroupIdRequest groupIdRequest = new GroupIdRequest();
                            groupIdRequest.setGroupId(groupId);

                            Instant groupInfoStart = Instant.now();
                            ALResponse<GroupBaseInfo> groupBaseInfoRes = iGroupService.queryGroupBaseInfo(groupIdRequest);
                            Instant groupInfoEnd = Instant.now();
                            log.info("split bill foreach 1 group {} info cost {} ms", groupId, Duration.between(groupInfoStart, groupInfoEnd).toMillis());

                            if (groupBaseInfoRes.resultIsSuccess() && null != groupBaseInfoRes.getData()) {
                                GroupBaseInfo groupInfo = groupBaseInfoRes.getData();
                                msgResp.setGroupName(groupInfo.getName());
                                msgResp.setChatUserIcon(groupInfo.getFaceUrl());
                            } else {
                                useDefaultGroupName = true;
                                log.error("fetch group {} info error", groupId);
                            }
                        } catch (Exception e) {
                            useDefaultGroupName = true;
                            log.error("group {} invoke queryGroupBaseInfo error", groupId);
                        }

                        if (useDefaultGroupName) {
                            if (LanguageEnum.EN.getLanguageId().equals(languageId)) {
                                msgResp.setGroupName(defaultGroupNameEn);
                            } else {
                                msgResp.setGroupName(defaultGroupNameIn);
                            }
                        }
                    } else {
                        // 单聊AA收款设置会话信息
                        msgResp.setConversationType(ConversationTypeEnum.CHAT.getValue());

                        // 判断AA收款是自己发的，还是别人发的，设置对方的uid信息
                        Long oppositeUid;
                        Long scopeUid = Long.parseLong(info.getScope());
                        if (Objects.equals(uid, scopeUid)) {
                            // 如果当前操作人是红包接收人，取红包的发送人作为对方uid
                            oppositeUid = info.getInitiator();
                        } else {
                            oppositeUid = scopeUid;
                        }

                        Instant userObtainStart = Instant.now();
                        ApiResponse<UserProfileResp> receiverProfile = userManager.getUserProfile(oppositeUid);
                        Instant userObtainEnd = Instant.now();
                        log.info("split bill foreach 2 user {} obtain cost {} ms", oppositeUid, Duration.between(userObtainStart, userObtainEnd).toMillis());

                        if (receiverProfile.isSuccess() && null != receiverProfile.getData()) {
                            UserProfileResp oppositeInfo = receiverProfile.getData();
                            msgResp.setOppositeUid(oppositeUid);
                            msgResp.setOppositeBncAccount(oppositeInfo.getBncAccount());
                            msgResp.setOppositeNickname(oppositeInfo.getNickName());
                            msgResp.setOppositePhoneNumber(oppositeInfo.getPhoneNumber());
                            msgResp.setOppositeUserIcon(oppositeInfo.getAvatar());

                            // 取自己给对方的备注信息
                            Instant friendObtainStart = Instant.now();
                            FriendDetailsResp friendInfo = friendManager.getFriendDetails(uid, oppositeUid);
                            Instant friendObtainEnd = Instant.now();
                            log.info("split bill foreach 3 friend {}-{} obtain cost {} ms", uid, oppositeUid, Duration.between(friendObtainStart, friendObtainEnd).toMillis());

                            if (null != friendInfo) {
                                // 双方为好友关系，提取好友备注
                                msgResp.setOppositeRemark(friendInfo.getRemark());
                            }
                        }
                    }

                    // 补充AA收款发送人信息
                    msgResp.setChatUid(info.getInitiator());

                    Instant initiatorObtainStart = Instant.now();
                    ApiResponse<UserProfileResp> userProfile = userManager.getUserProfile(info.getInitiator());
                    Instant initiatorObtainEnd = Instant.now();
                    log.info("split bill foreach 4 user {} obtain cost {} ms", info.getInitiator(), Duration.between(initiatorObtainStart, initiatorObtainEnd).toMillis());

                    if (userProfile.isSuccess() && null != userProfile.getData()) {
                        UserProfileResp userInfo = userProfile.getData();
                        msgResp.setChatBncAccount(userInfo.getBncAccount());
                        msgResp.setChatNickname(userInfo.getNickName());
                        msgResp.setChatPhoneNumber(userInfo.getPhoneNumber());
                        msgResp.setChatUserIcon(userInfo.getAvatar());

                        // 判断收款是自己发的，还是别人发的
                        if (!Objects.equals(uid, info.getInitiator())) {
                            // 别人发的AA收款，提取备注信息
                            Instant initiatorFriendObtainStart = Instant.now();
                            FriendDetailsResp friendInfo = friendManager.getFriendDetails(uid, info.getInitiator());
                            Instant initiatorFriendObtainEnd = Instant.now();
                            log.info("split bill foreach 5 friend {}-{} obtain cost {} ms", uid, info.getInitiator(), Duration.between(initiatorFriendObtainStart, initiatorFriendObtainEnd).toMillis());

                            if (null != friendInfo) {
                                // 双方为好友关系，提取好友备注
                                msgResp.setChatRemark(friendInfo.getRemark());
                            }
                        }
                    }

                    // 提取这笔AA收款当前操作人的支付状态
                    Instant splitBillInfoStart = Instant.now();
                    ALResponse<BillPayInfo> currentUser = splitBillService.getSplitBillPayInfoByParticipant(info.getBillId(), uid);
                    Instant splitBillInfoEnd = Instant.now();
                    log.info("split bill foreach 6 SplitBill {} query cost {} ms", info.getBillId(), Duration.between(splitBillInfoStart, splitBillInfoEnd).toMillis());

                    if (currentUser.resultIsSuccess() && Objects.nonNull(currentUser.getData())) {
                        BillPayInfo billPayInfo = currentUser.getData();
                        msgResp.setPayStatus(billPayInfo.getPayStatus());
                        msgResp.setPayAmount(billPayInfo.getAmount());
                    }

                    splitBillMsgQueryRespList.add(msgResp);
                });

                Instant msgFillFinish = Instant.now();
                // 组装响应
                BNCPageHelper<SplitBillMsgQueryResp> pageHelper = new BNCPageHelper<>();
                pageHelper.setCurrentPage(data.getCurrentPage());
                pageHelper.setPageSize(data.getPageSize());
                pageHelper.setHasMore(data.isHasMore());
                pageHelper.setIsDownload(data.getIsDownload());
                pageHelper.setTotal(data.getTotal());
                pageHelper.setPages(data.getPages());
                pageHelper.setList(splitBillMsgQueryRespList);

                log.info("split bill message process 1 query cost {} ms", Duration.between(bizStart, msgQueryFinish).toMillis());
                log.info("split bill message process 2 fill cost {} ms", Duration.between(msgQueryFinish, msgFillFinish).toMillis());
                return ApiResponse.succ(pageHelper);
            }
        }
        return ApiResponse.succ();
    }

    @Override
    public ApiResponse<BNCPageHelper<SplitBillMsgQueryResp>> splitBillMessageListV2(Long uid, String languageId, MessageQueryReq req) {
        // 组装查询对象
        SplitBillReq splitBillReq = new SplitBillReq();
        splitBillReq.setUid(uid);
        splitBillReq.setCurrentPage(req.getCurrentPage());
        splitBillReq.setPageSize(req.getPageSize());
        // 开始查询
        Instant bizStart = Instant.now();
        ALResponse<BNCPageHelper<SplitBillResp>> response = dbSplitBill.querySplitBillRecThreeMPaging(splitBillReq);
        Instant msgQueryFinish = Instant.now();

        if (response.resultIsSuccess() && null != response.getData()) {
            BNCPageHelper<SplitBillResp> data = response.getData();
            List<SplitBillResp> list = response.getData().getList();
            if (null != list && list.size() > 0) {
                // 先轮结果集，获取对方uid集合
                Set<Long> oppositeUidSet = new HashSet<>(list.size());
                list.stream().forEach(info -> {
                    // 对方的uid
                    if (Objects.equals(SplitBillContactTypeEnum.SINGLE.getValue(), info.getContactType())) {
                        // 单聊才需要处理对方的uid
                        Long oppositeUid = 0L;
                        Long scopeUid = Long.parseLong(info.getScope());
                        if (Objects.equals(uid, scopeUid)) {
                            // 如果当前操作人是红包接收人，取红包的发送人作为对方uid
                            oppositeUid = info.getInitiator();
                        } else {
                            oppositeUid = scopeUid;
                        }
                        oppositeUidSet.add(oppositeUid);
                    }
                    oppositeUidSet.add(info.getInitiator());
                });

                List<Long> oppositeUidList = new ArrayList<>(oppositeUidSet);
                // 改成批量查询
                Instant userObtainStart = Instant.now();
                Map<Long, UserProfileResp> userMap = userManager.getUserProfiles(oppositeUidList);
                Instant userObtainEnd = Instant.now();
                log.info("split bill message userList {} batch obtain cost {} ms", oppositeUidList, Duration.between(userObtainStart, userObtainEnd).toMillis());

                // 改成批量查询
                Instant friendObtainStart = Instant.now();
                Map<Long, FriendDetailsResp> friendMap = friendManager.getFriendDetailMap(uid, oppositeUidList);
                Instant friendObtainEnd = Instant.now();
                log.info("split bill message friendList {}-{} batch obtain cost {} ms", uid, oppositeUidList, Duration.between(friendObtainStart, friendObtainEnd).toMillis());

                // 对数据进行属性补充
                List<SplitBillMsgQueryResp> splitBillMsgQueryRespList = new ArrayList<>(list.size());
                list.stream().forEach(info -> {
                    SplitBillMsgQueryResp msgResp = new SplitBillMsgQueryResp();

                    msgResp.setBillId(BillUtil.encryptBillId(info.getBillId()));
                    msgResp.setStatus(info.getStatus());
                    msgResp.setAmount(info.getTotalAmount());
                    msgResp.setCreateTime(info.getCreateTime().getTime());
                    msgResp.setBncType(MessageTypeEnum.SPLIT_BILL.getValue());

                    // 判断是否为群收款或多人收款
                    if (!Objects.equals(SplitBillContactTypeEnum.SINGLE.getValue(), info.getContactType())) {
                        msgResp.setConversationType(ConversationTypeEnum.GROUP.getValue());

                        // 获取群id
                        String groupId = info.getScope();
                        msgResp.setGroupId(groupId);

                        boolean useDefaultGroupName = false;
                        try {
                            GroupIdRequest groupIdRequest = new GroupIdRequest();
                            groupIdRequest.setGroupId(groupId);

                            Instant groupInfoStart = Instant.now();
                            ALResponse<GroupBaseInfo> groupBaseInfoRes = iGroupService.queryGroupBaseInfo(groupIdRequest);
                            Instant groupInfoEnd = Instant.now();
                            log.info("split bill foreach 1 group {} info cost {} ms", groupId, Duration.between(groupInfoStart, groupInfoEnd).toMillis());

                            if (groupBaseInfoRes.resultIsSuccess() && null != groupBaseInfoRes.getData()) {
                                GroupBaseInfo groupInfo = groupBaseInfoRes.getData();
                                msgResp.setGroupName(groupInfo.getName());
                                msgResp.setChatUserIcon(groupInfo.getFaceUrl());
                            } else {
                                useDefaultGroupName = true;
                                log.error("fetch group {} info error", groupId);
                            }
                        } catch (Exception e) {
                            useDefaultGroupName = true;
                            log.error("group {} invoke queryGroupBaseInfo error", groupId);
                        }

                        if (useDefaultGroupName) {
                            if (LanguageEnum.EN.getLanguageId().equals(languageId)) {
                                msgResp.setGroupName(defaultGroupNameEn);
                            } else {
                                msgResp.setGroupName(defaultGroupNameIn);
                            }
                        }
                    } else {
                        // 单聊AA收款设置会话信息
                        msgResp.setConversationType(ConversationTypeEnum.CHAT.getValue());

                        // 判断AA收款是自己发的，还是别人发的，设置对方的uid信息
                        Long oppositeUid;
                        Long scopeUid = Long.parseLong(info.getScope());
                        if (Objects.equals(uid, scopeUid)) {
                            // 如果当前操作人是红包接收人，取红包的发送人作为对方uid
                            oppositeUid = info.getInitiator();
                        } else {
                            oppositeUid = scopeUid;
                        }

                        UserProfileResp oppositeInfo = userMap.get(oppositeUid);
                        if (null != oppositeInfo) {
                            msgResp.setOppositeUid(oppositeUid);
                            msgResp.setOppositeBncAccount(oppositeInfo.getBncAccount());
                            msgResp.setOppositeNickname(oppositeInfo.getNickName());
                            msgResp.setOppositePhoneNumber(oppositeInfo.getPhoneNumber());
                            msgResp.setOppositeUserIcon(oppositeInfo.getAvatar());

                            // 取自己给对方的备注信息
                            FriendDetailsResp friendInfo = friendMap.get(oppositeUid);
                            if (null != friendInfo) {
                                // 双方为好友关系，提取好友备注
                                msgResp.setOppositeRemark(friendInfo.getRemark());
                            }
                        }
                    }

                    // 补充AA收款发送人信息
                    msgResp.setChatUid(info.getInitiator());

                    UserProfileResp userInfo = userMap.get(info.getInitiator());
                    if (null != userInfo) {
                        msgResp.setChatBncAccount(userInfo.getBncAccount());
                        msgResp.setChatNickname(userInfo.getNickName());
                        msgResp.setChatPhoneNumber(userInfo.getPhoneNumber());
                        msgResp.setChatUserIcon(userInfo.getAvatar());

                        // 判断收款是自己发的，还是别人发的
                        if (!Objects.equals(uid, info.getInitiator())) {
                            // 别人发的AA收款，提取备注信息
                            FriendDetailsResp friendInfo = friendMap.get(info.getInitiator());
                            if (null != friendInfo) {
                                // 双方为好友关系，提取好友备注
                                msgResp.setChatRemark(friendInfo.getRemark());
                            }
                        }
                    }

                    // 提取这笔AA收款当前操作人的支付状态
                    Instant splitBillInfoStart = Instant.now();
                    ALResponse<BillPayInfo> currentUser = splitBillService.getSplitBillPayInfoByParticipant(info.getBillId(), uid);
                    Instant splitBillInfoEnd = Instant.now();
                    log.info("split bill foreach 6 SplitBill {} query cost {} ms", info.getBillId(), Duration.between(splitBillInfoStart, splitBillInfoEnd).toMillis());

                    if (currentUser.resultIsSuccess() && Objects.nonNull(currentUser.getData())) {
                        BillPayInfo billPayInfo = currentUser.getData();
                        msgResp.setPayStatus(billPayInfo.getPayStatus());
                        msgResp.setPayAmount(billPayInfo.getAmount());
                    }

                    splitBillMsgQueryRespList.add(msgResp);
                });

                Instant msgFillFinish = Instant.now();
                // 组装响应
                BNCPageHelper<SplitBillMsgQueryResp> pageHelper = new BNCPageHelper<>();
                pageHelper.setCurrentPage(data.getCurrentPage());
                pageHelper.setPageSize(data.getPageSize());
                pageHelper.setHasMore(data.isHasMore());
                pageHelper.setIsDownload(data.getIsDownload());
                pageHelper.setTotal(data.getTotal());
                pageHelper.setPages(data.getPages());
                pageHelper.setList(splitBillMsgQueryRespList);

                log.info("split bill message process 1 query cost {} ms", Duration.between(bizStart, msgQueryFinish).toMillis());
                log.info("split bill message process 2 fill cost {} ms", Duration.between(msgQueryFinish, msgFillFinish).toMillis());
                return ApiResponse.succ(pageHelper);
            }
        }
        return ApiResponse.succ();
    }

    /**
     * 转账消息查询
     *
     * @param uid
     * @param req
     * @return
     */
    private PagerReponse<MessageInfoResponse> queryTransferMsg(Long uid, MessageRequest req) {
        com.akulaku.chat.service.api.domain.vo.message.MessageRequest msgReq = new com.akulaku.chat.service.api.domain.vo.message.MessageRequest();
        msgReq.setUserId(uid);
        // 只查48小时以内的消息
        Long currentSeconds = LocalDateTime.now().toEpochSecond(OffsetDateTime.now(ZoneId.systemDefault()).getOffset());
        msgReq.setStartTime(currentSeconds - recentHours * 3600L);
        msgReq.setEndTime(currentSeconds);
        if (Objects.nonNull(req.getMsgSeq())) {
            msgReq.setNextSeq(req.getMsgSeq().toString());
        }
        msgReq.setPageSize(req.getPageSize());

        // 转账消息直接查询电商侧接口，不需要关注所在群组信息
        msgReq.setConversationType(ConversationTypeEnum.CHAT.getValue());

        List<Integer> types = new ArrayList<>();
        types.add(MessageTypeEnum.TRANSFER.getValue());
        msgReq.setTypes(types);

        Instant start = Instant.now();
        PagerReponse<MessageInfoResponse> pagerResponse = iMessageService.queryWithConditions(msgReq);
        Instant finish = Instant.now();
        log.info("transfer message query cost {} ms", Duration.between(start, finish).toMillis());
        return pagerResponse;
    }

    /**
     * AA收款消息查询
     *
     * @param uid
     * @param req
     * @return
     */
    private PagerReponse<MessageInfoResponse> querySplitBillMsg(Long uid, MessageRequest req) {
        HybridMessageRequest hybridRequest = new HybridMessageRequest();
        // 只查48小时以内的消息
        Long currentSeconds = LocalDateTime.now().toEpochSecond(OffsetDateTime.now(ZoneId.systemDefault()).getOffset());
        hybridRequest.setStartTime(currentSeconds - recentHours * 3600L);
        hybridRequest.setEndTime(currentSeconds);

        // 设置分页信息
        if (Objects.nonNull(req.getMsgSeq())) {
            hybridRequest.setNextSeq(req.getMsgSeq().toString());
        }
        hybridRequest.setPageSize(req.getPageSize());

        // 因AA收款消息同时有单聊场景和群聊场景，不设置conversationType会话类型的过滤条件
        List<Integer> types = new ArrayList<>();
        // AA收款消息的单聊场景设置的type类型：1012
        types.add(MessageTypeEnum.SPLIT_BILL.getValue());

        HybridMessageRequest.C2CQuery c2cQuery = new HybridMessageRequest.C2CQuery();
        c2cQuery.setUserId(uid);
        c2cQuery.setTypes(types);
        hybridRequest.setC2cQuery(c2cQuery);

        // 查询群聊中指定为付款人的群组信息
        Instant dbStart = Instant.now();
        ALResponse<List<String>> groupIdList = splitBillService.getRecentScopeList(uid, recentHours);
        Instant dbFinish = Instant.now();
        log.info("split bill db query cost {} ms", Duration.between(dbStart, dbFinish).toMillis());

        if (groupIdList.resultIsSuccess() && groupIdList.getData().size() > 0) {
            // AA收款消息的群聊场景设置的groupId的范围：
            HybridMessageRequest.GroupQuery groupQuery = new HybridMessageRequest.GroupQuery();
            groupQuery.setGroupIds(groupIdList.getData());
            groupQuery.setTypes(types);
            hybridRequest.setGroupQuery(groupQuery);
        }

        Instant start = Instant.now();
        PagerReponse<MessageInfoResponse> pagerResponse = iMessageService.hybridQueryWithConditions(hybridRequest);
        Instant finish = Instant.now();
        log.info("split bill single message query cost {} ms", Duration.between(start, finish).toMillis());

        return pagerResponse;
    }

    /**
     * 群消息查询
     * 目前探知加入群组最多的数量是1487，默认2000的批次是够用的。
     *
     * @param uid
     * @return
     */
    private List<String> queryRecentGroupId(Long uid) {
        List<String> groupIdList = new ArrayList<>();
        /**
         * 查看是否能获取到令牌，如果不能获取到令牌直接返回为空
         * 限流，200 QPS
         */
        if (!GuavaRateLimiter.resourceRateLimiter.get(GuavaRateLimiter.JOINED_GROUP_INFO_QUERY).tryAcquire(2, TimeUnit.MICROSECONDS)) {
            log.error("uid {} JoinedGroupInfos exceeds permits", uid);
            return groupIdList;
        }

        GetJoinedGroupListRequest groupListRequest = new GetJoinedGroupListRequest();
        groupListRequest.setMemberAccount(AccountUtil.getUserAccount(uid));
        groupListRequest.setOffset(0L);
        groupListRequest.setLimit(groupLimit);

        Instant start = Instant.now();
        ALResponse<GetJoinedGroupInfoResponse> joinedGroupInfos = iGroupService.getJoinedGroupInfos(groupListRequest);
        Instant finish = Instant.now();
        log.info("joined group info query cost {} ms", Duration.between(start, finish).toMillis());

        if (joinedGroupInfos.resultIsSuccess() && null != joinedGroupInfos.getData()) {
            List<GetJoinedGroupInfoResponse.GroupInfo> groupInfoList = joinedGroupInfos.getData().getGroupInfos();
            log.info("user {} has joined {} groups", uid, groupInfoList.size());
            Long currentSeconds = LocalDateTime.now().toEpochSecond(OffsetDateTime.now(ZoneId.systemDefault()).getOffset());
            Long deadline = currentSeconds - recentHours * 3600L;

            if (null != groupInfoList && groupInfoList.size() > 0) {
                groupIdList = groupInfoList.stream().filter(s -> null != s && s.getLastMsgTime() >= deadline).map(groupInfo -> {
                    return groupInfo.getGroupId();
                }).collect(Collectors.toList());
            }
            log.info("user {} has {} groups are still alive within 48 hours", uid, groupIdList.size());
        }
        return groupIdList;
    }

    /**
     * 群消息查询
     *
     * @param uid
     * @param groupIdList
     * @param req
     * @return
     */
    private PagerReponse<MessageInfoResponse> queryGroupMsg(Long uid, List<String> groupIdList, MessageRequest
            req) {
        // 查询群聊中指定为付款人的群组信息
        com.akulaku.chat.service.api.domain.vo.message.MessageRequest msgGroupReq = new com.akulaku.chat.service.api.domain.vo.message.MessageRequest();
        msgGroupReq.setUserId(uid);
        msgGroupReq.setGroupIds(groupIdList);
        // 只查48小时以内的消息
        Long currentSeconds = LocalDateTime.now().toEpochSecond(OffsetDateTime.now(ZoneId.systemDefault()).getOffset());
        msgGroupReq.setStartTime(currentSeconds - recentHours * 3600L);
        msgGroupReq.setEndTime(currentSeconds);
        if (Objects.nonNull(req.getMsgSeq())) {
            msgGroupReq.setNextSeq(req.getMsgSeq().toString());
        }
        msgGroupReq.setPageSize(req.getPageSize());

        // AA收款消息的单聊场景不需要关注所在群组信息
        msgGroupReq.setConversationType(ConversationTypeEnum.GROUP.getValue());

        Instant start = Instant.now();
        PagerReponse<MessageInfoResponse> pagerGroupResponse = iMessageService.queryWithConditions(msgGroupReq);
        Instant finish = Instant.now();
        log.info("group info message query cost {} ms", Duration.between(start, finish).toMillis());

        return pagerGroupResponse;
    }

    /**
     * AA收款消息查询
     *
     * @param uid
     * @param groupIdList
     * @param req
     * @return
     */
    private PagerReponse<MessageInfoResponse> queryRedPacketMsg(Long
                                                                        uid, List<String> groupIdList, MessageRequest req) {
        // 查询单聊中红包消息
        HybridMessageRequest hybridRequest = new HybridMessageRequest();
        // 只查48小时以内的消息
        Long currentSeconds = LocalDateTime.now().toEpochSecond(OffsetDateTime.now(ZoneId.systemDefault()).getOffset());
        hybridRequest.setStartTime(currentSeconds - recentHours * 3600L);
        hybridRequest.setEndTime(currentSeconds);
        if (Objects.nonNull(req.getMsgSeq())) {
            hybridRequest.setNextSeq(req.getMsgSeq().toString());
        }
        hybridRequest.setPageSize(req.getPageSize());

        // 因红包消息同时有单聊场景和群聊场景，不设置conversationType会话类型的过滤条件
        List<Integer> chatTypes = new ArrayList<>();
        chatTypes.add(MessageTypeEnum.RED_PACKET.getValue());

        HybridMessageRequest.C2CQuery c2cQuery = new HybridMessageRequest.C2CQuery();
        c2cQuery.setUserId(uid);
        c2cQuery.setTypes(chatTypes);
        hybridRequest.setC2cQuery(c2cQuery);

        // 根据红包发送记录表，再次进行过滤，二者取交集
        if (groupIdList.size() > 0) {
            Instant dbStart = Instant.now();
            ALResponse<List<String>> recentGroupResp = redPacketService.getRecentScopeList(groupIdList, recentHours);
            Instant dbFinish = Instant.now();
            log.info("red packet db query cost {} ms", Duration.between(dbStart, dbFinish).toMillis());

            if (recentGroupResp.resultIsSuccess() && recentGroupResp.getData().size() > 0) {
                List<Integer> groupTypes = new ArrayList<>();
                groupTypes.add(MessageTypeEnum.GROUP_RED_PACKET_MESSAGE.getValue());

                // 设置群红包的groupId范围
                HybridMessageRequest.GroupQuery groupQuery = new HybridMessageRequest.GroupQuery();
                groupQuery.setGroupIds(recentGroupResp.getData());
                groupQuery.setTypes(groupTypes);
                hybridRequest.setGroupQuery(groupQuery);
            }
        }

        Instant start = Instant.now();
        PagerReponse<MessageInfoResponse> pagerResponse = iMessageService.hybridQueryWithConditions(hybridRequest);
        Instant finish = Instant.now();
        log.info("red packet message query cost {} ms", Duration.between(start, finish).toMillis());

        return pagerResponse;
    }

    /**
     * 解析消息内容，提取conversationType和bncType
     * 若提取失败，返回false
     *
     * @param response
     * @return
     */
    private boolean parseMessage(MessageResponse response) {
        List<MessageOutDto> messageOuts = JsonUtil.fromJsonArray(response.getMsg(), MessageOutDto.class);
        if (messageOuts.size() > 0) {
            MessageOutDto messageOutDto = messageOuts.get(0);

            if (null != messageOutDto.getMsgContent() && null != messageOutDto.getMsgContent().getText()) {
                MessageInnerDto innerDto = messageOutDto.getMsgContent().getText();
                if (null == innerDto.getConversationType() || null == innerDto.getType()) {
                    log.info("message {} conversationType or type is null, skip", response.getId());
                    return false;
                }
                response.setConversationType(innerDto.getConversationType());
                response.setBncType(innerDto.getType());
                return true;
            }
        }
        log.info("message {} parse error, skip", response.getId());
        return false;
    }

    private void setupMembership(DialogResp data) {
        if (Objects.nonNull(data) && ConversationTypeEnum.CHAT.getValue().equals(data.getConversationType())) {
            Optional.ofNullable(membershipManager.getMembershipDetail(data.getToUser().getUserId()))
                    .ifPresent(x -> {
                        x.setUid(null);
                        data.getToUser().setMembership(x);
                    });
        }
    }
}
