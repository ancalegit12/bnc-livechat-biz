package com.bnc.livechat.server.manager.impl;

import com.akulaku.platform.components.base.util.domain.ALResponse;
import com.akulaku.platform.components.serviceframework.client.annotations.ALClient;
import com.bnc.es.api.search.SearchFriendsHit;
import com.bnc.es.api.search.SearchUserHit;
import com.bnc.es.api.service.es.EsService;
import com.bnc.livechat.api.dto.*;
import com.bnc.livechat.api.exception.ErrorCode;
import com.bnc.livechat.api.service.ImUserService;
import com.bnc.livechat.api.service.client.LivechatService;
import com.bnc.livechat.server.config.UserDefaultAvatarConfig;
import com.bnc.livechat.server.dto.ModifyAvatarReq;
import com.bnc.livechat.server.dto.ModifyNickNameReq;
import com.bnc.livechat.server.dto.UploadUrlReq;
import com.bnc.livechat.server.manager.MembershipManager;
import com.bnc.livechat.server.manager.UserManager;
import com.bnc.livechat.server.util.CommonUtil;
import com.bnc.livechat.server.util.ValidateUtil;
import com.bnc.neith.basic.response.dto.ApiResponse;
import com.bnc.neith.ceph.utils.ObjectStorePathEnum;
import com.bnc.neith.ceph.utils.OssPropertiesConfig;
import com.bnc.neith.ceph.utils.OssUtils;
import com.bnc.sso.api.service.AppSessionServcie;
import com.bnc.usercenter.api.dto.user.UserResp;
import com.bnc.usercenter.api.service.UserService;
import com.byb.api.constant.FieldConstants;
import com.google.common.collect.ImmutableMap;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;

import javax.annotation.Resource;
import java.util.*;
import java.util.stream.Collectors;


@Service
public class UserManagerImpl implements UserManager {

    @ALClient(timeout = 5000)
    private EsService esService;

    @ALClient(timeout = FieldConstants.RPC_TIME_OUT)
    private ImUserService userService;

    @ALClient(timeout = FieldConstants.RPC_TIME_OUT)
    private UserService userCenterService;

    @ALClient
    private LivechatService livechatService;

    @ALClient(timeout = FieldConstants.RPC_TIME_OUT)
    private AppSessionServcie appSessionServcie;


    @Resource
    private MembershipManager membershipManager;

    @Resource
    private UserDefaultAvatarConfig userDefaultAvatarConfig;

    private static final org.slf4j.Logger LOGGER = org.slf4j.LoggerFactory.getLogger(UserManagerImpl.class);

    @Override
    public ApiResponse<UserProfileResp> getUserProfile(Long uid) {
        LOGGER.info("uid {}", uid);
        ALResponse<UserProfileResp> userRes = userService.getUserProfile(uid);
        if (userRes.resultIsSuccess() && Objects.nonNull(userRes.getData())) {
            UserProfileResp userProfileResp = userRes.getData();
            userProfileResp.setName(CommonUtil.maskAccountName(userProfileResp.getName()));
            if (!CollectionUtils.isEmpty(userDefaultAvatarConfig.getDefaultImageSet())) {
                userProfileResp.setIsDefaultAvatar(userDefaultAvatarConfig.getDefaultImageSet().contains(userProfileResp.getAvatar()) ? 1 : 2);   //不是默认头像，则已经上传了头像
            }
            ALResponse<UserResp> userRl = userCenterService.getUser(uid);
            if (userRl.resultIsSuccess() && Objects.nonNull(userRl.getData())) {
                userProfileResp.setName(CommonUtil.maskAccountName(userRl.getData().getCustomerName()));
            }
            userRes.setData(userProfileResp);

            Optional.ofNullable(membershipManager.getMembershipDetail(uid)).ifPresent(x -> {
                x.setUid(null);
                userProfileResp.setMembership(x);
            });
            return ApiResponse.wapRpcResult(userRes);
        }

        return ApiResponse.succ();
    }

