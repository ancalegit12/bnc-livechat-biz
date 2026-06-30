package com.bnc.livechat.server.dto.red.packet;

import java.io.Serializable;

public class RedPacketSendOutList4ActivityWebReq implements Serializable {
    private Long uid;
    private String packetYear;
    private Integer currentPage;
    private Integer pageSize;

    public Long getUid() {
        return uid;
    }

    public void setUid(Long uid) {
        this.uid = uid;
    }

    public String getPacketYear() {
        return packetYear;
    }

    public void setPacketYear(String packetYear) {
        this.packetYear = packetYear;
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

    @Override
    public String toString() {
        return "SendOutRedPacketListQueryReq{" +
                "uid=" + uid +
                ", packetYear='" + packetYear + '\'' +
                ", currentPage=" + currentPage +
                ", pageSize=" + pageSize +
                '}';
    }
}
