package com.bnc.livechat.server.manager;

import com.bnc.livechat.api.dto.*;
import com.bnc.neith.basic.response.dto.ApiResponse;

import java.util.List;
import java.util.Map;


/**
 * @author huangying1
 */
public interface FriendManager {
    /**
     * 新增联系人
     *
     * @param uid 当前操作人UID
     * @param req
     * @return
     */
    ApiResponse<Void> addFriend(Long uid, FriendReq req);

    /**
     * @param: req
     * @description: 获取联系人资料
     * @author: zouxy@akulaku.com
     * @date: 2021/7/20
     */
    ApiResponse<FriendProfileResp> getFriendProfile(FriendProfileReq req);

    /**
     * @param: req
     * @description: 获取联系人资料
     * @author: zouxy@akulaku.com
     * @date: 2021/8/11
     */
    ApiResponse<List<FriendProfileResp>> getFriendProfileInDialog(FriendsInDialogProfileReq req);

    /**
     * @description: 获取联系人封锁状态
     * @author: zouxy@akulaku.com
     * @date: 2021/7/20
     */
    ApiResponse<FriendBlockStatusResp> getFriendBlockStatus(FriendBlockReq req);

    /**
     * @description: 封锁联系人
     * @author: zouxy@akulaku.com
     * @date: 2021/7/20
     */
    ApiResponse<?> blockFriend(FriendBlockReq req);

    /**
     * @description: 解除封锁联系人
     * @author: zouxy@akulaku.com
     * @date: 2021/7/20
     */
    ApiResponse<?> unblockFriend(FriendBlockReq req);

    /**
     * 更新联系人
     * @param uid 当前操作人UID
     * @param req
     * @return
     */
    ApiResponse<Void> updateFriend(Long uid, FriendUpdateReq req);

    /**
     * @param: uid 用户id
     * @param: friendUid 好友id
     * @description: 获取好友详情
     * @author: zouxy@akulaku.com
     * @date: 2021/7/20
     */
    FriendDetailsResp getFriendDetails(Long uid, Long friendUid);

    /**
     * @param: uid 用户id
     * @param: friends 好友id
     * @description: 批量获取好友详情
     * @author: zouxy@akulaku.com
     * @date: 2022/1/24
     * @return
     */
    List<FriendDetailsResp> getFriendDetails(Long uid, List<Long> friends);

    /**
     * @param: uid 用户id
     * @param: friends 好友id
     * @description: 批量获取好友详情，Key值为好友的uid
     * @return
     */
    Map<Long, FriendDetailsResp> getFriendDetailMap(Long uid, List<Long> friends);

    ApiResponse<?> getFriendRelationTypes(FriendRelationTypeReq request);

    ApiResponse<?> relationCoupleExists(Long uid);
}
