package com.bnc.livechat.server.dto.split.bill;

import com.bnc.livechat.red.packet.api.dto.SaveSplitBillReq;

import java.util.List;

public class SplitBillMsgReq {
    private Long billId;
    private Long initiator;
    private Integer contactType;
    private String scope;
    private Long amount;
    private String note;

    private List<SaveSplitBillReq.Participant> participants;

    public Long getBillId() {
        return billId;
    }

    public void setBillId(Long billId) {
        this.billId = billId;
    }

    public Long getInitiator() {
        return initiator;
    }

    public void setInitiator(Long initiator) {
        this.initiator = initiator;
    }

    public Integer getContactType() {
        return contactType;
    }

    public void setContactType(Integer contactType) {
        this.contactType = contactType;
    }

    public String getScope() {
        return scope;
    }

    public void setScope(String scope) {
        this.scope = scope;
    }

    public Long getAmount() {
        return amount;
    }

    public void setAmount(Long amount) {
        this.amount = amount;
    }

    public String getNote() {
        return note;
    }

    public void setNote(String note) {
        this.note = note;
    }

    public List<SaveSplitBillReq.Participant> getParticipants() {
        return participants;
    }

    public void setParticipants(List<SaveSplitBillReq.Participant> participants) {
        this.participants = participants;
    }

    @Override
    public String toString() {
        return "SplitBillMsgReq{" +
                "billId=" + billId +
                ", initiator=" + initiator +
                ", contactType=" + contactType +
                ", scope='" + scope + '\'' +
                ", amount=" + amount +
                ", note='" + note + '\'' +
                ", participants=" + participants +
                '}';
    }
}
