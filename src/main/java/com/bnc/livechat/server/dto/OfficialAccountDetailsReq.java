package com.bnc.livechat.server.dto;

import javax.validation.constraints.NotNull;

public class OfficialAccountDetailsReq {
    @NotNull
    private Long officialAccountId;
    private Long uid;

    public Long getOfficialAccountId() {
        return officialAccountId;
    }

    public void setOfficialAccountId(Long officialAccountId) {
        this.officialAccountId = officialAccountId;
    }

    public Long getUid() {
        return uid;
    }

    public void setUid(Long uid) {
        this.uid = uid;
    }
}
