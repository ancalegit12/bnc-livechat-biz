package com.bnc.livechat.server.controller;

import com.akulaku.platform.components.serviceframework.client.annotations.ALClient;
import com.bnc.livechat.api.dto.official.*;
import com.bnc.livechat.api.service.OfficialAccountService;
import com.bnc.livechat.server.dto.OfficialAccountDetailsReq;
import com.bnc.livechat.server.dto.SubscribeReq;
import com.bnc.livechat.server.manager.OfficialAccountManager;
import com.bnc.neith.basic.page.BNCPageHelper;
import com.bnc.neith.basic.request.dto.RequestWrap;
import com.bnc.neith.basic.response.dto.ApiResponse;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;


@RestController
public class OfficialAccountController {

    @Resource
    private OfficialAccountManager officialAccountManager;

    @ALClient()
    private OfficialAccountService officialAccountService;
    /**
     * @description: 订阅公众号
     * @author: zouxy@akulaku.com
     * @date: 2021/10/8
     */
    @PostMapping(value = {"/private/official/account/subscribe", "/private/half-login/official/account/subscribe"})
    public ApiResponse<?> subscribe(@Validated @RequestBody SubscribeReq req) {
        req.setUid(RequestWrap.getUid());
        return officialAccountManager.subscribe(req);
    }

    /**
     * @description: 取消订阅公众号
     * @author: zouxy@akulaku.com
     * @date: 2021/10/8
     */
    @PostMapping(value = {"/private/official/account/unsubscribe", "/private/half-login/official/account/unsubscribe"})
    public ApiResponse<?> unsubscribe(@Validated @RequestBody SubscribeReq req) {
        req.setUid(RequestWrap.getUid());
        return officialAccountManager.unsubscribe(req);
    }

    /**
     * @description: 公众号详情
     * @author: zouxy@akulaku.com
     * @date: 2021/10/8
     */
    @PostMapping(value = {"/private/official/account/details", "/private/half-login/official/account/details"})
    public ApiResponse<OfficialAccountDetailsResp> getOfficialAccountDetails(@Validated @RequestBody OfficialAccountDetailsReq req) {
        req.setUid(RequestWrap.getUid());
        return officialAccountManager.getOfficialAccountDetails(req);
    }

    /**
     * 获取公众号列表
     * @param req
     * @return
     */
    @PostMapping(value = {"/private/official/account/getOfficialAccountPage", "/private/half-login/official/account/getOfficialAccountPage"})
    public ApiResponse<BNCPageHelper<OfficialAccountDetailsResp>> getOfficialAccountPage(@RequestBody OfficialAccountListReq req) {
        req.setUid(RequestWrap.getUid());
        return officialAccountManager.getOfficialAccountPage(req);
    }

    /**
     * @description: 公众号详情
     * @author: zouxy@akulaku.com
     * @date: 2021/10/8
     */
    @PostMapping(value = {"/private/official/account/getArtPage", "/private/half-login/official/account/getArtPage"})
    public ApiResponse<BNCPageHelper<OfficialArtsResp>> getOfficialAccountArtPage(@RequestBody OfficialArtsReq req) {
        return officialAccountManager.getOfficialAccountArtPage(req);
    }
}