    @Override
    public Map<Long, UserProfileResp> getUserProfiles(List<Long> uidList) {
        // 参数校验
        if(null == uidList || uidList.size() == 0) {
            return new HashMap<>(16);
        }

        ALResponse<List<UserProfileResp>> userRes = userService.getUserProfiles(uidList);
        if (userRes.resultIsSuccess() && Objects.nonNull(userRes.getData())) {
            List<UserProfileResp> list = userRes.getData();
            if (null != list && list.size() > 0) {
                list.stream().forEach(userProfileResp -> {
                    if (!CollectionUtils.isEmpty(userDefaultAvatarConfig.getDefaultImageSet())) {
                        userProfileResp.setIsDefaultAvatar(userDefaultAvatarConfig.getDefaultImageSet().contains(userProfileResp.getAvatar()) ? 1 : 2);   //不是默认头像，则已经上传了头像
                    }

                    Optional.ofNullable(membershipManager.getMembershipDetail(userProfileResp.getUid())).ifPresent(x -> {
                        x.setUid(null);
                        userProfileResp.setMembership(x);
                    });
                });
            }

            // List集合转换成Map集合
            Map<Long, UserProfileResp> map = list.stream().collect(Collectors.toMap(UserProfileResp::getUid, UserProfileResp -> UserProfileResp));
            return map;
        }
        return new HashMap<>(16);
    }

    @Override
    public ApiResponse<Map<String, String>> getUploadImageUrl(Long uid, UploadUrlReq uploadUrlReq) {
        String key = OssUtils.genObjectKey(uploadUrlReq.getFileExt(), ObjectStorePathEnum.DEFAULT);
        String url = OssUtils.ossGenerateUploadUrl(key, uploadUrlReq.getContentType());

        return ApiResponse.succ(ImmutableMap.of("key", key, "url", url));
    }

    @Override
    public ApiResponse<Map<String, String>> modifyAvatar(ModifyAvatarReq req) {
        String avatarToUpdate = CommonUtil.replaceCdnDomain(req.getUrl(), req.getKey());
        //获取当前头像
        UserProfileResp userProfile = userService.getUserProfile(req.getUid()).getData();
        String currentAvatar = userProfile.getAvatar();

        if (StringUtils.equals(currentAvatar, avatarToUpdate)) {
            LOGGER.error("Shall not update user avatar due to same url, uid {}, current [{}], new [{}]", req.getUid(), currentAvatar, req.getUrl());
            return ApiResponse.error(ErrorCode.UPDATE_AVATAR_FAILED);
        }

        userService.updateUserAvatar(req.getUid(), avatarToUpdate);

        return ApiResponse.succ(ImmutableMap.of("url", avatarToUpdate));
    }

    @Override
    public ApiResponse modifyNickName(ModifyNickNameReq req) {
        ALResponse response = userService.updateUserNickName(req.getUid(), req.getNickName());
        if (Objects.nonNull(response) && response.resultIsSuccess()) {
            return ApiResponse.wapRpcResult(response);
        } else {
            return ApiResponse.wapRpcResult(response, response.getMessage());
        }
    }

    @Override
    public ApiResponse<RecognitionResp> recognition(RecognitionReq req) {
        return ApiResponse.wapRpcResult(userService.recognition(req));
    }

    @Override
    public ApiResponse<?> getLivechatConfig() {
        return ApiResponse.wapRpcResult(livechatService.getConfig());
    }

