package com.bnc.livechat.server.manager;

import com.bnc.livechat.api.dto.SearchContactsReq;
import com.bnc.livechat.api.dto.SearchContactsResp;
import com.bnc.neith.basic.page.BNCPageHelper;
import com.bnc.neith.basic.response.dto.ApiResponse;
import org.springframework.web.bind.annotation.RequestBody;

import java.util.List;


/**
 * @author huangying1
 */
public interface ContactsManager {

    /**
     * 模糊搜索转账联系人
     * @param request
     * @return
     */
    @Deprecated
    ApiResponse<List<SearchContactsResp>> searchTransferContacts(@RequestBody SearchContactsReq request);

    /**
     * 模糊搜索联系人
     * 针对重构后的索引
     * @param request
     * @return
     */
    ApiResponse<List<SearchContactsResp>> searchContacts(@RequestBody SearchContactsReq request);

    /**
     * 模糊搜索联系人，支持分页
     * 针对重构后的索引
     * @param request
     * @return
     */
    ApiResponse<BNCPageHelper<SearchContactsResp>> searchContactPage(@RequestBody SearchContactsReq request);
}
