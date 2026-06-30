package com.bnc.livechat.server.manager.impl;

import com.bnc.livechat.api.dto.MembershipDetail;
import com.bnc.livechat.api.dto.UserProfileResp;
import com.bnc.livechat.api.dto.group.*;
import com.bnc.livechat.api.exception.ErrorCode;
import com.bnc.livechat.api.service.FriendService;
import com.bnc.livechat.api.service.GroupService;
import com.bnc.livechat.api.service.ImService;
import com.bnc.livechat.api.service.ImUserService;
import com.bnc.livechat.server.manager.GroupManager;
import com.bnc.livechat.server.manager.MembershipManager;
import com.bnc.livechat.server.util.ValidateUtil;
import com.bnc.neith.basic.response.dto.ApiResponse;
import com.byb.api.constant.FieldConstants;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.akulaku.platform.components.base.util.domain.ALResponse;
import com.akulaku.platform.components.serviceframework.client.annotations.ALClient;

import javax.annotation.Resource;
import java.util.*;
import java.util.stream.Collectors;

/**
 * @author huangying1
 */
@Service
public class GroupManagerImpl implements GroupManager {

    private static final Logger LOGGER = LoggerFactory.getLogger(GroupManagerImpl.class);

    @ALClient(timeout = FieldConstants.RPC_TIME_OUT)
    private FriendService friendService;

    @ALClient(timeout = FieldConstants.RPC_TIME_OUT)
    private GroupService groupService;

    @ALClient(timeout = FieldConstants.RPC_TIME_OUT)
    private ImUserService userService;

    @ALClient(timeout = FieldConstants.RPC_TIME_OUT)
    private ImService imService;

    @Resource
    private MembershipManager membershipManager;

    @Value("${user.profile.avatar:null}")
    private String userDefaultAvatar;

    @Override
    public ApiResponse<GroupAddResp> addGroup(Long uid, GroupAddReq req) {
        if (!ValidateUtil.checkGroupName(req.getGroupName())) {
            return ApiResponse.error(ErrorCode.GROUP_NAME_LENGTH_EXCEED);
        }

        return ApiResponse.wapRpcResult(groupService.addGroup(uid, req));
    }

    @Override
    public ApiResponse<GroupAddResp> addPublicGroup(Long uid, PublicGroupAddReq req) {
        return ApiResponse.wapRpcResult(groupService.addPublicGroup(uid, req));
    }


    @Override
    public ApiResponse<GroupSimpleDetailResp> groupSimpleDetail(Long uid, GroupDetailReq req) {
        return ApiResponse.wapRpcResult(groupService.groupSimpleDetail(uid, req));
    }

    @Override
    @Deprecated
    public ApiResponse<GroupDetailResp> groupDetail(Long uid, GroupDetailReq req) {
        ALResponse<GroupDetailResp> groupDetailResp = groupService.groupDetail(uid, req);
        Optional.ofNullable(groupDetailResp.getData()).ifPresent(x -> fillUpMembershipDetails(x.getMembers()));
        return ApiResponse.wapRpcResult(groupDetailResp);
    }

    @Override
    public ApiResponse<GroupVersionResp> groupVersion(Long uid, GroupDetailReq req) {
        return ApiResponse.wapRpcResult(groupService.groupVersion(uid, req));
    }

    @Override
    public ApiResponse<GroupMemberListResp> getGroupMembers(GroupMemberListReq request) {
        ALResponse<GroupMemberListResp> members = groupService.getGroupMembers(request);
        Optional.ofNullable(members.getData()).ifPresent(x->fillUpMembershipDetails(x.getList()));
        return ApiResponse.wapRpcResult(members);
    }

    @Override
    public ApiResponse<GroupMemberRoleResp> getGroupMemberRole(GroupMemberRoleReq request) {
        return ApiResponse.wapRpcResult(groupService.getGroupMemberRole(request));
    }

    @Override
    public ApiResponse<Void> addMembers(Long uid, GroupModifyReq req) {
        return ApiResponse.wapRpcResult(groupService.addMembers(uid, req));
    }

    @Override
    public ApiResponse<Boolean> checkUidWhite(Long uid, byte bizType) {
        return ApiResponse.wapRpcResult(groupService.checkUidWhite(uid, bizType));
    }

    @Override
    public ApiResponse<Void> joinPublicGroup(PublicGroupJoinReq request) {
        return ApiResponse.wapRpcResult(groupService.joinPublicGroup(request));
    }

    @Override
    public ApiResponse<Void> removeMembers(Long uid, GroupRemoveReq req) {
        return ApiResponse.wapRpcResult(groupService.removeMembers(uid, req));
    }

