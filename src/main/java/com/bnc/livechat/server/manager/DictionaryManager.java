package com.bnc.livechat.server.manager;


import com.alibaba.fastjson.JSONObject;
import com.bnc.neith.basic.response.dto.ApiResponse;
import com.byb.api.dto.AnnounceDetailReq;
import com.byb.api.dto.AnnounceDetailResp;
import com.byb.api.dto.ServiceRangeResp;

import java.util.Map;

/**
 * 数据字典
 *
 * @author lixg
 */
public interface DictionaryManager {

    /**
     * 查询数据字典
     * @param key 数据字典
     * @param internationalized 是否内置
     * @return 数据字典
     * @author lixg
     */
    ApiResponse<JSONObject> getDictionary(String key, boolean internationalized);
}
