package com.bnc.livechat.server.manager;

import com.bnc.livechat.red.packet.api.dto.PageQueryReq;
import com.bnc.livechat.red.packet.api.dto.split.bill.*;
import com.bnc.livechat.server.dto.split.bill.BillNoticeReq;
import com.bnc.livechat.server.dto.split.bill.SplitBillConfigResp;
import com.bnc.livechat.server.dto.split.bill.SplitBillInfo;
import com.bnc.livechat.server.dto.split.bill.SplitBillPayment;
import com.bnc.livechat.server.dto.split.bill.SplitBillRecord;
import com.bnc.neith.basic.page.BNCPageHelper;
import com.bnc.neith.basic.response.dto.ApiResponse;

public interface SplitBillManager {

    /**
     * 获取AA收款的配置信息
     * @param uid
     * @return
     */
    ApiResponse<SplitBillConfigResp> getSplitBillConfig(Long uid);

    /**
     * 获取AA收款的配置信息
     * @param uid
     * @param req
     * @return
     */
    ApiResponse<SplitBillResp> createSplitBill(Long uid, SplitBillReq req);

    /**
     * 查看收款单详情
     * @param uid
     * @param req
     * @return
     */
    ApiResponse<SplitBillInfo> splitBillInfo(Long uid, SplitBillDetailReq req);

    /**
     * 查看收款单支付列表
     *
     * @param req
     * @return
     */
    ApiResponse<PaymentDetailsResp> getBillPaymentDetails(PaymentDetailsReq req);

    /**
     * 支付收款
     * @param uid
     * @param req
     * @return
     */
    ApiResponse<SplitBillPayResp> splitBillPay(Long uid, SplitBillPayReq req);

    /**
     * 我的收款记录
     * @param uid
     * @param req
     * @return
     */
    ApiResponse<BNCPageHelper<SplitBillRecord>> splitBillRecords(Long uid, String languageId, PageQueryReq req);

    /**
     * 我的付款记录
     * @param uid
     * @param req
     * @return
     */
    ApiResponse<BNCPageHelper<SplitBillPayment>> splitBillPayments(Long uid, String languageId, PageQueryReq req);

    ApiResponse<ExternalBillResp> getExternalBillDetails(ExternalBillReq req);

    ApiResponse<Void> sendNoticeToUnpaidParticipants(BillNoticeReq req);
}
