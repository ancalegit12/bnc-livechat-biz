package com.bnc.livechat.server.manager;


import com.bnc.livechat.api.dto.official.*;
import com.bnc.livechat.server.dto.OfficialAccountDetailsReq;
import com.bnc.livechat.server.dto.SubscribeReq;
import com.bnc.neith.basic.page.BNCPageHelper;
import com.bnc.neith.basic.response.dto.ApiResponse;

public interface OfficialAccountManager {

    ApiResponse<OfficialAccountDetailsResp> getOfficialAccountDetails(OfficialAccountDetailsReq req);

    ApiResponse<?> subscribe(SubscribeReq req);

    ApiResponse<?> unsubscribe(SubscribeReq req);

    /**
     * 获取公众号列表，分页
     * @param officialAccountListReq
     * @return
     */
    ApiResponse<BNCPageHelper<OfficialAccountDetailsResp>> getOfficialAccountPage(OfficialAccountListReq officialAccountListReq);

    /**
     * 获取文章列表
     * 1. 获取所有的文章列表
     * 2. 获取指定公众号的文章列表
     * @param officialArtsReq
     * @return
     */
    ApiResponse<BNCPageHelper<OfficialArtsResp>> getOfficialAccountArtPage(OfficialArtsReq officialArtsReq);
}
