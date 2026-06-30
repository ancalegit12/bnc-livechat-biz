package com.bnc.livechat.server.controller;

import com.bnc.livechat.red.packet.api.annotation.BillIdProcess;
import com.bnc.livechat.red.packet.api.core.bill.BillUtil;
import com.bnc.livechat.red.packet.api.dto.PageQueryReq;
import com.bnc.livechat.red.packet.api.dto.split.bill.*;
import com.bnc.livechat.server.dto.split.bill.BillNoticeReq;
import com.bnc.livechat.server.dto.split.bill.SplitBillConfigResp;
import com.bnc.livechat.server.dto.split.bill.SplitBillInfo;
import com.bnc.livechat.server.dto.split.bill.SplitBillPayment;
import com.bnc.livechat.server.dto.split.bill.SplitBillRecord;
import com.bnc.livechat.server.manager.SplitBillManager;
import com.bnc.neith.basic.page.BNCPageHelper;
import com.bnc.neith.basic.request.dto.RequestWrap;
import com.bnc.neith.basic.response.dto.ApiResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;

@RestController
public class SplitBillController {

    private static final Logger LOGGER = LoggerFactory.getLogger(SplitBillController.class);

    @Resource
    private SplitBillManager splitBillManager;

    /**
     * 获取收款配置
     */
    @PostMapping(value = "/private/half-login/split/bill/config")
    public ApiResponse<SplitBillConfigResp> getSplitBillConfig() {
        Long uid = RequestWrap.getUid();
        LOGGER.info("uid {}", uid);
        return splitBillManager.getSplitBillConfig(uid);
    }

    /**
     * 发起收款
     */
    @PostMapping(value = "/private/half-login/split/bill")
    public ApiResponse<SplitBillResp> createSplitBill(@Validated @RequestBody SplitBillReq req) {
        Long uid = RequestWrap.getUid();
        LOGGER.info("uid {}", uid);
        return splitBillManager.createSplitBill(uid, req);
    }

    /**
     * 收款详情
     */
    @PostMapping(value = "/private/half-login/split/bill/info")
    @BillIdProcess
    public ApiResponse<SplitBillInfo> splitBillInfo(@Validated @RequestBody SplitBillDetailReq req) {
        Long uid = RequestWrap.getUid();
        LOGGER.info("uid {}", uid);
        return splitBillManager.splitBillInfo(uid, req);
    }

    /**
     * 收款支付明细
     */
    @PostMapping(value = "/private/half-login/split/bill/payment/details")
    @BillIdProcess
    public ApiResponse<PaymentDetailsResp> getBillPaymentDetails(@Validated @RequestBody PaymentDetailsReq req) {
        Long uid = RequestWrap.getUid();
        req.setUid(uid);
        return splitBillManager.getBillPaymentDetails(req);
    }

    /**
     * 支付收款
     */
    @PostMapping(value = "/private/split/bill/pay")
    public ApiResponse<SplitBillPayResp> splitBillPay(@Validated @RequestBody SplitBillPayReq req) {
        Long uid = RequestWrap.getUid();
        LOGGER.info("uid {}", uid);
        return splitBillManager.splitBillPay(uid, req);
    }


    /**
     * @description: 站外收款详情
     * @author: zouxy@akulaku.com
     * @date: 2022/8/18
     */
    @PostMapping(value = "/public/external/split/bill/details")
    @BillIdProcess
    public ApiResponse<ExternalBillResp> getExternalBillDetails(@Validated @RequestBody ExternalBillReq req) {
        return splitBillManager.getExternalBillDetails(req);
    }

    /**
     * @description: 发送收款提醒
     * @author: zouxy@akulaku.com
     * @date: 2022/8/19
     */
    @PostMapping(value = "/private/half-login/send/bill/pay/notice")
    @BillIdProcess
    public ApiResponse<Void> sendNoticeToUnpaidParticipants(@Validated @RequestBody BillNoticeReq req) {
        req.setUid(RequestWrap.getUid());
        return splitBillManager.sendNoticeToUnpaidParticipants(req);
    }

    /**
     * 我的收款
     */
    @PostMapping(value = "/private/half-login/split/bill/records")
    public ApiResponse<BNCPageHelper<SplitBillRecord>> splitBillRecords(@Validated @RequestBody PageQueryReq req) {
        Long uid = RequestWrap.getUid();
        LOGGER.info("uid {}", uid);
        String languageId = RequestWrap.getCommonReq().getLanguageId();
        return splitBillManager.splitBillRecords(uid, languageId, req);
    }

    /**
     * 我的付款
     */
    @PostMapping(value = "/private/half-login/split/bill/payments")
    public ApiResponse<BNCPageHelper<SplitBillPayment>> splitBillPayments(@Validated @RequestBody PageQueryReq req) {
        Long uid = RequestWrap.getUid();
        LOGGER.info("uid {}", uid);
        String languageId = RequestWrap.getCommonReq().getLanguageId();
        return splitBillManager.splitBillPayments(uid, languageId, req);
    }

    /**
     * 临时接口，上线前删除
     * 加密收款单id
     */
    @PostMapping(value = "/private/half-login/split/bill/encrypt")
    public ApiResponse<?> encryptBillId(@Validated @RequestBody SplitBillDetailReq req) {
        return ApiResponse.succ(BillUtil.encryptBillId(Long.parseLong(req.getBillId())));
    }

    /**
     * 临时接口，上线前删除
     * 加密收款单id
     */
    @PostMapping(value = "/private/half-login/split/bill/decrypt")
    public ApiResponse<?> decryptBillId(@Validated @RequestBody SplitBillDetailReq req) {
        return ApiResponse.succ(BillUtil.decryptBillId(req.getBillId()));
    }
}
