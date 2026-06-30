package com.bnc.livechat.server.dto.msg;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Objects;

public class SplitBillMsgQueryResp implements Serializable {

    private static final long serialVersionUID = 564345644808665933L;

    /**
     * AA收款id
     */
    private String billId;
    /**
     * 消息发送方用户头像
     */
    private String chatUserIcon;
    /**
     * 消息发送方的bncAccount
     */
    private String chatBncAccount;
    /**
     * 消息发送方手机号
     */
    private String chatPhoneNumber;
    /**
     * 消息发送方昵称
     */
    private String chatNickname;
    /**
     * 消息发送方的好友备注
     * 如双方为好友，则取好友备注；
     * 如双方非好友，此值为空；
     */
    private String chatRemark;
    /**
     * 群名，群聊时显示
     */
    private String groupId;
    /**
     * 群名，群聊时显示
     */
    private String groupName;
    /**
     * 发红包人uid
     */
    private Long chatUid;
    /**
     * 只适用单聊场景
     * 收红包的uid
     */
    private Long oppositeUid;
    /**
     * 只适用单聊场景
     * 对方的用户头像
     */
    private String oppositeUserIcon;
    /**
     * 只适用单聊场景
     * 对方的bncAccount
     */
    private String oppositeBncAccount;
    /**
     * 只适用单聊场景
     * 对方的手机号
     */
    private String oppositePhoneNumber;
    /**
     * 只适用单聊场景
     * 对方的昵称
     */
    private String oppositeNickname;
    /**
     * 只适用单聊场景
     * 对方的好友备注
     * 如双方为好友，则取好友备注；
     * 如双方非好友，此值为空；
     */
    private String oppositeRemark;
    /**
     * AA收款金额
     */
    private BigDecimal amount;
    /**
     * 支付的金额
     * 可能为空
     */
    private BigDecimal payAmount;
    /**
     * 收款状态 0和1收款中 2 已收齐 3 已过期，自己发起的AA收款使用此字段
     */
    private Integer status;
    /**
     * 0未支付 1已支付 2已过期，别人发起的AA收款使用此字段
     */
    private Integer payStatus;
    /**
     * 红包发送时间
     */
    private Long createTime;
    /**
     * 消息类型 type 参数传入
     */
    private Integer bncType;
    /**
     * 会话类型 type 参数传入
     */
    private Integer conversationType;

    public String getBillId() {
        return billId;
    }

    public void setBillId(String billId) {
        this.billId = billId;
    }

    public String getChatUserIcon() {
        return chatUserIcon;
    }

    public void setChatUserIcon(String chatUserIcon) {
        this.chatUserIcon = chatUserIcon;
    }

    public String getChatBncAccount() {
        return chatBncAccount;
    }

    public void setChatBncAccount(String chatBncAccount) {
        this.chatBncAccount = chatBncAccount;
    }

    public String getChatPhoneNumber() {
        return chatPhoneNumber;
    }

    public void setChatPhoneNumber(String chatPhoneNumber) {
        this.chatPhoneNumber = chatPhoneNumber;
    }

    public String getChatNickname() {
        return chatNickname;
    }

    public void setChatNickname(String chatNickname) {
        this.chatNickname = chatNickname;
    }

    public String getChatRemark() {
        return chatRemark;
    }

    public void setChatRemark(String chatRemark) {
        this.chatRemark = chatRemark;
    }

    public String getGroupId() {
        return groupId;
    }

    public void setGroupId(String groupId) {
        this.groupId = groupId;
    }

    public String getGroupName() {
        return groupName;
    }

    public void setGroupName(String groupName) {
        this.groupName = groupName;
    }

    public Long getChatUid() {
        return chatUid;
    }

    public void setChatUid(Long chatUid) {
        this.chatUid = chatUid;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }

    public Integer getStatus() {
        return status;
    }

    public void setStatus(Integer status) {
        this.status = status;
    }

    public Integer getPayStatus() {
        return payStatus;
    }

    public void setPayStatus(Integer payStatus) {
        this.payStatus = payStatus;
    }

    public Long getCreateTime() {
        return createTime;
    }

    public void setCreateTime(Long createTime) {
        this.createTime = createTime;
    }

    public Integer getBncType() {
        return bncType;
    }

    public void setBncType(Integer bncType) {
        this.bncType = bncType;
    }

    public Integer getConversationType() {
        return conversationType;
    }

    public void setConversationType(Integer conversationType) {
        this.conversationType = conversationType;
    }

    public Long getOppositeUid() {
        return oppositeUid;
    }

    public void setOppositeUid(Long oppositeUid) {
        this.oppositeUid = oppositeUid;
    }

    public String getOppositeUserIcon() {
        return oppositeUserIcon;
    }

    public void setOppositeUserIcon(String oppositeUserIcon) {
        this.oppositeUserIcon = oppositeUserIcon;
    }

    public String getOppositeBncAccount() {
        return oppositeBncAccount;
    }

    public void setOppositeBncAccount(String oppositeBncAccount) {
        this.oppositeBncAccount = oppositeBncAccount;
    }

    public String getOppositePhoneNumber() {
        return oppositePhoneNumber;
    }

    public void setOppositePhoneNumber(String oppositePhoneNumber) {
        this.oppositePhoneNumber = oppositePhoneNumber;
    }

    public String getOppositeNickname() {
        return oppositeNickname;
    }

    public void setOppositeNickname(String oppositeNickname) {
        this.oppositeNickname = oppositeNickname;
    }

    public String getOppositeRemark() {
        return oppositeRemark;
    }

    public void setOppositeRemark(String oppositeRemark) {
        this.oppositeRemark = oppositeRemark;
    }

    public BigDecimal getPayAmount() {
        return payAmount;
    }

    public void setPayAmount(BigDecimal payAmount) {
        this.payAmount = payAmount;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        SplitBillMsgQueryResp that = (SplitBillMsgQueryResp) o;
        return Objects.equals(billId, that.billId) && Objects.equals(chatUserIcon, that.chatUserIcon) && Objects.equals(chatBncAccount, that.chatBncAccount) && Objects.equals(chatPhoneNumber, that.chatPhoneNumber) && Objects.equals(chatNickname, that.chatNickname) && Objects.equals(chatRemark, that.chatRemark) && Objects.equals(groupId, that.groupId) && Objects.equals(groupName, that.groupName) && Objects.equals(chatUid, that.chatUid) && Objects.equals(oppositeUid, that.oppositeUid) && Objects.equals(oppositeUserIcon, that.oppositeUserIcon) && Objects.equals(oppositeBncAccount, that.oppositeBncAccount) && Objects.equals(oppositePhoneNumber, that.oppositePhoneNumber) && Objects.equals(oppositeNickname, that.oppositeNickname) && Objects.equals(oppositeRemark, that.oppositeRemark) && Objects.equals(amount, that.amount) && Objects.equals(payAmount, that.payAmount) && Objects.equals(status, that.status) && Objects.equals(payStatus, that.payStatus) && Objects.equals(createTime, that.createTime) && Objects.equals(bncType, that.bncType) && Objects.equals(conversationType, that.conversationType);
    }

    @Override
    public int hashCode() {
        return Objects.hash(billId, chatUserIcon, chatBncAccount, chatPhoneNumber, chatNickname, chatRemark, groupId, groupName, chatUid, oppositeUid, oppositeUserIcon, oppositeBncAccount, oppositePhoneNumber, oppositeNickname, oppositeRemark, amount, payAmount, status, payStatus, createTime, bncType, conversationType);
    }
}