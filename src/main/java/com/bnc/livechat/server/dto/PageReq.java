package com.bnc.livechat.server.dto;

import java.io.Serializable;

public class PageReq implements Serializable {

    private static final long serialVersionUID = 107985323611778939L;

    private Integer currentPage = 1;
    private Integer pageSize = 20;

    public PageReq() {
    }

    public Integer getCurrentPage() {
        return this.currentPage;
    }

    public void setCurrentPage(Integer currentPage) {
        this.currentPage = currentPage;
    }

    public Integer getPageSize() {
        return this.pageSize;
    }

    public void setPageSize(Integer pageSize) {
        this.pageSize = pageSize;
    }
}
