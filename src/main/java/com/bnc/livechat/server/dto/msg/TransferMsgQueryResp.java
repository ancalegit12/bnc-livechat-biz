package com.bnc.livechat.server.dto.msg;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Objects;

public class TransferMsgQueryResp implements Serializable {

    private static final long serialVersionUID = 564378344808619613L;

    /**
     * 消息发送方uid
     */
    private Long chatUid;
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
     * 转账金额
     */
    private BigDecimal amount;
    /**
     * 银行交易id
     */
    private String traxId;
    /**
     * 交易成功时间
     */
    private Long transactionTime;
    /**
     * 1 我转账给别人 2 别人转账给我
     */
    private Integer transferType;
    /**
     * 消息类型 type 参数传入
     */
    private Integer bncType;
    /**
     * 会话类型 type 参数传入
     */
    private Integer conversationType;

    public Long getChatUid() {
        return chatUid;
    }

    public void setChatUid(Long chatUid) {
        this.chatUid = chatUid;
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

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }

    public String getTraxId() {
        return traxId;
    }

    public void setTraxId(String traxId) {
        this.traxId = traxId;
    }

    public Long getTransactionTime() {
        return transactionTime;
    }

    public void setTransactionTime(Long transactionTime) {
        this.transactionTime = transactionTime;
    }

    public Integer getTransferType() {
        return transferType;
    }

    public void setTransferType(Integer transferType) {
        this.transferType = transferType;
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

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof TransferMsgQueryResp)) return false;
        TransferMsgQueryResp that = (TransferMsgQueryResp) o;
        return Objects.equals(getChatUid(), that.getChatUid()) && Objects.equals(getChatUserIcon(), that.getChatUserIcon()) && Objects.equals(getChatBncAccount(), that.getChatBncAccount()) && Objects.equals(getChatPhoneNumber(), that.getChatPhoneNumber()) && Objects.equals(getChatNickname(), that.getChatNickname()) && Objects.equals(getChatRemark(), that.getChatRemark()) && Objects.equals(getAmount(), that.getAmount()) && Objects.equals(getTraxId(), that.getTraxId()) && Objects.equals(getTransactionTime(), that.getTransactionTime()) && Objects.equals(getTransferType(), that.getTransferType()) && Objects.equals(getBncType(), that.getBncType()) && Objects.equals(getConversationType(), that.getConversationType());
    }

    @Override
    public int hashCode() {
        return Objects.hash(getChatUid(), getChatUserIcon(), getChatBncAccount(), getChatPhoneNumber(), getChatNickname(), getChatRemark(), getAmount(), getTraxId(), getTransactionTime(), getTransferType(), getBncType(), getConversationType());
    }
}