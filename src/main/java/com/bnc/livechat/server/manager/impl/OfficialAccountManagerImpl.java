package com.bnc.livechat.server.manager.impl;

import com.akulaku.platform.components.serviceframework.client.annotations.ALClient;
import com.bnc.livechat.api.dto.official.*;
import com.bnc.livechat.api.service.OfficialAccountService;
import com.bnc.livechat.server.dto.OfficialAccountDetailsReq;
import com.bnc.livechat.server.dto.SubscribeReq;
import com.bnc.livechat.server.manager.OfficialAccountManager;
import com.bnc.neith.basic.page.BNCPageHelper;
import com.bnc.neith.basic.request.dto.RequestWrap;
import com.bnc.neith.basic.response.dto.ApiResponse;
import org.springframework.stereotype.Service;

@Service
public class OfficialAccountManagerImpl implements OfficialAccountManager {

    @ALClient
    private OfficialAccountService officialAccountService;

    @Override
    public ApiResponse<OfficialAccountDetailsResp> getOfficialAccountDetails(OfficialAccountDetailsReq req) {
        return ApiResponse.wapRpcResult(officialAccountService.getOfficialAccountDetails(req.getUid(), req.getOfficialAccountId(), RequestWrap.getCommonReq().getLanguageId()));
    }

    @Override
    public ApiResponse<?> subscribe(SubscribeReq req) {
        return ApiResponse.wapRpcResult(officialAccountService.subscribe(req.getUid(), req.getOfficialAccountId()));
    }

    @Override
    public ApiResponse<?> unsubscribe(SubscribeReq req) {
        return ApiResponse.wapRpcResult(officialAccountService.unsubscribe(req.getUid(), req.getOfficialAccountId()));
    }

    @Override
    public ApiResponse<BNCPageHelper<OfficialAccountDetailsResp>> getOfficialAccountPage(OfficialAccountListReq officialAccountListReq) {
        return ApiResponse.wapRpcResult(officialAccountService.getOfficialAccountPage(officialAccountListReq));
    }

    @Override
    public ApiResponse<BNCPageHelper<OfficialArtsResp>> getOfficialAccountArtPage(OfficialArtsReq officialArtsReq) {
        return ApiResponse.wapRpcResult(officialAccountService.getOfficialAccountArtPage(officialArtsReq));
    }
}
