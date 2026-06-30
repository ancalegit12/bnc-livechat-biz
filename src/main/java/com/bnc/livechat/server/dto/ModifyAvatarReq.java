package com.bnc.livechat.server.dto;

import java.io.Serializable;

public class ModifyAvatarReq implements Serializable {
    private Long uid;
    private String key;
    private String url;

    public Long getUid() {
        return uid;
    }

    public void setUid(Long uid) {
        this.uid = uid;
    }

    public String getKey() {
        return key;
    }

    public void setKey(String key) {
        this.key = key;
    }

    public String getUrl() {
        return url;
    }

    public void setUrl(String url) {
        this.url = url;
    }
}
