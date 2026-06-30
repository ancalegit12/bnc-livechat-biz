package com.bnc.livechat.server.dto.red.packet;

import java.io.Serializable;
import java.time.LocalDateTime;

public class RedPacketMsgReq implements Serializable {
    private Long packetId;
    private Long acceptedUid;
    private Long uid;
    private String blessing;
    private String coverId;
    private LocalDateTime expiredTime;

    public Long getPacketId() {
        return packetId;
    }

    public void setPacketId(Long packetId) {
        this.packetId = packetId;
    }

    public Long getAcceptedUid() {
        return acceptedUid;
    }

    public void setAcceptedUid(Long acceptedUid) {
        this.acceptedUid = acceptedUid;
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

    public String getCoverId() {
        return coverId;
    }

    public void setCoverId(String coverId) {
        this.coverId = coverId;
    }

    public LocalDateTime getExpiredTime() {
        return expiredTime;
    }

    public void setExpiredTime(LocalDateTime expiredTime) {
        this.expiredTime = expiredTime;
    }
}
