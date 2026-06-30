package com.bnc.livechat.server.service;


import com.akulaku.chat.service.api.domain.vo.PagerReponse;
import com.bnc.livechat.api.dto.message.MessageRequest;
import com.bnc.livechat.api.dto.message.MessageResponse;
import com.bnc.livechat.api.eum.MsgRequestTypeEnum;
import com.bnc.livechat.server.Application;
import com.bnc.livechat.server.dto.msg.MessageQueryReq;
import com.bnc.livechat.server.dto.msg.RedPacketMsgQueryResp;
import com.bnc.livechat.server.dto.msg.SplitBillMsgQueryResp;
import com.bnc.livechat.server.dto.msg.TransferMsgQueryResp;
import com.bnc.livechat.server.manager.LivechatManager;
import com.bnc.neith.basic.page.BNCPageHelper;
import com.bnc.neith.basic.response.dto.ApiResponse;
import org.junit.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.runner.RunWith;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.junit.jupiter.SpringExtension;
import org.springframework.test.context.junit4.SpringRunner;

import javax.annotation.Resource;

@ExtendWith(SpringExtension.class)
@RunWith(SpringRunner.class)
@ActiveProfiles("sit")
@SpringBootTest(classes = Application.class)

public class LivechatManagerTest {

    @Resource
    private LivechatManager livechatManager;


    @Test
    public void testTransferMessageList() {
        MessageQueryReq queryReq = new MessageQueryReq();
        queryReq.setCurrentPage(1);
        queryReq.setPageSize(10);
        ApiResponse<BNCPageHelper<TransferMsgQueryResp>> oldRes = livechatManager.transferMessageList(25856069L, queryReq);
        ApiResponse<BNCPageHelper<TransferMsgQueryResp>> newRes = livechatManager.transferMessageListV2(25856069L, queryReq);
        System.out.println(oldRes.getData().getList().equals(newRes.getData().getList()));
    }

    @Test
    public void testRedPacketMessageList() {
        MessageQueryReq queryReq = new MessageQueryReq();
        queryReq.setCurrentPage(1);
        queryReq.setPageSize(10);
        ApiResponse<BNCPageHelper<RedPacketMsgQueryResp>> oldRes = livechatManager.redPacketMessageList(25856069L, "en", queryReq);
        ApiResponse<BNCPageHelper<RedPacketMsgQueryResp>> newRes = livechatManager.redPacketMessageListV2(25856069L, "en",queryReq);
        System.out.println(oldRes.getData().getList().equals(newRes.getData().getList()));

    }

    @Test
    public void testSplitBillMessageList() {
        MessageQueryReq queryReq = new MessageQueryReq();
        queryReq.setCurrentPage(1);
        queryReq.setPageSize(10);
        ApiResponse<BNCPageHelper<SplitBillMsgQueryResp>> oldRes = livechatManager.splitBillMessageList(25856069L, "en", queryReq);
        ApiResponse<BNCPageHelper<SplitBillMsgQueryResp>> newRes = livechatManager.splitBillMessageListV2(25856069L, "en",queryReq);
        System.out.println(oldRes.getData().getList().equals(newRes.getData().getList()));
    }

    @Test
    public void testMessageList() {
        MessageRequest queryReq = new MessageRequest();
        queryReq.setPageSize(10);
        queryReq.setMsgType(MsgRequestTypeEnum.RED_PACKET_MESSAGE.getValue());
        ApiResponse<PagerReponse<MessageResponse>> oldRes = (ApiResponse<PagerReponse<MessageResponse>>) livechatManager.messageList(25856069L, queryReq);
        ApiResponse<PagerReponse<MessageResponse>> newRes = (ApiResponse<PagerReponse<MessageResponse>>) livechatManager.messageListV2(25856069L, queryReq);
        System.out.println(oldRes.getData().getResList().equals(newRes.getData().getResList()));
    }
}