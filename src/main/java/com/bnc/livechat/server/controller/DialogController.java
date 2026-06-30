package com.bnc.livechat.server.controller;

import com.bnc.livechat.api.dto.client.DialogReq;
import com.bnc.livechat.api.dto.message.MessageRequest;
import com.bnc.livechat.server.dto.msg.MessageQueryReq;
import com.bnc.livechat.server.dto.msg.RedPacketMsgQueryResp;
import com.bnc.livechat.server.dto.msg.SplitBillMsgQueryResp;
import com.bnc.livechat.server.dto.msg.TransferMsgQueryResp;
import com.bnc.livechat.server.manager.LivechatManager;
import com.bnc.neith.basic.page.BNCPageHelper;
import com.bnc.neith.basic.request.dto.RequestWrap;
import com.bnc.neith.basic.response.dto.ApiResponse;
import com.bnc.neith.message.enums.LanguageEnum;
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


/**
 * @author huangying1
 */
@RestController
public class DialogController {

    private static final Logger LOG = LoggerFactory.getLogger(DialogController.class);

    @Resource
    private LivechatManager livechatManager;

    /**
     * 灰度开关，默认是关闭的
     */
    @Value("${dialog.gray.switch:false}")
    private boolean dialogSwitch;

    /**
     * 白名单列表，在apollo中配置
     */
    @Value("${dialog.gray.whiteList:-1}")
    private List<Long> dialogWhiteList;

    /**
     * 数据全部同步完成之后再开启百分比灰度，默认值为-1
     */
    @Value("${dialog.gray.percent:-1}")
    private Integer dialogUidPercent;

    /**
     * @description: 加载聊天窗
     * @author: zouxy@akulaku.com
     */
    @PostMapping(value = {"/private/dialog/window", "/private/half-login/dialog/window"})
    public ApiResponse<?> getDialogWindow(@Validated @RequestBody DialogReq req) {
        req.setUid(RequestWrap.getUid());
        req.setLanguage(RequestWrap.getCommonReq().getLanguageId());
        req.setAppVersion(RequestWrap.getCommonReq().getAppVersion());
        req.setDeviceType(RequestWrap.getCommonReq().getDeviceType());
        return livechatManager.getDialogWindow(req);
    }

    /**
     * 聊天消息查询
     */
    @PostMapping(value = "/private/half-login/dialog/message/list")
    public ApiResponse<?> messageList(@Validated @RequestBody MessageRequest req) {
        Long uid = RequestWrap.getUid();
        if (isGray(uid)) {
            // 优化后的查询接口
            return livechatManager.messageListV2(RequestWrap.getUid(), req);
        } else {
            // 原有的查询接口
            return livechatManager.messageList(RequestWrap.getUid(), req);
        }
    }

    /**
     * 转账消息查询接口
     */
    @PostMapping(value = "/private/half-login/dialog/transfer/message/list")
    public ApiResponse<BNCPageHelper<TransferMsgQueryResp>> transferMessageList(@Validated @RequestBody MessageQueryReq req) {
        Long uid = RequestWrap.getUid();
        if (isGray(uid)) {
            // 优化后的查询接口
            return livechatManager.transferMessageListV2(RequestWrap.getUid(), req);
        } else {
            // 原有的查询接口
            return livechatManager.transferMessageList(RequestWrap.getUid(), req);
        }

    }

    /**
     * 红包消息查询接口
     */
    @PostMapping(value = "/private/half-login/dialog/red/packet/message/list")
    public ApiResponse<BNCPageHelper<RedPacketMsgQueryResp>> redPacketMessageList(@Validated @RequestBody MessageQueryReq req) {
        String languageId = RequestWrap.getCommonReq().getLanguageId();
        if(StringUtils.isBlank(languageId)) {
            languageId = LanguageEnum.IN.getLanguageId();
        }
        Long uid = RequestWrap.getUid();
        if (isGray(uid)) {
            // 优化后的查询接口
            return livechatManager.redPacketMessageListV2(RequestWrap.getUid(), languageId, req);
        } else {
            // 原有的查询接口
            return livechatManager.redPacketMessageList(RequestWrap.getUid(), languageId, req);
        }

    }

    /**
     * AA收款消息查询接口
     */
    @PostMapping(value = "/private/half-login/dialog/split/bill/message/list")
    public ApiResponse<BNCPageHelper<SplitBillMsgQueryResp>> splitBillMessageList(@Validated @RequestBody MessageQueryReq req) {
        String languageId = RequestWrap.getCommonReq().getLanguageId();
        if(StringUtils.isBlank(languageId)) {
            languageId = LanguageEnum.IN.getLanguageId();
        }

        Long uid = RequestWrap.getUid();
        if (isGray(uid)) {
            // 优化后的查询接口
            return livechatManager.splitBillMessageListV2(RequestWrap.getUid(), languageId, req);
        } else {
            // 原有的查询接口
            return livechatManager.splitBillMessageList(RequestWrap.getUid(), languageId, req);
        }
    }

    /**
     * 灰度逻辑：
     * 开关关闭，全部返回false
     * 开关打开，白名单用户返回true
     * 开关打开，按(uid mod 100) <= percent 返回true
     *
     * @param uid
     * @return
     */
    private boolean isGray(Long uid) {
        if (!dialogSwitch) {
            return false;
        }

        if (dialogSwitch && null != dialogWhiteList && dialogWhiteList.contains(uid)) {
            LOG.info("dialog gray hit, uid {} in white list", uid);
            return true;
        }

        if (dialogSwitch && (uid % 100 <= dialogUidPercent)) {
            LOG.info("dialog gray hit, uid  {} mod in scope", uid);
            return true;
        }

        return false;
    }
}
