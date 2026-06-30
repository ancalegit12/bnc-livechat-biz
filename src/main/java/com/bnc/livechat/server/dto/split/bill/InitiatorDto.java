package com.bnc.livechat.server.dto.split.bill;

import java.io.Serializable;
import java.math.BigDecimal;

public class InitiatorDto implements Serializable {

    /**
     * 0未收齐 1已收齐
     */
    private Integer status;
    /**
     * 已收款金额
     */
    private BigDecimal received;

    public Integer getStatus() {
        return status;
    }

    public void setStatus(Integer status) {
        this.status = status;
    }

    public BigDecimal getReceived() {
        return received;
    }

    public void setReceived(BigDecimal received) {
        this.received = received;
    }
}
