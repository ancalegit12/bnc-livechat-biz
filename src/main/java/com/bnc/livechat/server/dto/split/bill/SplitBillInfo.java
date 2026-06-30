package com.bnc.livechat.server.dto.split.bill;

import java.io.Serializable;
import java.math.BigDecimal;

public class SplitBillInfo implements Serializable {
    /**
     * 收款id
     */
    private String billId;
    /**
     * 发起人bncAccount
     */
    private String initiatorBncAccount;
    /**
     * 发起人昵称
     */
    private String nickname;
    /**
     * 发起人头像
     */
    private String avatar;
    /**
     * 收款备注
     */
    private String note;
    /**
     * 图片
     */
    private String image;
    /**
     * 收款过期时间，时间戳格式
     */
    private Long expiredAt;
    /**
     * 收款总金额
     */
    private BigDecimal total;
    /**
     * 应收金额
     */
    private BigDecimal due;
    /**
     * 付款信息，当前请求用户为付款人时不为空
     */
    private ParticipantDto participant;
    /**
     * 收款信息，当前请求用户为收款人时不为空
     */
    private InitiatorDto initiator;

    /**
     * 已付款人数
     */
    private Integer paid;

    /**
     * 未付款人数
     */
    private Integer unpaid;
    /**
     * 角色 1 发起人 2 参与人 3 其他
     */
    private Integer role = 3;

    public String getBillId() {
        return billId;
    }

    public void setBillId(String billId) {
        this.billId = billId;
    }

    public String getInitiatorBncAccount() {
        return initiatorBncAccount;
    }

    public void setInitiatorBncAccount(String initiatorBncAccount) {
        this.initiatorBncAccount = initiatorBncAccount;
    }

    public String getNickname() {
        return nickname;
    }

    public void setNickname(String nickname) {
        this.nickname = nickname;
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

    public String getImage() {
        return image;
    }

    public void setImage(String image) {
        this.image = image;
    }

    public Long getExpiredAt() {
        return expiredAt;
    }

    public void setExpiredAt(Long expiredAt) {
        this.expiredAt = expiredAt;
    }

    public BigDecimal getTotal() {
        return total;
    }

    public void setTotal(BigDecimal total) {
        this.total = total;
    }

    public BigDecimal getDue() {
        return due;
    }

    public void setDue(BigDecimal due) {
        this.due = due;
    }

    public ParticipantDto getParticipant() {
        return participant;
    }

    public void setParticipant(ParticipantDto participant) {
        this.participant = participant;
    }

    public InitiatorDto getInitiator() {
        return initiator;
    }

    public void setInitiator(InitiatorDto initiator) {
        this.initiator = initiator;
    }

    public Integer getPaid() {
        return paid;
    }

    public void setPaid(Integer paid) {
        this.paid = paid;
    }

    public Integer getUnpaid() {
        return unpaid;
    }

    public void setUnpaid(Integer unpaid) {
        this.unpaid = unpaid;
    }

    public Integer getRole() {
        return role;
    }

    public void setRole(Integer role) {
        this.role = role;
    }

    @Override
    public String toString() {
        return "SplitBillInfo{" +
                "billId='" + billId + '\'' +
                ", initiatorBncAccount='" + initiatorBncAccount + '\'' +
                ", nickname='" + nickname + '\'' +
                ", avatar='" + avatar + '\'' +
                ", note='" + note + '\'' +
                ", image='" + image + '\'' +
                ", expiredAt=" + expiredAt +
                ", total=" + total +
                ", due=" + due +
                ", participant=" + participant +
                ", initiator=" + initiator +
                ", paid=" + paid +
                ", unpaid=" + unpaid +
                ", role=" + role +
                '}';
    }
}
