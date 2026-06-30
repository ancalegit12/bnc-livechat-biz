package com.bnc.livechat.server.controller;

import com.bnc.livechat.api.dto.SearchContactsReq;
import com.bnc.livechat.api.dto.SearchContactsResp;
import com.bnc.livechat.server.manager.ContactsManager;
import com.bnc.neith.basic.page.BNCPageHelper;
import com.bnc.neith.basic.request.dto.RequestWrap;
import com.bnc.neith.basic.response.dto.ApiResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.List;

/**
 * @program: livechat-biz
 * @description: 常用联系人接口类
 * @author: Huang Ying
 * @create: 2022-02-28 15:57
 **/
@RestController
public class ContactsController {

    private static final Logger log = LoggerFactory.getLogger(ContactsController.class);

    @Resource
    private ContactsManager contactsManager;

    /**
     * 查询最近转账联系人，包括历史转账，邀请和被邀请好友，可根据账户类型过滤
     * 由mobile-biz平移过来，老接口不再做升级
     *
     * @param request
     * @return
     */
    @PostMapping(value = {"/private/transfer/contacts/search", "/private/half-login/transfer/contacts/search"})
    public ApiResponse<List<SearchContactsResp>> searchTransferContacts(@RequestBody SearchContactsReq request) {
        // 灰度解除，相关代码下线
        // 重构后的联系人索引查询
        return contactsManager.searchContacts(request);
    }

    /**
     * 重构后的联系人查询，暂时不对外开放
     * 支持分页
     *
     * @param request
     * @return
     */
    @PostMapping(value = "/private/half-login/transfer/contacts/search/v2")
    public ApiResponse<BNCPageHelper<SearchContactsResp>> searchTransferContactsV2(@RequestBody SearchContactsReq request) {
        return contactsManager.searchContactPage(request);
    }
}
