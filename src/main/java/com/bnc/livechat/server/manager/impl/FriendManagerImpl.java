package com.bnc.livechat.server.manager.impl;

import com.akulaku.platform.components.base.util.domain.ALResponse;
import com.akulaku.platform.components.serviceframework.client.annotations.ALClient;
import com.bnc.es.api.search.*;
import com.bnc.es.api.service.es.EsService;
import com.bnc.livechat.api.dto.*;
import com.bnc.livechat.api.eum.FriendBlockStatusEnum;
import com.bnc.livechat.api.eum.LanguageIdEnum;
import com.bnc.livechat.api.exception.ErrorCode;
import com.bnc.livechat.api.service.FriendService;
import com.bnc.livechat.api.service.ImService;
import com.bnc.livechat.api.service.ImUserService;
import com.bnc.livechat.server.manager.FriendManager;
import com.bnc.livechat.server.manager.MembershipManager;
import com.bnc.livechat.server.util.CommonUtil;
import com.bnc.livechat.server.util.PollerUtils;
import com.bnc.neith.basic.request.dto.RequestWrap;
import com.bnc.neith.basic.response.dto.ApiResponse;
import com.byb.api.constant.FieldConstants;
import com.google.common.base.Preconditions;
import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

import static com.bnc.livechat.api.constant.FieldConstants.*;

/**
 * @author huangying1
 */
@Service
public class FriendManagerImpl implements FriendManager {

    private static final org.slf4j.Logger LOGGER = org.slf4j.LoggerFactory.getLogger(FriendManagerImpl.class);

    @ALClient(timeout = FieldConstants.RPC_TIME_OUT)
    private FriendService friendService;

    @ALClient(timeout = FieldConstants.RPC_TIME_OUT)
    private ImUserService userService;

    @ALClient(timeout = FieldConstants.RPC_TIME_OUT)
    private ImService imService;

    @ALClient(timeout = FieldConstants.RPC_TIME_OUT)
    private EsService esService;

    @Resource
    private MembershipManager membershipManager;

    @Value("${user.profile.avatar:null}")
    private String userDefaultAvatar;

    @Override
    public ApiResponse<Void> addFriend(Long uid, FriendReq req) {
        ALResponse<Void> response = friendService.addFriend(uid, req);

        //延时1s
        if (response.resultIsSuccess()) {
            try {
                TimeUnit.SECONDS.sleep(1);
            } catch (InterruptedException ignored) {
            }
        }

        return ApiResponse.wapRpcResult(response);
    }

    @Override
    public ApiResponse<FriendProfileResp> getFriendProfile(FriendProfileReq req) {
        ALResponse<UserProfileResp> friendProfile;
        if (StringUtils.isNotBlank(req.getPhoneNumber())) {
            friendProfile = userService.getUserProfile(req.getPhoneNumber());
        } else if (StringUtils.isNotBlank(req.getBncAccount())) {
            friendProfile = userService.getUserProfileByAccount(req.getBncAccount());
        } else {
            // 可以跟手机号方法复用，后续就只保留这一个查询方法
            friendProfile = userService.getUserProfile(req.getSearchContent());
        }

        if (Objects.isNull(friendProfile.getData())) {
            return ApiResponse.error(ErrorCode.FRIENDS_NOT_EXISTS);
        }

        Long friendUid = friendProfile.getData().getUid();

        //是否添加联系人,备注,封锁状态
        FriendDetailsResp friendDetails = this.getFriendDetails(req.getUid(), friendUid);
        FriendDetailsResp reversedFriendDetails = this.getFriendDetails(friendUid, req.getUid());

        return aggregateFriendProfile(friendProfile.getData(), friendDetails, reversedFriendDetails);
    }


    @Override
    public ApiResponse<List<FriendProfileResp>> getFriendProfileInDialog(FriendsInDialogProfileReq req) {
        ALResponse<List<FriendProfileResp>> response = friendService.getFriendProfileInDialog(req);

        if (Objects.nonNull(response) && response.resultIsSuccess()) {
            setupMembership(response.getData());
        }

        return ApiResponse.wapRpcResult(response);
    }

    @Override
    public ApiResponse<FriendBlockStatusResp> getFriendBlockStatus(FriendBlockReq req) {
        FriendBlockStatusResp resp = new FriendBlockStatusResp();
        resp.setBlockStatus(CommonUtil.getBlockStatus(this.getFriendDetails(req.getUid(), req.getFriendUid()),
                this.getFriendDetails(req.getFriendUid(), req.getUid())).getValue());
        return ApiResponse.succ(resp);
    }


