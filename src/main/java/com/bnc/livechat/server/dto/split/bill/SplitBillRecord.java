package com.bnc.livechat.server.dto.split.bill;

import java.io.Serializable;
import java.math.BigDecimal;

public class SplitBillRecord implements Serializable {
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
     * 已收款金额
     */
    private BigDecimal receivedAmount;
    /**
     * 收款状态 0 收款中  2 已收齐 3 已过期
     */
    private Integer status;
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

    public BigDecimal getReceivedAmount() {
        return receivedAmount;
    }

    public void setReceivedAmount(BigDecimal receivedAmount) {
        this.receivedAmount = receivedAmount;
    }

    public Integer getStatus() {
        return status;
    }

    public void setStatus(Integer status) {
        this.status = status;
    }

    public Integer getContactType() {
        return contactType;
    }

    public void setContactType(Integer contactType) {
        this.contactType = contactType;
    }
}