    @Override
    public ApiResponse<List<UserAccountInfoResp>> batchQueryUserAccountInfo(UserAccountInfoReq request) {
        List<String> rawPhoneNumbers = request.getPhoneNumberList();
        if (CollectionUtils.isEmpty(rawPhoneNumbers)) {
            return ApiResponse.succ(Collections.emptyList());
        }

        // 查询ES
        List<String> phoneNumbers = rawPhoneNumbers.stream().map(CommonUtil::removeMobilePrefix).collect(Collectors.toList());
        ApiResponse<Map<String, UserAccountInfoResp>> apiResponse = setOpenedAccountTagByPhoneNumber(request.getUid(), phoneNumbers);
        Map<String, UserAccountInfoResp> hasBncAccountMap = apiResponse.getData();

        // 集合做顺序处理
        List<UserAccountInfoResp> resultList = rawPhoneNumbers.stream().map(rawPhoneNumber -> {
            String phoneNumber = CommonUtil.removeMobilePrefix(rawPhoneNumber);
            UserAccountInfoResp accountInfo = new UserAccountInfoResp();
            accountInfo.setPhoneNumber(rawPhoneNumber);
            if (hasBncAccountMap.containsKey(phoneNumber)) {
                // 防止JsonArray合并相同的对象，出现"$ref": "$.data[1]"
                UserAccountInfoResp accountResp = hasBncAccountMap.get(phoneNumber);
                accountInfo.setHasBncAccount(accountResp.getHasBncAccount());
                accountInfo.setRegistered(accountResp.getRegistered());
                accountInfo.setFriends(accountResp.getFriends());
            } else {
                // 兜底策略：返回未注册、未开户
                accountInfo.setHasBncAccount(false);
                accountInfo.setRegistered(false);
                accountInfo.setFriends(false);
            }
            return accountInfo;
        }).collect(Collectors.toList());

        return ApiResponse.succ(resultList);
    }

    @Override
    public ApiResponse<?> checkHalfLogin(String accessToken, String semiAccessToken) {
        return ApiResponse.wapRpcResult(appSessionServcie.checkHalfLogin(accessToken, semiAccessToken));
    }

    @Override
    public ApiResponse<List<UserSearchResp>> searchUser(Long uid, UserSearchReq req) {
        // 进行手机号清洗处理
        if (StringUtils.isNotBlank(req.getSearchContent())) {
            req.setSearchContent(ValidateUtil.removeMobilePrefixV2(req.getSearchContent()));
        }

        return ApiResponse.wapRpcResult(userService.searchUser(uid, req.getSearchContent()));
    }

    private String replaceCdnName(String url, String key) {
        if (StringUtils.isBlank(url) || StringUtils.isBlank(OssPropertiesConfig.getInstance().getCdnUrl()) || StringUtils.isBlank(key)) {
            return url;
        }

        String target = url.substring(0, url.indexOf(key));
        return url.replace(target, OssPropertiesConfig.getInstance().getCdnUrl());
    }

    /**
     * 判断手机号对应的用户是否已注册、开户
     *
     * @param phoneNumbers
     */
    private ApiResponse<Map<String, UserAccountInfoResp>> setOpenedAccountTagByPhoneNumber(Long uid, List<String> phoneNumbers) {
        Map<String, UserAccountInfoResp> rstMap = new HashMap<>(16);
        if (CollectionUtils.isEmpty(phoneNumbers)) {
            return ApiResponse.succ(rstMap);
        }
        for (String each : phoneNumbers) {
            SearchUserHit resp = esService.userDetail(each);

            UserAccountInfoResp accountResp = new UserAccountInfoResp();
            accountResp.setPhoneNumber(each);
            if (Objects.nonNull(resp)) {
                // ES有手机号记录，进一步判断是否开户
                if (Objects.equals((byte) 1, resp.getHasEcif())) {
                    // 用户已开户
                    accountResp.setHasBncAccount(true);
                } else {
                    // 用户未开户
                    accountResp.setHasBncAccount(false);
                }
                accountResp.setRegistered(true);

                // 有手机号记录的，判断是否为好友关系
                SearchFriendsHit friendHit = esService.friendsDetail(uid, resp.getUid());
                if (Objects.nonNull(friendHit) && Objects.equals((byte) 1, friendHit.getFriendStatus())) {
                    // 只要存在好友关系记录，并且状态是正常，就算是好友
                    accountResp.setFriends(true);
                } else {
                    accountResp.setFriends(false);
                }
                rstMap.put(each, accountResp);
            } else {
                // ES查询不到此手机号记录，置为未开户
                accountResp.setHasBncAccount(false);
                accountResp.setRegistered(false);
                accountResp.setFriends(false);
                rstMap.put(each, accountResp);
            }
        }
        return ApiResponse.succ(rstMap);
    }
}
