package com.bnc.livechat.server.controller;

import com.bnc.livechat.api.dto.*;
import com.bnc.livechat.api.exception.ErrorCode;
import com.bnc.livechat.server.dto.ModifyAvatarReq;
import com.bnc.livechat.server.dto.ModifyNickNameReq;
import com.bnc.livechat.server.dto.UploadUrlReq;
import com.bnc.livechat.server.manager.MembershipManager;
import com.bnc.livechat.server.manager.UserManager;
import com.bnc.neith.basic.request.dto.RequestWrap;
import com.bnc.neith.basic.response.dto.ApiResponse;
import org.apache.commons.lang3.StringUtils;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import javax.management.remote.rmi._RMIConnection_Stub;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;


@RestController
public class UserController {

    @Resource
    private UserManager userManager;

    @Resource
    private MembershipManager membershipManager;

    private static final List<String> IMAGE_EXTENSIONS = Arrays.asList("jpg", "JPG", "jpeg", "JPEG", "png", "PNG");

    private static final List<String> IMAGE_CONTENT_TYPE = Arrays.asList("image/jpeg", "application/x-jpg ", "image/png", "application/x-png");

    private static final org.slf4j.Logger LOGGER = org.slf4j.LoggerFactory.getLogger(UserController.class);

    /**
     * @description: 获取用户个人资料
     * 只有此接口需要使用到等级图标，其他接口的图标已下架
     * @author: zouxy@akulaku.com
     */
    @PostMapping(value = {"/private/profile", "/private/half-login/profile"})
    public ApiResponse<UserProfileResp> getUserProfile() {
        Long uid = RequestWrap.getUid();
        LOGGER.info("uid {}", uid);
        ApiResponse<UserProfileResp> userResp = userManager.getUserProfile(uid);
        if (userResp.isSuccess() && null != userResp.getData()) {
            UserProfileResp userProfile = userResp.getData();
            // 仅有此接口会调用新版本的接口，其他场景均使用图标的空返回
            Optional.ofNullable(membershipManager.getMembershipDetailV2(uid)).ifPresent(x -> {
                x.setUid(null);
                userProfile.setMembership(x);
            });
        }
        return userResp;
    }

    /**
     * @description: 获取图片上传链接
     * @author: zouxy@akulaku.com
     * @date: 2021/7/29
     */
    @PostMapping(value = {"/private/image/upload/url", "/private/half-login/image/upload/url"})
    public ApiResponse<Map<String, String>> getUploadImageUrl(@RequestBody UploadUrlReq uploadUrlReq) {
        Long uid = RequestWrap.getUid();

        if (StringUtils.isBlank(uploadUrlReq.getContentType()) || StringUtils.isBlank(uploadUrlReq.getFileExt())) {
            return ApiResponse.error(ErrorCode.UPLOAD_FAILED);
        }

        if (!IMAGE_EXTENSIONS.contains(uploadUrlReq.getFileExt().toLowerCase())) {
            return ApiResponse.error(ErrorCode.UPLOAD_FAILED);
        }

        if (!IMAGE_CONTENT_TYPE.contains(uploadUrlReq.getContentType().toLowerCase())) {
            return ApiResponse.error(ErrorCode.UPLOAD_FAILED);
        }

        return userManager.getUploadImageUrl(uid, uploadUrlReq);
    }


    /**
     * @param: avatarFile 图片文件
     * @description: 更新用户头像
     * @author: zouxy@akulaku.com
     * @date: 2021/7/19
     */
    @PostMapping(value = {"/private/avatar/modify", "/private/half-login/avatar/modify"})
    public ApiResponse<Map<String, String>> modifyAvatar(@RequestBody ModifyAvatarReq req) {

        if (StringUtils.isBlank(req.getKey()) || StringUtils.isBlank(req.getUrl())) {
            return ApiResponse.error(com.byb.api.exception.ErrorCode.MISSING_PARAM);
        }

        req.setUid(RequestWrap.getUid());

        return userManager.modifyAvatar(req);
    }

    /**
     * @description: 修改昵称
     * @author: zouxy@akulaku.com
     * @date: 2021/7/19
     */
    @PostMapping(value = {"/private/nickname/modify", "/private/half-login/nickname/modify"})
    public ApiResponse modifyNickName(@RequestBody ModifyNickNameReq req) {

        if (StringUtils.isBlank(req.getNickName())) {
            return ApiResponse.error(com.byb.api.exception.ErrorCode.MISSING_PARAM);
        }

        req.setUid(RequestWrap.getUid());

        return userManager.modifyNickName(req);
    }

    @PostMapping(value = "/private/transfer/content/recognition")
    public ApiResponse<RecognitionResp> recognition(@Validated @RequestBody RecognitionReq req) {
        return userManager.recognition(req);
    }

    /**
     * @description: 获取Livechat配置
     * @author: zouxy@akulaku.com
     */
    @PostMapping(value = "/public/config")
    public ApiResponse<?> getLivechatConfig() {
        return userManager.getLivechatConfig();
    }

    /**
     * 手机号批量查询用户是否注册、开户
     * 从原有的接口/app/private/user/phone/has-account/general平移过来
     *
     * @param request
     * @return
     */
    @PostMapping(value = {"/private/user/phone/info", "/private/half-login/user/phone/info"})
    public ApiResponse<List<UserAccountInfoResp>> batchQueryUserAccountInfo(@RequestBody UserAccountInfoReq request) {
        // 设置当前操作人员的uid
        request.setUid(RequestWrap.getUid());
        return userManager.batchQueryUserAccountInfo(request);
    }

    /**
     * @description: 搜索用户资料
     * @author: zouxy@akulaku.com
     * @date: 2021/7/20
     */
    @PostMapping("/private/half-login/user/search")
    public ApiResponse<List<UserSearchResp>> searchUser(@RequestBody UserSearchReq req) {
        return userManager.searchUser(RequestWrap.getUid(), req);
    }

    /**
     * 半登陆态检查
     *
     * @return
     */
    @PostMapping(value = "/private/half-login/userService/checkHalfLogin")
    public ApiResponse<?> checkHalfLogin(@RequestHeader(value = "accessToken", required = false) String accessToken,
                                         @RequestHeader(value = "semiAccessToken", required = false) String semiAccessToken) {

        // 请求头里没有token视为未登陆
        if (StringUtils.isBlank(accessToken) && StringUtils.isBlank(semiAccessToken)) {
            return ApiResponse.error(com.byb.api.exception.ErrorCode.PASSPORT_UN_LOGIN);
        }
        return userManager.checkHalfLogin(accessToken, semiAccessToken);
    }
}