    @Override
    public ApiResponse<?> blockFriend(FriendBlockReq req) {
        String languageId = RequestWrap.getCommonReq().getLanguageId();
        ALResponse<Boolean> blockResult = friendService.blockFriend(req.getUid(), req.getFriendUid());

        if (blockResult.resultIsSuccess() && blockResult.getData()) {
            imService.sendMessageAfterBlockingFriend(req.getFriendUid(), req.getUid(),
                    StringUtils.isNotBlank(languageId) ? languageId : LanguageIdEnum.IN.toValue());

            delayAfterBlockingFriend(req.getUid(), req.getFriendUid(), false);

            return ApiResponse.succ();
        }

        return ApiResponse.error(ErrorCode.BLOCK_FAILED);
    }


    @Override
    public ApiResponse<?> unblockFriend(FriendBlockReq req) {
        String languageId = RequestWrap.getCommonReq().getLanguageId();
        ALResponse<Boolean> unBlockResult = friendService.unblockFriend(req.getUid(), req.getFriendUid());

        if (unBlockResult.resultIsSuccess() && unBlockResult.getData()) {
            imService.sendMessageAfterUnblockFriend(req.getFriendUid(), req.getUid(),
                    StringUtils.isNotBlank(languageId) ? languageId : LanguageIdEnum.IN.toValue());

            delayAfterBlockingFriend(req.getUid(), req.getFriendUid(), true);

            return ApiResponse.succ();
        }

        return ApiResponse.error(ErrorCode.UNBLOCK_FAILED);
    }

    @Override
    public ApiResponse<Void> updateFriend(Long uid, FriendUpdateReq req) {
        return ApiResponse.wapRpcResult(friendService.updateFriend(uid, req));
    }

    @Override
    public FriendDetailsResp getFriendDetails(Long uid, Long friendUid) {
        Preconditions.checkArgument(uid != null && friendUid != null);
        SearchFriendsHit result = esService.friendsDetail(uid, friendUid);
        if (Objects.isNull(result)) {
            return null;
        }

        FriendDetailsResp friendDetailsResp = new FriendDetailsResp();
        friendDetailsResp.setUid(result.getOppositeUid());
        friendDetailsResp.setBlockStatus((byte) (result.getFriendStatus() ^ 1));
        friendDetailsResp.setRemark(result.getOppositeNameNotes());
        friendDetailsResp.setAvatar(result.getOppositeAvatar());
        friendDetailsResp.setPhoneNumber(result.getOppositePhone());
        friendDetailsResp.setRelationshipType(result.getRelationshipType());

        return friendDetailsResp;
    }

    @Override
    public List<FriendDetailsResp> getFriendDetails(Long uid, List<Long> friends) {
        Preconditions.checkArgument(uid != null && CollectionUtils.isNotEmpty(friends));
        MultiFriendDetailsReq req = new MultiFriendDetailsReq();
        req.setUid(uid);
        req.setOppositeUidList(friends);
        SearchRsp<SearchFriendsHit> response = esService.friendsDetails(req);

        if (Objects.isNull(response) || CollectionUtils.isEmpty(response.getHits())) {
            return Collections.emptyList();
        }

        return response.getHits().stream().map(e -> {
            FriendDetailsResp friendDetailsResp = new FriendDetailsResp();
            friendDetailsResp.setUid(e.getOppositeUid());
            friendDetailsResp.setBlockStatus((byte) (e.getFriendStatus() ^ 1));
            friendDetailsResp.setRemark(e.getOppositeNameNotes());
            friendDetailsResp.setAvatar(e.getOppositeAvatar());
            friendDetailsResp.setPhoneNumber(e.getOppositePhone());
            friendDetailsResp.setRelationshipType(e.getRelationshipType());
            return friendDetailsResp;
        }).collect(Collectors.toList());
    }

