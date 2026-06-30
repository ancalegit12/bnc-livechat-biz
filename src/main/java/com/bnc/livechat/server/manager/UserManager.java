package com.bnc.livechat.server.manager;

import com.bnc.livechat.api.dto.*;
import com.bnc.livechat.server.dto.ModifyAvatarReq;
import com.bnc.livechat.server.dto.ModifyNickNameReq;
import com.bnc.livechat.server.dto.UploadUrlReq;
import com.bnc.neith.basic.response.dto.ApiResponse;
import org.springframework.web.bind.annotation.RequestBody;

import java.util.List;
import java.util.Map;

public interface UserManager {
    /**
     * @param: uid
     * @description: 获取用户个人资料(自己的)
     * @return: com.akulaku.platform.components.base.util.domain.ALResponse<com.bnc.api.dto.user.UserProfileResp>
     * @author: zouxy@akulaku.com
     * @date: 2021/7/19
     */
    ApiResponse<UserProfileResp> getUserProfile(Long uid);

    /**
     * @param: uid
     * @description: 获取一批用户信息
     */
    Map<Long, UserProfileResp> getUserProfiles(List<Long> uidList);

    /**
     * @description: 获取图片上传url
     * @author: zouxy@akulaku.com
     * @date: 2021/7/29
     */
    ApiResponse<Map<String, String>> getUploadImageUrl(Long uid, UploadUrlReq uploadUrlReq);

    /**
     * @description: 更新用户头像
     * @author: zouxy@akulaku.com
     * @date: 2021/7/19
     */
    ApiResponse<Map<String, String>> modifyAvatar(ModifyAvatarReq req);

    /**
     * @description: 更新用户昵称
     * @author: zouxy@akulaku.com
     * @date: 2021/7/19
     */
    ApiResponse modifyNickName(ModifyNickNameReq req);

    /**
     * @description: 查询账户信息
     * @author: zouxy@akulaku.com
     * @date: 2021/11/10
     */
    ApiResponse<RecognitionResp> recognition(RecognitionReq req);

    /**
     * @description: 获取Livechat配置
     * @author: zouxy@akulaku.com
     */
    ApiResponse<?> getLivechatConfig();

    /**
     * 根据手机号批量查询用户是否注册、开户
     *
     * @param request
     * @return
     */
    ApiResponse<List<UserAccountInfoResp>> batchQueryUserAccountInfo(@RequestBody UserAccountInfoReq request);

    /**
     * 半登录态检查
     *
     * @param accessToken
     * @param semiAccessToken
     * @return
     */
    ApiResponse<?> checkHalfLogin(String accessToken, String semiAccessToken);

    /**
     * @param: uid 当前操作人uid
     * @param: req 搜索内容
     * @description: 搜索联系人列表
     */
    ApiResponse<List<UserSearchResp>> searchUser(Long uid, UserSearchReq req);
}
