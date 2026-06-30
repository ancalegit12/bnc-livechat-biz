package com.bnc.livechat.server.controller;

import com.bnc.livechat.api.dto.*;
import com.bnc.livechat.api.eum.LanguageIdEnum;
import com.bnc.livechat.server.manager.FriendManager;
import com.bnc.livechat.server.util.ValidateUtil;
import com.bnc.neith.basic.request.dto.RequestWrap;
import com.bnc.neith.basic.response.dto.ApiResponse;
import com.byb.api.constant.FieldConstants;
import com.byb.api.exception.ErrorCode;
import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

import static com.bnc.neith.basic.exception.ErrorCode.MISSING_PARAM;

/**
 * @author huangying1
 */
@RestController
public class FriendController {

    private static final Logger LOGGER = LoggerFactory.getLogger(FriendController.class);

    @Resource
    private FriendManager friendManager;

    /**
     * @description: 新增联系人
     */
    @PostMapping(value = {"/private/friend/add", "/private/half-login/friend/add"})
    public ApiResponse<Void> addFriend(@Validated @RequestBody FriendReq request) {
        Long uid = RequestWrap.getUid();
        LOGGER.info("FriendReq {}", request);

        if (StringUtils.isNotBlank(request.getOppositePhone())) {
            request.setOppositePhone(ValidateUtil.removeMobilePrefixV2(request.getOppositePhone()));
        }

        return friendManager.addFriend(uid, request);
    }

    /**
     * @description: 更新联系人
     */
    @PostMapping(value = {"/private/friend/modify", "/private/half-login/friend/modify"})
    public ApiResponse<Void> modifyFriend(@Validated @RequestBody FriendUpdateReq request) {
        Long uid = RequestWrap.getUid();
        LOGGER.info("uid {}", uid);

        if (StringUtils.isNotBlank(request.getOppositePhone())) {
            request.setOppositePhone(ValidateUtil.removeMobilePrefixV2(request.getOppositePhone()));
        }

        return friendManager.updateFriend(uid, request);
    }

    /**
     * @description: 获取联系人资料
     * @author: zouxy@akulaku.com
     * @date: 2021/7/20
     */
    @PostMapping(value = {"/private/friend/profile", "/private/half-login/friend/profile"})
    public ApiResponse<FriendProfileResp> getFriendProfile(@RequestBody FriendProfileReq req) {
        if (StringUtils.isBlank(req.getPhoneNumber()) && StringUtils.isBlank(req.getBncAccount()) && StringUtils.isBlank(req.getSearchContent())) {
            return ApiResponse.error(MISSING_PARAM);
        }

        if (StringUtils.isNotBlank(req.getPhoneNumber())) {
            req.setPhoneNumber(ValidateUtil.removeMobilePrefixV2(req.getPhoneNumber()));
            if (!ValidateUtil.checkPhoneNumberFormat(req.getPhoneNumber())) {
                return ApiResponse.error(ErrorCode.PHONE_NUMBER_FORMAT_ERROR, FieldConstants.PHONE_NUMBER);
            }
        }

        req.setUid(RequestWrap.getUid());
        return friendManager.getFriendProfile(req);
    }

    /**
     * @description: 获取已建立会话的联系人资料
     * @author: zouxy@akulaku.com
     * @date: 2021/7/20
     */
    @PostMapping(value = {"/private/dialog/friend/profile", "/private/half-login/dialog/friend/profile"})
    public ApiResponse<List<FriendProfileResp>> getFriendProfileInDialog(@RequestBody FriendsInDialogProfileReq req) {
        if (CollectionUtils.isEmpty(req.getAccounts())) {
            return ApiResponse.error(MISSING_PARAM);
        }

        req.setAccounts(req.getAccounts().stream().filter(StringUtils::isNotBlank).collect(Collectors.toList()));

        req.setUid(RequestWrap.getUid());
        req.setAccounts(req.getAccounts().stream().filter(StringUtils::isNotBlank).collect(Collectors.toList()));
        return friendManager.getFriendProfileInDialog(req);
    }


    /**
     * @description: 获取联系人封锁状态
     * @author: zouxy@akulaku.com
     * @date: 2021/7/20
     */
    @PostMapping("/private/friend/block/status")
    public ApiResponse<FriendBlockStatusResp> getFriendBlockStatus(@RequestBody FriendBlockReq req) {
        req.setUid(RequestWrap.getUid());
        return friendManager.getFriendBlockStatus(req);
    }

    /**
     * @description: 封锁联系人
     * @author: zouxy@akulaku.com
     * @date: 2021/7/20
     */
    @PostMapping(value = {"/private/friend/block", "/private/half-login/friend/block"})
    public ApiResponse<?> blockFriend(@RequestBody FriendBlockReq req) {
        if (Objects.isNull(req.getFriendUid())) {
            return ApiResponse.error(MISSING_PARAM);
        }

        req.setUid(RequestWrap.getUid());

        if (req.getFriendUid().equals(req.getUid())) {
            return ApiResponse.error(com.bnc.livechat.api.exception.ErrorCode.BLOCK_FAILED);
        }

        return friendManager.blockFriend(req);
    }

    /**
     * @description: 解除封锁联系人
     * @author: zouxy@akulaku.com
     * @date: 2021/7/20
     */
    @PostMapping(value = {"/private/friend/unblock", "/private/half-login/friend/unblock"})
    public ApiResponse<?> unblockFriend(@RequestBody FriendBlockReq req) {
        if (Objects.isNull(req.getFriendUid())) {
            return ApiResponse.error(MISSING_PARAM);
        }

        req.setUid(RequestWrap.getUid());

        if (req.getFriendUid().equals(req.getUid())) {
            return ApiResponse.error(com.bnc.livechat.api.exception.ErrorCode.UNBLOCK_FAILED);
        }

        return friendManager.unblockFriend(req);
    }


    /**
     * @description: 获取好友关系类型列表
     */
    @PostMapping(value = {"/private/friend/relation/types", "/private/half-login/friend/relation/types"})
    public ApiResponse<?> getFriendRelationTypes() {
        Long uid = RequestWrap.getUid();
        LOGGER.info("uid {}", uid);
        FriendRelationTypeReq request = new FriendRelationTypeReq();
        request.setLanguageId(StringUtils.isBlank(RequestWrap.getCommonReq().getLanguageId()) ?
                LanguageIdEnum.IN.toValue() : RequestWrap.getCommonReq().getLanguageId());
        return friendManager.getFriendRelationTypes(request);
    }

    /**
     * @description: 是否存在couple关系
     */
    @PostMapping(value = {"/private/friend/relation/couple/exists", "/private/half-login/friend/relation/couple/exists"})
    public ApiResponse<?> relationCoupleExists() {
        return friendManager.relationCoupleExists(RequestWrap.getUid());
    }


}
