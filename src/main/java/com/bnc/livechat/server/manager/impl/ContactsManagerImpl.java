package com.bnc.livechat.server.manager.impl;

import com.akulaku.platform.components.base.util.domain.ALResponse;
import com.akulaku.platform.components.serviceframework.client.annotations.ALClient;
import com.bnc.livechat.api.dto.*;
import com.bnc.livechat.api.service.ContactsService;
import com.bnc.livechat.server.manager.ContactsManager;
import com.bnc.livechat.server.manager.MembershipManager;
import com.bnc.livechat.server.util.CommonUtil;
import com.bnc.neith.basic.page.BNCPageHelper;
import com.bnc.neith.basic.request.dto.RequestWrap;
import com.bnc.neith.basic.response.dto.ApiResponse;
import com.byb.api.constant.FieldConstants;
import com.byb.api.dto.user.UserExtResp;
import com.byb.api.service.user.UserService;
import com.google.common.collect.Maps;
import org.apache.commons.lang3.StringUtils;
import org.jetbrains.annotations.NotNull;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;

import javax.annotation.Resource;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * @author huangying1
 */
@Service
public class ContactsManagerImpl implements ContactsManager {

    private static final Logger LOGGER = LoggerFactory.getLogger(ContactsManagerImpl.class);

    @ALClient(timeout = FieldConstants.RPC_TIME_OUT)
    private UserService userService;

    @ALClient(timeout = FieldConstants.RPC_TIME_OUT)
    private com.bnc.usercenter.api.service.UserService userCenterService;

    @Resource
    private MembershipManager membershipManager;

    @ALClient(timeout = FieldConstants.RPC_TIME_OUT)
    private ContactsService contactsService;

    /**
     * 会员标识是否展现
     */
    @Value("${bnc.member.badge.show:true}")
    private Boolean isShowMemberBadge;

    @Override
    public ApiResponse<List<SearchContactsResp>> searchTransferContacts(SearchContactsReq request) {
        Byte accountType = request.getReceiverAccountType();
        String searchContent = request.getSearchContent();
        ContactsFuzzyQueryReq contactsFuzzyQueryReq = new ContactsFuzzyQueryReq();
        contactsFuzzyQueryReq.setUid(RequestWrap.getUid());
        if (StringUtils.isNotBlank(searchContent)) {
            contactsFuzzyQueryReq.setAccount(searchContent);
        }

        // 校验searchContent的长度，大于等于3位时，触发查询操作
        if (StringUtils.isNotBlank(searchContent) && searchContent.trim().length() < 3) {
            LOGGER.info("searchContent {} length not enough", searchContent.trim());
            return ApiResponse.succ(Collections.emptyList());
        }

        ALResponse<List<Contacts>> apiResponse = contactsService.searchContactsFuzzy(contactsFuzzyQueryReq);
        List<Contacts> contactsList = apiResponse.getData();
        if (CollectionUtils.isEmpty(contactsList)) {
            return ApiResponse.succ(Collections.emptyList());
        }

		// 提取uid进行会员信息查询
		Map<Long, MembershipDetail> memberRightMap = new HashMap<>();
		if(isShowMemberBadge) {
			List<Long> uidList = contactsList.stream().map(Contacts::getUid).collect(Collectors.toList());

			List<MembershipDetail> membershipDetails = membershipManager.getMembershipDetails(uidList);
			memberRightMap = membershipDetails.stream().collect(Collectors.toMap(MembershipDetail::getUid, Function.identity(), (key1, key2) -> key2));
		}
		final Map<Long, MembershipDetail> memberMap = new HashMap<>(memberRightMap);

		Map<Long, String> uidByNickNameMap = retrieveNickNameFromDb(contactsList);
		List<SearchContactsResp> recentContactsRespList = contactsList.stream()
				.filter(contacts -> accountType == null || accountType.equals(contacts.getAccountType()))
				.map(contacts -> {
					SearchContactsResp recentContactsResp = new SearchContactsResp();
					recentContactsResp.setReceiverAccount(contacts.getAccount());
					recentContactsResp.setReceiverAccountType(contacts.getAccountType());
					recentContactsResp.setReceiverAccountName(CommonUtil.maskAccountName(contacts.getName()));
					recentContactsResp.setReceiverNickName(Optional.ofNullable(contacts.getNickName()).orElse(uidByNickNameMap.getOrDefault(contacts.getUid(),null)));
					recentContactsResp.setReceiverNotes(contacts.getFriendNotes());
					recentContactsResp.setReceiverAvatar(contacts.getAvatar());
					recentContactsResp.setCountryCode(contacts.getCountryCode());
					recentContactsResp.setBncAccount(contacts.getBncAccount());
					if(isShowMemberBadge && null != memberMap) {
						MembershipDetail memberInfo = memberMap.get(contacts.getUid());
						if(null != memberInfo) {
							recentContactsResp.setMembership(memberInfo);
						}
					}
					return recentContactsResp;
				}).collect(Collectors.toList());

        return ApiResponse.succ(recentContactsRespList);
    }

