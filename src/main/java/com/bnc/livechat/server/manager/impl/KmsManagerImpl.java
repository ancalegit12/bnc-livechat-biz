package com.bnc.livechat.server.manager.impl;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.bnc.livechat.server.manager.KmsManager;
import com.bnc.neith.basic.utils.HttpClientUtil;
import org.apache.commons.collections4.MapUtils;
import org.apache.commons.lang.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;


@Service
public class KmsManagerImpl implements KmsManager {

    private static final Logger LOGGER = LoggerFactory.getLogger(KmsManagerImpl.class);

    @Value("${kms.app.id:null}")
    private String kmsAppId;

    @Value("${kms.token:null}")
    private String KmsToken;

    @Value("${kms.decrypt.api:null}")
    private String kmsDecryptApi;

    @Override
    public String decrypt(String encryptedText) throws Exception {
        if (StringUtils.isBlank(encryptedText)) {
            return "";
        }
        String request = buildDecryptRequest(encryptedText);
        LOGGER.info("Kms decrypt request: {}", request);
        String responseBody = HttpClientUtil.postJson(kmsDecryptApi, null, request);
        LOGGER.info("Kms decrypt response: {}", responseBody);
        return retrieveDecryptedText(responseBody);
    }

    private String buildDecryptRequest(String encryptedText) {
        JSONObject body = new JSONObject();
        body.put("appId", kmsAppId);
        body.put("token", KmsToken);
        body.put("data", encryptedText);
        return body.toJSONString();
    }

    private String retrieveDecryptedText(String responseBody) {
        JSONObject body = JSON.parseObject(responseBody);
        return MapUtils.getString(body, "data", "");
    }
}
