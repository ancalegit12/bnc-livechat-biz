package com.bnc.livechat.server.dto.red.packet;

import javax.validation.constraints.NotNull;
import java.io.Serializable;


public class ExternalRedPacketDetailReq implements Serializable {
    @NotNull
    private String externalPacketId;
    @NotNull
    private Integer currentPage;
    @NotNull
    private Integer pageSize;

    public String getExternalPacketId() {
        return externalPacketId;
    }

    public void setExternalPacketId(String externalPacketId) {
        this.externalPacketId = externalPacketId;
    }

    public Integer getCurrentPage() {
        return currentPage;
    }

    public void setCurrentPage(Integer currentPage) {
        this.currentPage = currentPage;
    }

    public Integer getPageSize() {
        return pageSize;
    }

    public void setPageSize(Integer pageSize) {
        this.pageSize = pageSize;
    }
}
