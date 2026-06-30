package com.bnc.livechat.server.dto;

import lombok.Data;

import java.io.Serializable;

@Data
public class ModifyNickNameReq implements Serializable {
    private Long uid;
    private String nickName;
}


