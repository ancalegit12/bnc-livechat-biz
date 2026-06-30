package com.bnc.livechat.server.dto.red.packet;

import com.bnc.livechat.api.dto.group.GroupMemberInfo;

import javax.validation.constraints.Digits;
import javax.validation.constraints.Max;
import javax.validation.constraints.Min;
import javax.validation.constraints.NotNull;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.List;

/**
 * 红包发送请求类
 * 带奖励金的红包业务
 *
 * @author huangying1
 */
public class BonusRedPacketDeliveryReq implements Serializable {

    /**
     * 红包发送、分享对象范围：1 whatsapp 2 群聊 3 多人
     */
    @Min(value = 1)
    @Max(value = 3)
    private Integer contactType;
    /**
     * 红包封面ID
     */
    private String coverId;
    /**
     * 群组ID
     * 如果分享到外部，此值为空
     */
    private String groupId;
    /**
     * 红包业务类型 1 普通红包 2 群聊红包 3 斋月红包
     * 此场景固定为3
     */
    @Min(value = 1)
    @Max(value = 3)
    private Integer packetType;
    /**
     * 红包金额分配类型：1固定金额红包 2拼手气红包
     */
    @Min(value = 1)
    @Max(value = 2)
    private Integer allocateType;
    /**
     * 红包个数
     */
    @Min(value = 1, message = "m_9003")
    @Max(value = 100, message = "m_9003")
    private Integer totalQty;
    /**
     * 普通红包-单个红包金额，手气红包-总金额
     */
    @NotNull
    @Digits(integer = 16, fraction = 2)
    private BigDecimal amount;
    /**
     * 红包发送人账号
     */
    @NotNull
    private String awardAccount;
    /**
     * 祝福语
     */
    @NotNull
    private String blessing;
    /**
     * pin码，前端做加密处理
     */
    @NotNull
    private String pin;
    /**
     * 安全组件校验ID
     */
    private String operationId;
    /**
     * 奖励金业务id
     */
    @NotNull
    private String bonusId;

    private List<GroupMemberInfo> phoneList;

    public String getGroupId() {
        return groupId;
    }

    public void setGroupId(String groupId) {
        this.groupId = groupId;
    }

    public Integer getPacketType() {
        return packetType;
    }

    public void setPacketType(Integer packetType) {
        this.packetType = packetType;
    }

    public Integer getTotalQty() {
        return totalQty;
    }

    public void setTotalQty(Integer totalQty) {
        this.totalQty = totalQty;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }

    public String getAwardAccount() {
        return awardAccount;
    }

    public void setAwardAccount(String awardAccount) {
        this.awardAccount = awardAccount;
    }

    public String getBlessing() {
        return blessing;
    }

    public void setBlessing(String blessing) {
        this.blessing = blessing;
    }

    public String getPin() {
        return pin;
    }

    public void setPin(String pin) {
        this.pin = pin;
    }

    public Integer getAllocateType() {
        return allocateType;
    }

    public void setAllocateType(Integer allocateType) {
        this.allocateType = allocateType;
    }

    public String getOperationId() {
        return operationId;
    }

    public void setOperationId(String operationId) {
        this.operationId = operationId;
    }

    public String getBonusId() {
        return bonusId;
    }

    public void setBonusId(String bonusId) {
        this.bonusId = bonusId;
    }

    public Integer getContactType() {
        return contactType;
    }

    public void setContactType(Integer contactType) {
        this.contactType = contactType;
    }

    public String getCoverId() {
        return coverId;
    }

    public void setCoverId(String coverId) {
        this.coverId = coverId;
    }

    public List<GroupMemberInfo> getPhoneList() {
        return phoneList;
    }

    public void setPhoneList(List<GroupMemberInfo> phoneList) {
        this.phoneList = phoneList;
    }
}