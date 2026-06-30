package com.bnc.livechat.server.controller;

/**
 * @program: livechat-biz
 * @description: 群组接口
 * @author: Huang Ying
 * @create: 2021-10-29 15:58
 **/

import com.bnc.livechat.api.dto.group.*;
import com.bnc.livechat.api.exception.ErrorCode;
import com.bnc.livechat.server.manager.GroupManager;
import com.bnc.neith.basic.request.dto.RequestWrap;
import com.bnc.neith.basic.response.dto.ApiResponse;
import io.swagger.annotations.Api;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;
import java.util.Objects;

/**
 * @author huangying1
 */
@RestController
public class GroupController {

    private static final Logger LOGGER = LoggerFactory.getLogger(GroupController.class);

    @Resource
    private GroupManager groupManager;

    @Value("${group.white.uid.switch:true}")
    private Boolean groupWhiteUidSwitch;

    /**
     * @description: 创建群组
     */
    @PostMapping(value = {"/private/group/add", "/private/half-login/group/add"})
    public ApiResponse<GroupAddResp> addGroup(@Validated @RequestBody GroupAddReq request) {
        Long uid = RequestWrap.getUid();
        LOGGER.info("uid {} create group {} start...", uid, request.getGroupName());
        ApiResponse<GroupAddResp> response = groupManager.addGroup(uid, request);
        LOGGER.info("uid {} create group {} complete", uid, request.getGroupName());
        return response;
    }

    /**
     * @description: 创建开放群组
     */
    @PostMapping(value = {"/private/public-group/add", "/private/half-login/public-group/add"})
    public ApiResponse<GroupAddResp> addPublicGroup(@Validated @RequestBody PublicGroupAddReq request) {
        Long uid = RequestWrap.getUid();
        LOGGER.info("uid {} create group {} start...", uid, request.getGroupName());
        ApiResponse<GroupAddResp> response = groupManager.addPublicGroup(uid, request);
        LOGGER.info("uid {} create group {} complete", uid, request.getGroupName());
        return response;
    }


    /**
     * @description: 群组简要信息查询
     */
    @PostMapping(value = {"/private/group/detail/simple", "/private/half-login/group/detail/simple"})
    public ApiResponse<GroupSimpleDetailResp> groupSimpleDetail(@Validated @RequestBody GroupDetailReq request) {
        Long uid = RequestWrap.getUid();
        request.setAppVersion(RequestWrap.getCommonReq().getAppVersion());
        request.setDeviceType(RequestWrap.getCommonReq().getDeviceType());
        LOGGER.info("uid {} group simple detail {} start...", uid, request.getGroupId());
        ApiResponse<GroupSimpleDetailResp> response = groupManager.groupSimpleDetail(uid, request);
        LOGGER.info("uid {} group simple detail {} complete", uid, request.getGroupId());
        return response;
    }

    /**
     * @description: 群组版本信息查询
     */
    @PostMapping(value = {"/private/group/version", "/private/half-login/group/version"})
    public ApiResponse<GroupVersionResp> groupVersion(@Validated @RequestBody GroupDetailReq request) {
        Long uid = RequestWrap.getUid();
        LOGGER.info("uid {} group version {} start...", uid, request.getGroupId());

        ApiResponse<GroupVersionResp> response = groupManager.groupVersion(uid, request);
        LOGGER.info("uid {} group version {} complete", uid, request.getGroupId());
        return response;
    }

    /**
     * @description: 群组详细信息查询
     */
    @PostMapping(value = {"/private/group/detail", "/private/half-login/group/detail"})
    @Deprecated
    public ApiResponse<GroupDetailResp> groupDetail(@Validated @RequestBody GroupDetailReq request) {
        Long uid = RequestWrap.getUid();
        LOGGER.info("uid {} group detail {} start...", uid, request.getGroupId());

        ApiResponse<GroupDetailResp> response = groupManager.groupDetail(uid, request);
        LOGGER.info("uid {} group detail {} complete", uid, request.getGroupId());
        return response;
    }

    /**
     * @description: : 分页获取群组成员信息
     */
    @PostMapping(value = {"/private/group/member/list","/private/half-login/group/member/list"})
    public ApiResponse<GroupMemberListResp> getGroupMembers(@Validated @RequestBody GroupMemberListReq request){
        Long uid = RequestWrap.getUid();
        request.setUid(uid);
        return groupManager.getGroupMembers(request);
    }

    /**
     * @description: 查询群组成员身份
     */
    @PostMapping(value = {"/private/group/member/roles","/private/half-login/group/member/roles"})
    public ApiResponse<GroupMemberRoleResp> getGroupMemberRole(@Validated @RequestBody GroupMemberRoleReq request){
        return groupManager.getGroupMemberRole(request);
    }

    /**
     * @description: 邀请好友进群
     */
    @PostMapping(value = {"/private/group/user/add", "/private/half-login/group/user/add"})
    public ApiResponse<Void> groupAddMembers(@Validated @RequestBody GroupModifyReq request) {
        Long uid = RequestWrap.getUid();
        LOGGER.info("uid {} group {} add members total {} start...", uid, request.getGroupId(), request.getPhoneList().size());

        ApiResponse<Void> response = groupManager.addMembers(uid, request);
        LOGGER.info("uid {} group {} add members total {} complete", uid, request.getGroupId(), request.getPhoneList().size());
        return response;
    }

