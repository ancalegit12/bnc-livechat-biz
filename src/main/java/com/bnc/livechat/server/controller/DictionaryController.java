package com.bnc.livechat.server.controller;

import com.alibaba.fastjson.JSONObject;
import com.bnc.livechat.server.manager.DictionaryManager;
import com.bnc.neith.basic.response.dto.ApiResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;

/**
 * 数据字典相关
 * 功能聚合，从mobile-biz平移过来，只挪需要的接口
 * /public/dic/common 接口因有额外的apollo配置项，为防止配置不一致，未平移
 *
 * @author huangying
 */
@RestController
public class DictionaryController {

    private static final Logger log = LoggerFactory.getLogger(DictionaryController.class);
    @Resource
    private DictionaryManager dictionaryManager;

    /**
     * 查询数据字典
     * @param key 数据字典
     * @return 数据字典
     * @author lixg
     */
    @PostMapping("/public/dic/{key}")
    public ApiResponse<JSONObject> getDictionary(@PathVariable String key) {
        log.info("数据字典key {} ",key);
        return dictionaryManager.getDictionary(key, true);
    }

    /**
     * 获取不带国际化属性的数据字典值，即不带languageId
     * @param key
     * @return
     */
    @PostMapping("/public/dic/uni18n/{key}")
    public ApiResponse<JSONObject> getUni18nDictionaryValue(@PathVariable String key) {
        return dictionaryManager.getDictionary(key, false);
    }
}
