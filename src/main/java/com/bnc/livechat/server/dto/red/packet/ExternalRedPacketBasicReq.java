package com.bnc.livechat.server.dto.red.packet;

import javax.validation.constraints.NotNull;
import java.io.Serializable;

public class ExternalRedPacketBasicReq implements  Serializable {

    /**
     * 加密后的红包id
     */
    @NotNull
    private String externalPacketId;

    public String getExternalPacketId() {
        return externalPacketId;
    }

    public void setExternalPacketId(String externalPacketId) {
        this.externalPacketId = externalPacketId;
    }

    @Override
    public String toString() {
        return "ExternalRedPacketBasicReq{" +
                "externalPacketId='" + externalPacketId + '\'' +
                '}';
    }
}
