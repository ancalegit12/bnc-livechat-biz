package com.bnc.livechat.server.dto.red.packet;

import java.io.Serializable;

/**
 * 斋月红包发送响应类
 *
 * @author huangying1
 */
public class BonusRedPacketDeliveryResp implements Serializable {

    /**
     * 红包发送、分享对象范围：1 whatsapp 2 群聊 3 多人
     */
    private Integer contactType;
    /**
     * 群组ID
     */
    private String groupId;
    /**
     * 红包id
     */
    private String redPacketId;

    public Integer getContactType() {
        return contactType;
    }

    public void setContactType(Integer contactType) {
        this.contactType = contactType;
    }

    public String getGroupId() {
        return groupId;
    }

    public void setGroupId(String groupId) {
        this.groupId = groupId;
    }

    public String getRedPacketId() {
        return redPacketId;
    }

    public void setRedPacketId(String redPacketId) {
        this.redPacketId = redPacketId;
    }
}
