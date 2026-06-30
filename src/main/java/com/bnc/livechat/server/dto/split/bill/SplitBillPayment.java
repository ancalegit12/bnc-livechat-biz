package com.bnc.livechat.server.dto.split.bill;

import java.io.Serializable;
import java.math.BigDecimal;

public class SplitBillPayment implements Serializable {
    /**
     * 收款id
     * 加密处理
     */
    private String billId;
    /**
     * 标题，群名称或收款人昵称
     */
    private String title;
    /**
     * 头像
     */
    private String avatar;
    /**
     * 副标题，收款备注
     */
    private String note;
    /**
     * 付款金额
     */
    private BigDecimal splitBillAmount;
    /**
     * 付款状态 0未支付 1已支付 2已过期
     */
    private Integer payStatus;
    /**
     * 1 单人 2 群聊 3 多人
     */
    private Integer contactType;

    public String getBillId() {
        return billId;
    }

    public void setBillId(String billId) {
        this.billId = billId;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getAvatar() {
        return avatar;
    }

    public void setAvatar(String avatar) {
        this.avatar = avatar;
    }

    public String getNote() {
        return note;
    }

    public void setNote(String note) {
        this.note = note;
    }

    public BigDecimal getSplitBillAmount() {
        return splitBillAmount;
    }

    public void setSplitBillAmount(BigDecimal splitBillAmount) {
        this.splitBillAmount = splitBillAmount;
    }

    public Integer getPayStatus() {
        return payStatus;
    }

    public void setPayStatus(Integer payStatus) {
        this.payStatus = payStatus;
    }

    public Integer getContactType() {
        return contactType;
    }

    public void setContactType(Integer contactType) {
        this.contactType = contactType;
    }
}
