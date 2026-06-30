package com.bnc.livechat.server.manager.impl;

import com.akulaku.platform.components.serviceframework.client.annotations.ALClient;
import com.alibaba.fastjson.JSONObject;
import com.bnc.livechat.server.manager.DictionaryManager;
import com.bnc.neith.basic.request.dto.RequestWrap;
import com.bnc.neith.basic.response.dto.ApiResponse;
import com.byb.api.constant.FieldConstants;
import com.byb.api.exception.BybException;
import com.byb.api.service.system.DictionaryService;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import static com.byb.api.constant.FieldConstants.CACHE_EXPIRE_5;


/**
 * 数据字典
 *
 * @author lixg
 */
@Service
public class DictionaryManagerImpl implements DictionaryManager {
    private static final Logger log = LoggerFactory.getLogger(DictionaryManagerImpl.class);

    @ALClient(timeout = FieldConstants.RPC_TIME_OUT)
    private DictionaryService dictionaryService;

    @Override
    public ApiResponse<JSONObject> getDictionary(String key, boolean internationalized) {
        String languageId = internationalized ? RequestWrap.getCommonReq().getLanguageId() : StringUtils.EMPTY;
        try {
            JSONObject value = dictionaryService.getCachedConfigByKey(languageId, key, JSONObject.class, CACHE_EXPIRE_5);
            return ApiResponse.succ(value);
        } catch (BybException e) {
            return ApiResponse.error(e.getErrCode(), e.getArgs());
        }
    }
}