    @Override
    public Map<Long, FriendDetailsResp> getFriendDetailMap(Long uid, List<Long> friends) {
        Preconditions.checkArgument(uid != null && CollectionUtils.isNotEmpty(friends));
        MultiFriendDetailsReq req = new MultiFriendDetailsReq();
        req.setUid(uid);
        req.setOppositeUidList(friends);
        SearchRsp<SearchFriendsHit> response = esService.friendsDetails(req);

        if (Objects.isNull(response) || CollectionUtils.isEmpty(response.getHits())) {
            return Collections.emptyMap();
        }

        return response.getHits().stream().map(e -> {
            FriendDetailsResp friendDetailsResp = new FriendDetailsResp();
            friendDetailsResp.setUid(e.getOppositeUid());
            friendDetailsResp.setBlockStatus((byte) (e.getFriendStatus() ^ 1));
            friendDetailsResp.setRemark(e.getOppositeNameNotes());
            friendDetailsResp.setAvatar(e.getOppositeAvatar());
            friendDetailsResp.setPhoneNumber(e.getOppositePhone());
            friendDetailsResp.setRelationshipType(e.getRelationshipType());
            return friendDetailsResp;
        }).collect(Collectors.toMap(FriendDetailsResp::getUid, FriendDetailsResp -> FriendDetailsResp));
    }


    @Override
    public ApiResponse<?> getFriendRelationTypes(FriendRelationTypeReq request) {
        return ApiResponse.succ(friendService.getAllFriendRelationTypes(request).getData());
    }

    @Override
    public ApiResponse<?> relationCoupleExists(Long uid) {
        return ApiResponse.succ(esService.existLovers(uid));
    }


    private ApiResponse<FriendProfileResp> aggregateFriendProfile(UserProfileResp userProfile,
                                                                  FriendDetailsResp friendDetails,
                                                                  FriendDetailsResp reversedFriendDetails) {
        FriendProfileResp friendProfileResp = new FriendProfileResp();
        friendProfileResp.setFriendUid(userProfile.getUid());
        friendProfileResp.setTimAccount(userProfile.getTimAccount());
        friendProfileResp.setPhoneNumber(userProfile.getPhoneNumber());
        friendProfileResp.setMaskPhoneNumber(Optional.ofNullable(friendProfileResp.getPhoneNumber()).orElse(StringUtils.EMPTY).replaceAll(MASK_PHONE_REGEX, "$1****$2"));
        friendProfileResp.setCountryCode(DEFAULT_COUNTRY_CODE);
        friendProfileResp.setNickName(userProfile.getNickName());
        friendProfileResp.setBncAccount(userProfile.getBncAccount());
        friendProfileResp.setName(CommonUtil.maskAccountName(userProfile.getName()));
        friendProfileResp.setMaskedAccountName(CommonUtil.maskAccountName(userProfile.getName()));
        friendProfileResp.setAvatar(userProfile.getAvatar());
        friendProfileResp.setAddedFriend(Objects.nonNull(friendDetails));
        friendProfileResp.setBlockStatus(CommonUtil.getBlockStatus(friendDetails, reversedFriendDetails).getValue());
        friendProfileResp.setBncUser(userProfile.getHasEcif());
        friendProfileResp.setRemark(Optional.ofNullable(friendDetails).map(FriendDetailsResp::getRemark).filter(StringUtils::isNotBlank).orElse(null));

        Optional.ofNullable(membershipManager.getMembershipDetail(userProfile.getUid()))
                .ifPresent(friendProfileResp::setMembership);

        return ApiResponse.succ(friendProfileResp);
    }

    /**
     * blocking with timeout until es index refreshed
     */
    private void delayAfterBlockingFriend(Long uid, Long friendUid, boolean isUnblock) {
        try {
            PollerUtils.poll(2000, 500, () -> friendsIndexUpdated(this.getFriendDetails(uid, friendUid), isUnblock));
        } catch (Throwable t) {
            LOGGER.error("Errors occurred,delay After Blocking Friend,from {} to {}", uid, friendUid, t);
        }
    }

    private boolean friendsIndexUpdated(FriendDetailsResp friendDetails, boolean unblock) {
        return unblock ? FriendBlockStatusEnum.UNBLOCK.equals(CommonUtil.getBlockStatus(friendDetails, null)) :
                FriendBlockStatusEnum.BLOCKING.equals(CommonUtil.getBlockStatus(friendDetails, null));
    }

    private void setupMembership(List<FriendProfileResp> data) {
        List<Long> uidList = data.stream().map(FriendProfileResp::getFriendUid).collect(Collectors.toList());

        List<MembershipDetail> membershipDetails = membershipManager.getMembershipDetails(uidList);

        if (CollectionUtils.isEmpty(membershipDetails)) {
            return;
        }

        membershipDetails.forEach(membershipDetail -> {
            if (Objects.nonNull(membershipDetail)) {
                data.stream().filter(x -> Objects.equals(x.getFriendUid(), membershipDetail.getUid()))
                        .findFirst().ifPresent(x -> {
                    membershipDetail.setUid(null);
                    x.setMembership(membershipDetail);
                });
            }
        });
    }

}
