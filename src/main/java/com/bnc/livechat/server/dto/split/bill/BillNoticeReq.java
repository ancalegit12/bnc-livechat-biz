package com.bnc.livechat.server.dto.split.bill;

import com.bnc.livechat.red.packet.api.annotation.DecryptBillId;

import javax.validation.constraints.NotNull;
import java.io.Serializable;

public class BillNoticeReq implements Serializable {
    @NotNull
    @DecryptBillId
    private String billId;

    private Long uid;

    public String getBillId() {
        return billId;
    }

    public void setBillId(String billId) {
        this.billId = billId;
    }

    public Long getUid() {
        return uid;
    }

    public void setUid(Long uid) {
        this.uid = uid;
    }
}