    @Override
    public ApiResponse<Void> groupQuit(Long uid, GroupDetailReq req) {
        return ApiResponse.wapRpcResult(groupService.groupQuit(uid, req));
    }

    @Override
    public ApiResponse<Void> groupInfoModify(Long uid, GroupInfoModifyReq req) {
        if (!ValidateUtil.checkGroupName(req.getGroupName())) {
            return ApiResponse.error(ErrorCode.GROUP_NAME_LENGTH_EXCEED);
        }

        return ApiResponse.wapRpcResult(groupService.groupModify(uid, req));
    }

    @Override
    public ApiResponse<GroupMemberProfile> getGroupMemberProfile(Long uid, GroupMemberProfileReq request) {
        ALResponse<GroupMemberProfile> groupMemberProfile = groupService.getGroupMemberProfile(uid, request);
        // 补充会员标识信息
        if (groupMemberProfile.resultIsSuccess() && null != groupMemberProfile.getData()) {
            GroupMemberProfile profile = groupMemberProfile.getData();
            MembershipDetail membershipDetail = membershipManager.getMembershipDetail(profile.getUid());
            if (null != membershipDetail) {
                groupMemberProfile.getData().setMembership(membershipDetail);
            }
        }
        return ApiResponse.wapRpcResult(groupMemberProfile);
    }

    @Override
    public ApiResponse<?> getGroupMemberPhoneNum(Long uid, GroupMemberProfileReq request) {
        return ApiResponse.wapRpcResult(groupService.getGroupMemberPhoneNum(uid, request));
    }

    @Override
    public ApiResponse<?> joinGroupByShareLink(Long uid, GroupShareJoinReq request) {
        ALResponse<UserProfileResp> userToAdd = userService.getUserProfile(uid);

        if (!userToAdd.resultIsSuccess() || Objects.isNull(userToAdd.getData())) {
            return ApiResponse.error(ErrorCode.GROUP_SHARE_EXPIRED);
        }
        GroupModifyReq req = new GroupModifyReq();
        req.setGroupId(request.getGroupId());

        GroupMemberInfo groupMemberInfo = new GroupMemberInfo();
        groupMemberInfo.setName(userToAdd.getData().getNickName());
        groupMemberInfo.setPhoneNumber(userToAdd.getData().getPhoneNumber());
        req.setPhoneList(Collections.singletonList(groupMemberInfo));

        ApiResponse<Void> joinGroupResponse = addMembers(request.getShareUid(), req);

        if (joinGroupResponse.isSuccess()) {
            Map<String, String> result = new HashMap<>(1);
            result.put("groupId", req.getGroupId());
            return ApiResponse.succ(result);
        } else {
            LOGGER.error("Join group by share link failed req {} response {}", request, joinGroupResponse.getErrCode());
            return ApiResponse.error(ErrorCode.GROUP_SHARE_EXPIRED);
        }
    }

    @Override
    public ApiResponse<List<GroupSearchResp>> groupSearch(Long id, String language, GroupSearchReq request) {
        return ApiResponse.wapRpcResult(groupService.groupSearch(id, language, request));
    }

    @Override
    public ApiResponse<?> modifyGroupTopic(Long uid, GroupInfoModifyReq request) {
        request.setUid(uid);
        return ApiResponse.wapRpcResult(groupService.modifyGroupTopic(request));
    }

    @Override
    public ApiResponse<?> modifyGroupIntroduction(Long uid, GroupInfoModifyReq request) {
        if (!ValidateUtil.checkGroupIntroduction(request.getGroupIntroduction())) {
            return ApiResponse.error(ErrorCode.FAILED_TO_MODIFY_GROUP_INFO);
        }

        request.setUid(uid);
        return ApiResponse.wapRpcResult(groupService.modifyGroupIntroduction(request));
    }

    private void fillUpMembershipDetails(List<GroupMemberProfile> groupMembers) {
        // 补充会员标识信息
        List<Long> memberUidList = groupMembers.stream().map(GroupMemberProfile::getUid).collect(Collectors.toList());
        List<MembershipDetail> membershipDetails = membershipManager.getMembershipDetails(memberUidList);

        membershipDetails.forEach(membershipDetail -> {
            if (Objects.nonNull(membershipDetail)) {
                groupMembers.stream().filter(x -> Objects.equals(x.getUid(), membershipDetail.getUid())).findFirst().ifPresent(x -> {
                    membershipDetail.setUid(null);
                    x.setMembership(membershipDetail);
                });
            }
        });
    }

}