    @Override
    public ApiResponse<List<SearchContactsResp>> searchContacts(SearchContactsReq request) {
        ContactsFuzzyQueryReq contactsFuzzyQueryReq = new ContactsFuzzyQueryReq();
        contactsFuzzyQueryReq.setUid(RequestWrap.getUid());

        String searchContent = request.getSearchContent();
        if (StringUtils.isNotBlank(searchContent)) {
            contactsFuzzyQueryReq.setAccount(searchContent);
        }

        // 校验searchContent的长度，大于等于3位时，触发查询操作
        if (StringUtils.isNotBlank(searchContent) && searchContent.trim().length() < 3) {
            LOGGER.info("searchContent {} length not enough", searchContent.trim());
            return ApiResponse.succ(Collections.emptyList());
        }

        ALResponse<List<Contacts>> apiResponse = contactsService.searchContactsV2(contactsFuzzyQueryReq);
        List<Contacts> contactsList = apiResponse.getData();
        if (CollectionUtils.isEmpty(contactsList)) {
            return ApiResponse.succ(Collections.emptyList());
        }

        // 提取uid进行会员信息查询
        Map<Long, MembershipDetail> memberRightMap = new HashMap<>();
        if (isShowMemberBadge) {
            List<Long> uidList = contactsList.stream().map(Contacts::getUid).collect(Collectors.toList());

            List<MembershipDetail> membershipDetails = membershipManager.getMembershipDetails(uidList);
            memberRightMap = membershipDetails.stream().collect(Collectors.toMap(MembershipDetail::getUid, Function.identity(), (key1, key2) -> key2));
        }
        final Map<Long, MembershipDetail> memberMap = new HashMap<>(memberRightMap);

        Map<Long, String> uidByNickNameMap = retrieveNickNameFromDb(contactsList);
        List<SearchContactsResp> recentContactsRespList = contactsList.stream()
                .map(contacts -> {
                    SearchContactsResp recentContactsResp = new SearchContactsResp();
                    recentContactsResp.setReceiverAccount(contacts.getAccount());
                    recentContactsResp.setReceiverAccountType(contacts.getAccountType());
                    recentContactsResp.setReceiverAccountName(CommonUtil.maskAccountName(contacts.getName()));
                    recentContactsResp.setReceiverNickName(Optional.ofNullable(contacts.getNickName()).orElse(uidByNickNameMap.getOrDefault(contacts.getUid(), null)));
                    recentContactsResp.setReceiverNotes(contacts.getFriendNotes());
                    recentContactsResp.setReceiverAvatar(contacts.getAvatar());
                    recentContactsResp.setCountryCode(contacts.getCountryCode());
                    recentContactsResp.setBncAccount(contacts.getBncAccount());
                    if (isShowMemberBadge && null != memberMap) {
                        MembershipDetail memberInfo = memberMap.get(contacts.getUid());
                        if (null != memberInfo) {
                            recentContactsResp.setMembership(memberInfo);
                        }
                    }
                    return recentContactsResp;
                }).collect(Collectors.toList());

        return ApiResponse.succ(recentContactsRespList);
    }

