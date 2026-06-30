package com.bnc.livechat.server.dto.red.packet;

import java.io.Serializable;
import java.time.LocalDateTime;

public class RedPacketGroupMsgReq implements Serializable {
    private Long packetId;
    private String groupId;
    private Long uid;
    private String blessing;
    private LocalDateTime expiredTime;
    private Integer packetAllocateType;
    private String coverId;

    public Long getPacketId() {
        return packetId;
    }

    public void setPacketId(Long packetId) {
        this.packetId = packetId;
    }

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

    public String getBlessing() {
        return blessing;
    }

    public void setBlessing(String blessing) {
        this.blessing = blessing;
    }

    public LocalDateTime getExpiredTime() {
        return expiredTime;
    }

    public void setExpiredTime(LocalDateTime expiredTime) {
        this.expiredTime = expiredTime;
    }

    public Integer getPacketAllocateType() {
        return packetAllocateType;
    }

    public void setPacketAllocateType(Integer packetAllocateType) {
        this.packetAllocateType = packetAllocateType;
    }

    public String getCoverId() {
        return coverId;
    }

    public void setCoverId(String coverId) {
        this.coverId = coverId;
    }
}
