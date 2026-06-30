package com.bnc.livechat.server.dto.split.bill;

import java.io.Serializable;
import java.math.BigDecimal;

public class SplitBillConfigResp implements Serializable {

    /**
     * 单人最大收款金额
     */
    private BigDecimal maximumSplitBillAmount;
    /**
     * 单人最小收款金额
     */
    private BigDecimal minimumSplitBillAmount;
    /**
     * 收款人数上限
     */
    private BigDecimal maximumParticipants;
    /**
     * 收款人数下限
     */
    private BigDecimal minimumParticipants;
    /**
     * 单日发起收款次数是否超出上限
     */
    private Boolean dailyLimitExceeded;
    /**
     * AA收款指导页链接后缀
     */
    private String splitBillGuideUrl;

    public BigDecimal getMaximumSplitBillAmount() {
        return maximumSplitBillAmount;
    }

    public void setMaximumSplitBillAmount(BigDecimal maximumSplitBillAmount) {
        this.maximumSplitBillAmount = maximumSplitBillAmount;
    }

    public BigDecimal getMinimumSplitBillAmount() {
        return minimumSplitBillAmount;
    }

    public void setMinimumSplitBillAmount(BigDecimal minimumSplitBillAmount) {
        this.minimumSplitBillAmount = minimumSplitBillAmount;
    }

    public BigDecimal getMaximumParticipants() {
        return maximumParticipants;
    }

    public void setMaximumParticipants(BigDecimal maximumParticipants) {
        this.maximumParticipants = maximumParticipants;
    }

    public BigDecimal getMinimumParticipants() {
        return minimumParticipants;
    }

    public void setMinimumParticipants(BigDecimal minimumParticipants) {
        this.minimumParticipants = minimumParticipants;
    }

    public Boolean getDailyLimitExceeded() {
        return dailyLimitExceeded;
    }

    public void setDailyLimitExceeded(Boolean dailyLimitExceeded) {
        this.dailyLimitExceeded = dailyLimitExceeded;
    }

    public String getSplitBillGuideUrl() {
        return splitBillGuideUrl;
    }

    public void setSplitBillGuideUrl(String splitBillGuideUrl) {
        this.splitBillGuideUrl = splitBillGuideUrl;
    }
}
