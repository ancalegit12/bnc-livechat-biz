package com.bnc.livechat.server.dto.red.packet;

import java.io.Serializable;

/**
 * @author bingbing
 * @version 1.0
 * @Date 2022/4/2 16:23
 */
public class RedPacketSimpleQueryResp implements Serializable {

    /**
     * 剩余几个未领取
     */
    private Integer remainQty;

    /**
     * 红包过期时间
     */
    private Long packetExpiredTime;

    public Integer getRemainQty() {
        return remainQty;
    }

    public void setRemainQty(Integer remainQty) {
        this.remainQty = remainQty;
    }

    public Long getPacketExpiredTime() {
        return packetExpiredTime;
    }

    public void setPacketExpiredTime(Long packetExpiredTime) {
        this.packetExpiredTime = packetExpiredTime;
    }

    @Override
    public String toString() {
        return "RedPacketSimpleQueryResp{" +
                "remainQty=" + remainQty +
                ", packetExpiredTime=" + packetExpiredTime +
                '}';
    }
}
