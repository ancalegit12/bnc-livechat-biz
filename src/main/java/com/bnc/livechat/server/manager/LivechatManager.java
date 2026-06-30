package com.bnc.livechat.server.manager;


import com.bnc.livechat.api.dto.client.DialogReq;
import com.bnc.livechat.api.dto.client.DialogResp;
import com.bnc.livechat.api.dto.message.MessageRequest;
import com.bnc.livechat.server.dto.msg.MessageQueryReq;
import com.bnc.livechat.server.dto.msg.RedPacketMsgQueryResp;
import com.bnc.livechat.server.dto.msg.SplitBillMsgQueryResp;
import com.bnc.livechat.server.dto.msg.TransferMsgQueryResp;
import com.bnc.neith.basic.page.BNCPageHelper;
import com.bnc.neith.basic.response.dto.ApiResponse;

public interface LivechatManager {

    ApiResponse<DialogResp> getDialogWindow(DialogReq req);

    /**
     * 聊天消息查询
     * @param uid
     * @param req
     * @return
     */
    ApiResponse<?> messageList(Long uid, MessageRequest req);

    /**
     * 聊天消息查询
     * 优化后的接口
     * @param uid
     * @param req
     * @return
     */
    ApiResponse<?> messageListV2(Long uid, MessageRequest req);

    /**
     * 转账消息查询接口
     * @param uid
     * @param req
     * @return
     */
    ApiResponse<BNCPageHelper<TransferMsgQueryResp>> transferMessageList(Long uid, MessageQueryReq req);

    /**
     * 转账消息查询接口
     * 优化后的接口
     * @param uid
     * @param req
     * @return
     */
    ApiResponse<BNCPageHelper<TransferMsgQueryResp>> transferMessageListV2(Long uid, MessageQueryReq req);

    /**
     * 红包消息查询接口
     * @param uid
     * @param req
     * @return
     */
    ApiResponse<BNCPageHelper<RedPacketMsgQueryResp>> redPacketMessageList(Long uid, String languageId, MessageQueryReq req);

    /**
     * 红包消息查询接口
     * 优化后的接口
     * @param uid
     * @param req
     * @return
     */
    ApiResponse<BNCPageHelper<RedPacketMsgQueryResp>> redPacketMessageListV2(Long uid, String languageId, MessageQueryReq req);

    /**
     * AA收款消息查询接口
     * @param uid
     * @param req
     * @return
     */
    ApiResponse<BNCPageHelper<SplitBillMsgQueryResp>> splitBillMessageList(Long uid, String languageId, MessageQueryReq req);
    /**
     * AA收款消息查询接口
     * 优化后的接口
     * @param uid
     * @param req
     * @return
     */
    ApiResponse<BNCPageHelper<SplitBillMsgQueryResp>> splitBillMessageListV2(Long uid, String languageId, MessageQueryReq req);
}
