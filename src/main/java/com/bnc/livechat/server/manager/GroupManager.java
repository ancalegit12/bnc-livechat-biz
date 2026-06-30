package com.bnc.livechat.server.manager;

import com.bnc.livechat.api.dto.group.*;
import com.bnc.neith.basic.response.dto.ApiResponse;

import java.util.List;


/**
 * @author huangying1
 */
public interface GroupManager {
    /**
     * 新增群组
     *
     * @param uid 当前操作人UID
     * @param req 群组信息
     * @return
     */
    ApiResponse<GroupAddResp> addGroup(Long uid, GroupAddReq req);

    /**
     * @description: 创建开放群组
     * @return: com.bnc.neith.basic.response.dto.ApiResponse<com.bnc.livechat.api.dto.group.GroupAddResp>
     * @author: zouxy@akulaku.com
     * @date: 2022/5/18
     */
    ApiResponse<GroupAddResp> addPublicGroup(Long uid, PublicGroupAddReq request);

    /**
     * 群组简单信息查询
     *
     * @param uid 当前操作人UID
     * @param req 群组信息
     * @return
     */
    ApiResponse<GroupSimpleDetailResp> groupSimpleDetail(Long uid, GroupDetailReq req);

    /**
     * 群组版本信息查询
     *
     * @param uid 当前操作人UID
     * @param req 群组信息
     * @return
     */
    ApiResponse<GroupVersionResp> groupVersion(Long uid, GroupDetailReq req);

    /**
     * 群组详细信息查询
     *
     * @param uid 当前操作人UID
     * @param req 群组信息
     * @return
     */
    @Deprecated
    ApiResponse<GroupDetailResp> groupDetail(Long uid, GroupDetailReq req);


    /**
     * @description: : 分页获取群组成员信息
     * @author: zouxy@akulaku.com
     * @date: 2022/6/6
     */
    ApiResponse<GroupMemberListResp> getGroupMembers(GroupMemberListReq request);

    /**
     * @description: : 查询群组成员身份
     * @author: zouxy@akulaku.com
     * @date: 2022/6/6
     */
    ApiResponse<GroupMemberRoleResp> getGroupMemberRole(GroupMemberRoleReq request);

    /**
     * 新增群组成员
     *
     * @param uid 当前操作人UID
     * @param req 群组信息
     * @return
     */
    ApiResponse<Void> addMembers(Long uid, GroupModifyReq req);

    /**
     * 加入开放群
     */
    ApiResponse<Void> joinPublicGroup(PublicGroupJoinReq request);

    /**
     * 群主踢人
     *
     * @param uid 当前操作人UID
     * @param req 群组信息
     * @return
     */
    ApiResponse<Void> removeMembers(Long uid, GroupRemoveReq req);

    /**
     * 退群操作
     *
     * @param uid 当前操作人UID
     * @param req 群组信息
     * @return
     */
    ApiResponse<Void> groupQuit(Long uid, GroupDetailReq req);

    /**
     * 修改群名
     *
     * @param uid 当前操作人UID
     * @param req 群组信息
     * @return
     */
    ApiResponse<Void> groupInfoModify(Long uid, GroupInfoModifyReq req);

    ApiResponse<Boolean> checkUidWhite(Long uid, byte bizType);

    /**
     * @description: 群成员信息
     */
    ApiResponse<GroupMemberProfile> getGroupMemberProfile(Long uid, GroupMemberProfileReq request);

    /**
     * @description: 群成员手机号
     * 临时方案接口，限制每个uid请求的请求次数
     */
    ApiResponse<?> getGroupMemberPhoneNum(Long uid, GroupMemberProfileReq request);

    /**
     * @description: 通过分享进群
     */
    ApiResponse<?> joinGroupByShareLink(Long uid, GroupShareJoinReq request);

    /**
     * 群信息查询接口
     */
    ApiResponse<List<GroupSearchResp>> groupSearch(Long id, String language, GroupSearchReq request);

    ApiResponse<?> modifyGroupTopic(Long uid, GroupInfoModifyReq request);

    ApiResponse<?> modifyGroupIntroduction(Long uid, GroupInfoModifyReq request);
}
