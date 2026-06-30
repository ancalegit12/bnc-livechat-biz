package com.bnc.livechat.server.dto.red.packet;

import javax.validation.constraints.Max;
import java.io.Serializable;

public class RedPacketConfigReq implements Serializable {

    private String groupId;
    private Long uid;
    @Max(2L)
    private Integer packetType = 2;

    public String getGroupId() {
        return groupId;
    }

    public void setGroupId(String groupId) {
        this.groupId = groupId;
    }

    public Long getUid() {
        return uid;
    }

    public void setUid(Long uid) {
        this.uid = uid;
    }

    public Integer getPacketType() {
        return packetType;
    }

    public void setPacketType(Integer packetType) {
        this.packetType = packetType;
    }
}
