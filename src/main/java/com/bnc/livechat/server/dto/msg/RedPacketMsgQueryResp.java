package com.bnc.livechat.server.dto.msg;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Objects;

public class RedPacketMsgQueryResp implements Serializable {

    private static final long serialVersionUID = 564378344808665933L;

    /**
     * 红包id
     */
    private String packetId;
    /**
     * 发红包人uid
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
     * 群名，群聊时显示
     */
    private String groupId;
    /**
     * 群名，群聊时显示
     */
    private String groupName;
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
     * 红包祝福语
     */
    private String blessing;
    /**
     * 红包封面id
     */
    private String coverId;
    /**
     * 红包状态：0未领完 1已领完 2已过期
     */
    private Integer packetStatus;
    /**
     * 红包领取状态 0 可领取 1 已领完 2 已过期 3 已抢到 4 没有领取资格
     */
    private Integer status;
    /**
     * 用户已经领取的金额
     */
    private BigDecimal acceptedAmount;
    /**
     * 红包剩余可领取的金额
     */
    private BigDecimal availableAmount;
    /**
     * 红包总金额
     */
    private BigDecimal totalAmount;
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

    public String getPacketId() {
        return packetId;
    }

    public void setPacketId(String packetId) {
        this.packetId = packetId;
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

    public String getBlessing() {
        return blessing;
    }

    public void setBlessing(String blessing) {
        this.blessing = blessing;
    }

    public Integer getPacketStatus() {
        return packetStatus;
    }

    public void setPacketStatus(Integer packetStatus) {
        this.packetStatus = packetStatus;
    }

    public Integer getStatus() {
        return status;
    }

    public void setStatus(Integer status) {
        this.status = status;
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

    public String getGroupId() {
        return groupId;
    }

    public void setGroupId(String groupId) {
        this.groupId = groupId;
    }

    public BigDecimal getAcceptedAmount() {
        return acceptedAmount;
    }

    public void setAcceptedAmount(BigDecimal acceptedAmount) {
        this.acceptedAmount = acceptedAmount;
    }

    public BigDecimal getAvailableAmount() {
        return availableAmount;
    }

    public void setAvailableAmount(BigDecimal availableAmount) {
        this.availableAmount = availableAmount;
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

    public BigDecimal getTotalAmount() {
        return totalAmount;
    }

    public void setTotalAmount(BigDecimal totalAmount) {
        this.totalAmount = totalAmount;
    }

    public String getCoverId() {
        return coverId;
    }

    public void setCoverId(String coverId) {
        this.coverId = coverId;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        RedPacketMsgQueryResp that = (RedPacketMsgQueryResp) o;
        return Objects.equals(packetId, that.packetId) && Objects.equals(chatUid, that.chatUid) && Objects.equals(chatUserIcon, that.chatUserIcon) && Objects.equals(chatBncAccount, that.chatBncAccount) && Objects.equals(chatPhoneNumber, that.chatPhoneNumber) && Objects.equals(chatNickname, that.chatNickname) && Objects.equals(chatRemark, that.chatRemark) && Objects.equals(groupId, that.groupId) && Objects.equals(groupName, that.groupName) && Objects.equals(oppositeUid, that.oppositeUid) && Objects.equals(oppositeUserIcon, that.oppositeUserIcon) && Objects.equals(oppositeBncAccount, that.oppositeBncAccount) && Objects.equals(oppositePhoneNumber, that.oppositePhoneNumber) && Objects.equals(oppositeNickname, that.oppositeNickname) && Objects.equals(oppositeRemark, that.oppositeRemark) && Objects.equals(blessing, that.blessing) && Objects.equals(coverId, that.coverId) && Objects.equals(packetStatus, that.packetStatus) && Objects.equals(status, that.status) && Objects.equals(acceptedAmount, that.acceptedAmount) && Objects.equals(availableAmount, that.availableAmount) && Objects.equals(totalAmount, that.totalAmount) && Objects.equals(createTime, that.createTime) && Objects.equals(bncType, that.bncType) && Objects.equals(conversationType, that.conversationType);
    }

    @Override
    public int hashCode() {
        return Objects.hash(packetId, chatUid, chatUserIcon, chatBncAccount, chatPhoneNumber, chatNickname, chatRemark, groupId, groupName, oppositeUid, oppositeUserIcon, oppositeBncAccount, oppositePhoneNumber, oppositeNickname, oppositeRemark, blessing, coverId, packetStatus, status, acceptedAmount, availableAmount, totalAmount, createTime, bncType, conversationType);
    }
}