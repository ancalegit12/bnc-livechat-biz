package com.bnc.livechat.server.dto.red.packet;

import javax.validation.constraints.NotNull;
import java.io.Serializable;

public class RedPacketBasicReq implements Serializable {

    @NotNull
    private Long packetId;

    private Long uid;

    private Integer source;

    public Long getPacketId() {
        return packetId;
    }

    public void setPacketId(Long packetId) {
        this.packetId = packetId;
    }

    public Long getUid() {
        return uid;
    }

    public void setUid(Long uid) {
        this.uid = uid;
    }

    public Integer getSource() {
        return source;
    }

    public void setSource(Integer source) {
        this.source = source;
    }
}
