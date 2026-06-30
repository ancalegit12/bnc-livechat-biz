package com.bnc.livechat.server.dto.split.bill;

import java.io.Serializable;
import java.math.BigDecimal;

public class ParticipantDto implements Serializable {

    /**
     * 付款状态 0未付款 1 已付款
     */
    private Integer status;
    /**
     * 付款金额
     */
    private BigDecimal needToPay;

    public Integer getStatus() {
        return status;
    }

    public void setStatus(Integer status) {
        this.status = status;
    }

    public BigDecimal getNeedToPay() {
        return needToPay;
    }

    public void setNeedToPay(BigDecimal needToPay) {
        this.needToPay = needToPay;
    }
}
