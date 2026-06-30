package com.bnc.livechat.server.dto.red.packet;

import java.io.Serializable;

/**
 * @author bingbing
 * @version 1.0
 * @Date 2022/4/2 16:22
 */
public class RedPacketSimpleQueryReq implements Serializable {
    private String externalPacketId;

    private Long uid;

    public String getExternalPacketId() {
        return externalPacketId;
    }

    public void setExternalPacketId(String externalPacketId) {
        this.externalPacketId = externalPacketId;
    }

    public Long getUid() {
        return uid;
    }

    public void setUid(Long uid) {
        this.uid = uid;
    }

    @Override
    public String toString() {
        return "RedPacketSimpleQueryReq{" +
                "externalPacketId='" + externalPacketId + '\'' +
                ", uid=" + uid +
                '}';
    }
}