    /**
     * @description: 加入开放群组
     */
    @PostMapping(value = {"/private/public-group/user/join", "/private/half-login/public-group/user/join"})
    public ApiResponse<Void> joinPublicGroup(@Validated @RequestBody PublicGroupJoinReq request) {
        Long uid = RequestWrap.getUid();
        request.setUid(uid);
        return groupManager.joinPublicGroup(request);
    }


    /**
     * @description: 群主踢人操作
     */
    @PostMapping(value = {"/private/group/user/remove", "/private/half-login/group/user/remove"})
    public ApiResponse<Void> groupRemoveMembers(@Validated @RequestBody GroupRemoveReq request) {
        Long uid = RequestWrap.getUid();
        LOGGER.info("uid {} group {} remove members total {} start...", uid, request.getGroupId(), request.getUidList().size());

        ApiResponse<Void> response = groupManager.removeMembers(uid, request);
        LOGGER.info("uid {} group {} remove members total {} complete", uid, request.getGroupId(), request.getUidList().size());
        return response;
    }

    /**
     * @description: 群成员退群操作
     */
    @PostMapping(value = {"/private/group/user/quit", "/private/half-login/group/user/quit"})
    public ApiResponse<Void> groupQuit(@Validated @RequestBody GroupDetailReq request) {
        Long uid = RequestWrap.getUid();
        LOGGER.info("uid {} group {} quit start...", uid, request.getGroupId());

        ApiResponse<Void> response = groupManager.groupQuit(uid, request);
        LOGGER.info("uid {} group {} quit complete", uid, request.getGroupId());
        return response;
    }

    /**
     * @description: 修改群名
     */
    @PostMapping(value = {"/private/group/modify", "/private/half-login/group/modify"})
    public ApiResponse<Void> groupQuit(@Validated @RequestBody GroupInfoModifyReq request) {
        Long uid = RequestWrap.getUid();
        LOGGER.info("uid {} modify group {} start...", uid, request.getGroupId());

        ApiResponse<Void> response = groupManager.groupInfoModify(uid, request);
        LOGGER.info("uid {} modify group {} complete", uid, request.getGroupId());
        return response;
    }

    /**
     * @description: 群成员详细信息
     */
    @PostMapping(value = {"/private/group/member/profile", "/private/half-login/group/member/profile"})
    public ApiResponse<GroupMemberProfile> getGroupMemberProfile(@RequestBody GroupMemberProfileReq request) {
        if (StringUtils.isBlank(request.getBncAccount()) && Objects.isNull(request.getToUserId())) {
            return ApiResponse.error(ErrorCode.FAILED_TO_FETCH_MEMBER_PROFILE);
        }

        return groupManager.getGroupMemberProfile(RequestWrap.getUid(), request);
    }

    /**
     * @description: 群成员手机号
     * 临时方案接口，限制每个uid请求的请求次数
     */
    @PostMapping(value = {"/private/group/member/phone", "/private/half-login/group/member/phone"})
    public ApiResponse<?> getGroupMemberPhoneNum(@RequestBody GroupMemberProfileReq request) {
        if (StringUtils.isBlank(request.getBncAccount())) {
            return ApiResponse.error(ErrorCode.UPDATE_APP_VERSION);
        }

        return groupManager.getGroupMemberPhoneNum(RequestWrap.getUid(), request);
    }

    /**
     * @description: 通过分享进群
     */
    @PostMapping(value = {"/private/group/share/add", "/private/half-login/group/share/add"})
    public ApiResponse<?> joinGroupByShareLink(@RequestBody GroupShareJoinReq request) {
        return groupManager.joinGroupByShareLink(RequestWrap.getUid(), request);
    }

    /**
     * @description: 用户开放群创建白名单
     */
    @PostMapping(value = "/private/half-login/group/white/uid")
    public ApiResponse<?> groupWhiteUid() {
        if (!groupWhiteUidSwitch) {
            // 如果关闭了白名单开关，所有的用户都显示创建入口
            return ApiResponse.succ();
        }

        ApiResponse<Boolean> isWhite = groupManager.checkUidWhite(RequestWrap.getUid(), (byte) 1);
        if (isWhite.isSuccess() && isWhite.getData()) {
            // 成功直接返回
            return ApiResponse.succ();
        }
        return ApiResponse.error("0");
    }

    /**
     * @description: 查询/搜索群聊
     */
    @PostMapping(value = "/private/half-login/group/search")
    public ApiResponse<List<GroupSearchResp>> groupSearch(@RequestBody GroupSearchReq request) {
        return groupManager.groupSearch(RequestWrap.getUid(), RequestWrap.getCommonReq().getLanguageId(), request);
    }

    /**
     * @description: 修改群分类
     */
    @PostMapping(value = "/private/half-login/group/topic/modify")
    public ApiResponse<?> modifyGroupTopic(@RequestBody GroupInfoModifyReq request) {
        return groupManager.modifyGroupTopic(RequestWrap.getUid(), request);
    }


    /**
     * @description: 修改群简介
     */
    @PostMapping(value = "/private/half-login/group/introduction/modify")
    public ApiResponse<?> modifyGroupIntroduction(@RequestBody GroupInfoModifyReq request) {
        return groupManager.modifyGroupIntroduction(RequestWrap.getUid(), request);
    }

}
