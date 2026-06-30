package com.bnc.livechat.server.dto.red.packet;

import java.io.Serializable;

public class RedPacketConfigResp implements Serializable {
    private Long maximumPackets;
    private Long maximumMembers;
    private Long defaultMaximumPackets;
    private Long maximumRandomAmount;
    private Long maximumFixAmount;
    private Long minimumFixAmount;
    private Long minimumRandomAmount;
    private Boolean dailyAmountExceeded;
    /**
     * 使用奖励金的最低红包个数
     */
    private Long minPacketsWithBonus;

    public Long getMaximumPackets() {
        return maximumPackets;
    }

    public void setMaximumPackets(Long maximumPackets) {
        this.maximumPackets = maximumPackets;
    }

    public Long getDefaultMaximumPackets() {
        return defaultMaximumPackets;
    }

    public void setDefaultMaximumPackets(Long defaultMaximumPackets) {
        this.defaultMaximumPackets = defaultMaximumPackets;
    }

    public Long getMaximumRandomAmount() {
        return maximumRandomAmount;
    }

    public void setMaximumRandomAmount(Long maximumRandomAmount) {
        this.maximumRandomAmount = maximumRandomAmount;
    }

    public Long getMaximumFixAmount() {
        return maximumFixAmount;
    }

    public void setMaximumFixAmount(Long maximumFixAmount) {
        this.maximumFixAmount = maximumFixAmount;
    }

    public Long getMinimumFixAmount() {
        return minimumFixAmount;
    }

    public void setMinimumFixAmount(Long minimumFixAmount) {
        this.minimumFixAmount = minimumFixAmount;
    }

    public Long getMinimumRandomAmount() {
        return minimumRandomAmount;
    }

    public void setMinimumRandomAmount(Long minimumRandomAmount) {
        this.minimumRandomAmount = minimumRandomAmount;
    }

    public Boolean getDailyAmountExceeded() {
        return dailyAmountExceeded;
    }

    public void setDailyAmountExceeded(Boolean dailyAmountExceeded) {
        this.dailyAmountExceeded = dailyAmountExceeded;
    }

    public Long getMinPacketsWithBonus() {
        return minPacketsWithBonus;
    }

    public void setMinPacketsWithBonus(Long minPacketsWithBonus) {
        this.minPacketsWithBonus = minPacketsWithBonus;
    }

    public Long getMaximumMembers() {
        return maximumMembers;
    }

    public void setMaximumMembers(Long maximumMembers) {
        this.maximumMembers = maximumMembers;
    }

    @Override
    public String toString() {
        return "RedPacketConfigResp{" +
                "maximumPackets=" + maximumPackets +
                ", defaultMaximumPackets=" + defaultMaximumPackets +
                ", maximumRandomAmount=" + maximumRandomAmount +
                ", maximumFixAmount=" + maximumFixAmount +
                ", minimumFixAmount=" + minimumFixAmount +
                ", minimumRandomAmount=" + minimumRandomAmount +
                ", minPacketsWithBonus=" + minPacketsWithBonus +
                ", dailyAmountExceeded=" + dailyAmountExceeded +
                '}';
    }
}
