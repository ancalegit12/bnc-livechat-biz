package com.bnc.livechat.server.manager.impl;

import com.akulaku.platform.components.base.util.domain.ALResponse;
import com.akulaku.platform.components.serviceframework.client.annotations.ALClient;
import com.bnc.benefits.api.dto.memberExtInfo.MemberSubTagResp;
import com.bnc.benefits.api.service.UserMemberExtInfoService;
import com.bnc.livechat.api.dto.MembershipDetail;
import com.bnc.livechat.server.config.MemberShipConfig;
import com.bnc.livechat.server.manager.MembershipManager;
import com.bnc.usercenter.api.dto.user.MemberRightsInfoResp;
import com.bnc.usercenter.api.service.UserService;
import com.google.common.collect.Lists;
import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.collections.ListUtils;
import org.apache.commons.collections.MapUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.*;
import java.util.stream.Collectors;

/**
 * @description: 调用会员权益相关接口
 * @author: zouxy@akulaku.com
 */
@Service
public class MembershipManagerImpl implements MembershipManager {

    @ALClient(timeout = 2000)
    private UserMemberExtInfoService userMemberExtInfoService;

    @Resource
    private MemberShipConfig memberShipConfig;

    @Value("${bnc.member.badge.show:true}")
    private Boolean showMemberBadge;


    private static final int BATCH_SIZE = 20;

    private static final org.slf4j.Logger LOGGER = org.slf4j.LoggerFactory.getLogger(MembershipManagerImpl.class);

    @Override
    public MembershipDetail getMembershipDetailV2(Long uid) {
        // IM相关图标下架，仅保留自身图标的查询，使用v2版本接口
        if (!showMemberBadge || null == uid) {
            return null;
        }

        MembershipDetail detail = new MembershipDetail();
        detail.setBadge("");
        detail.setMember(false);
        // 默认使用等级1的图标
        detail.setBadgeLevel(memberShipConfig.selectBadgeLevel(1));

        try {
            ALResponse<MemberSubTagResp> response = userMemberExtInfoService.queryMemberSubTagInfo(uid);
            if (Objects.nonNull(response) && response.resultIsSuccess() && Objects.nonNull(response.getData())) {
                MemberSubTagResp resp = response.getData();
                detail.setUid(uid);
                detail.setMember(resp.getMember());
                detail.setBadge(resp.getBadgeUrl());
                detail.setBadgeLevel(memberShipConfig.selectBadgeLevel(resp.getLevel()));
            }
        } catch (Throwable t) {
            LOGGER.error("Fail to get user membership details,uid {}", uid, t);
        }

        return detail;
    }

    @Override
    public MembershipDetail getMembershipDetail(Long uid) {
        // IM相关图标下架，因移动端不兼容memberShip null返回，默认使用空返回
        MembershipDetail detail = new MembershipDetail();
        detail.setBadge("");
        detail.setMember(false);
        // 默认使用空值返回
        detail.setBadgeLevel("");

        return detail;
    }

    @Override
    public List<MembershipDetail> getMembershipDetails(List<Long> uidList) {
        // IM相关图标下架，因移动端不兼容memberShip null返回，默认使用空返回
        if (!showMemberBadge || CollectionUtils.isEmpty(uidList)) {
            return Collections.emptyList();
        }

        List<List<Long>> group = Lists.partition(uidList, BATCH_SIZE);
        List<MembershipDetail> membershipDetails = new ArrayList<>(uidList.size());

        group.forEach(list -> {
            try {
                membershipDetails.addAll(list.stream().map(x -> {
                    MembershipDetail detail = new MembershipDetail();
                    detail.setUid(x);
                    detail.setMember(false);
                    detail.setBadge("");
                    // 默认使用空值返回
                    detail.setBadgeLevel("");
                    return detail;
                }).collect(Collectors.toList()));
            } catch (Throwable t) {
                LOGGER.error("Fail to get user membership details", t);
            }
        });
        return membershipDetails;
    }
}