    @Override
    public ApiResponse<BNCPageHelper<SearchContactsResp>> searchContactPage(SearchContactsReq request) {
        BNCPageHelper<SearchContactsResp> respPageHelper = new BNCPageHelper<>();
        String searchContent = request.getSearchContent();
        // 校验searchContent的长度，大于等于3位时，触发查询操作
        if (StringUtils.isNotBlank(searchContent) && searchContent.trim().length() < 3) {
            LOGGER.info("searchContent {} length not enough", searchContent.trim());
            return ApiResponse.succ(respPageHelper);
        }

        ALResponse<BNCPageHelper<Contacts>> apiResponse = contactsService.searchContactsPageV2(RequestWrap.getUid(), request);
        BNCPageHelper<Contacts> contactHelper = apiResponse.getData();
        List<Contacts> contactsList = contactHelper.getList();
        if (CollectionUtils.isEmpty(contactsList)) {
            return ApiResponse.succ(respPageHelper);
        }

        // 提取uid进行会员信息查询
        Map<Long, MembershipDetail> memberRightMap = new HashMap<>();
        if (isShowMemberBadge) {
            List<Long> uidList = contactsList.stream().map(Contacts::getUid).collect(Collectors.toList());

            List<MembershipDetail> membershipDetails = membershipManager.getMembershipDetails(uidList);
            memberRightMap = membershipDetails.stream().collect(Collectors.toMap(MembershipDetail::getUid, Function.identity(), (key1, key2) -> key2));
        }
        final Map<Long, MembershipDetail> memberMap = new HashMap<>(memberRightMap);

        Map<Long, String> uidByNickNameMap = retrieveNickNameFromDb(contactsList);
        List<SearchContactsResp> recentContactsRespList = contactsList.stream()
                .map(contacts -> {
                    SearchContactsResp recentContactsResp = new SearchContactsResp();
                    recentContactsResp.setReceiverAccount(contacts.getAccount());
                    recentContactsResp.setReceiverAccountType(contacts.getAccountType());
                    recentContactsResp.setReceiverAccountName(CommonUtil.maskAccountName(contacts.getName()));
                    recentContactsResp.setReceiverNickName(Optional.ofNullable(contacts.getNickName()).orElse(uidByNickNameMap.getOrDefault(contacts.getUid(), null)));
                    recentContactsResp.setReceiverNotes(contacts.getFriendNotes());
                    recentContactsResp.setReceiverAvatar(contacts.getAvatar());
                    recentContactsResp.setCountryCode(contacts.getCountryCode());
                    recentContactsResp.setBncAccount(contacts.getBncAccount());
                    if (isShowMemberBadge && null != memberMap) {
                        MembershipDetail memberInfo = memberMap.get(contacts.getUid());
                        if (null != memberInfo) {
                            recentContactsResp.setMembership(memberInfo);
                        }
                    }
                    return recentContactsResp;
                }).collect(Collectors.toList());

        BeanUtils.copyProperties(contactHelper, respPageHelper);
        respPageHelper.setList(recentContactsRespList);
        return ApiResponse.succ(respPageHelper);
    }

    @NotNull
    private Map<Long, String> retrieveNickNameFromDb(List<Contacts> contactsList) {
        List<Long> needSearchNickNameList = contactsList.stream()
                .filter(c -> Objects.nonNull(c) && StringUtils.isEmpty(c.getNickName()) && Objects.nonNull(c.getUid()))
                .map(Contacts::getUid).filter(Objects::nonNull)
                .collect(Collectors.toList());
        if (CollectionUtils.isEmpty(needSearchNickNameList)) {
            return Maps.newHashMap();
        }
        ALResponse<List<UserExtResp>> userExtRes = userService.listUserExt(needSearchNickNameList);
        if (Objects.isNull(userExtRes) || !userExtRes.resultIsSuccess() || CollectionUtils.isEmpty(userExtRes.getData())) {
            return Maps.newHashMap();
        }
        return userExtRes.getData().stream()
                .filter(v -> Objects.nonNull(v) && Objects.nonNull(v.getUid()))
                .collect(Collectors.toMap(UserExtResp::getUid, UserExtResp::getNickName, (pre, end) -> pre));
    }
}
