package com.bnc.livechat.server.manager;


import com.bnc.livechat.api.dto.MembershipDetail;

import java.util.List;

public interface MembershipManager {

    /**
     * 仅供当前用户使用
     * @param uid
     * @return
     */
    MembershipDetail getMembershipDetailV2(Long uid);

    /**
     * 下架IM相关的图标
     * @param uid
     * @return
     */
    @Deprecated
    MembershipDetail getMembershipDetail(Long uid);

    /**
     * 下架IM相关的图标
     * @param uid
     * @return
     */
    @Deprecated
    List<MembershipDetail> getMembershipDetails(List<Long> uid);
}
