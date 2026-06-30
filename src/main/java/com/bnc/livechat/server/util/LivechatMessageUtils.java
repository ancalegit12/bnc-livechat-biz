package com.bnc.livechat.server.util;

import com.akulaku.chat.service.api.client.IGroupService;
import com.akulaku.chat.service.api.client.ITxService;
import com.akulaku.chat.service.api.domain.vo.group.SendGroupCustomMsgRequest;
import com.akulaku.chat.service.api.domain.vo.message.BusinessMessageRequest;
import com.akulaku.platform.components.base.util.domain.ALResponse;
import com.bnc.livechat.api.exception.ErrorCode;
import com.bnc.livechat.red.packet.api.constant.MessageSendStatusEnum;
import com.bnc.livechat.server.common.ApplicationContextProvider;
import com.google.common.base.Preconditions;
import org.slf4j.LoggerFactory;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.atomic.AtomicInteger;


/**
 * @description: 发送消息工具类
 * @author: zouxy@akulaku.com
 * @date: 2021/7/28
 */
public class LivechatMessageUtils {
    /**
     * max value of unsigned 32 bits int
     */
    private static final long MAX_RANDOM = 4294967295L;

    private static final org.slf4j.Logger LOGGER = LoggerFactory.getLogger(LivechatMessageUtils.class);

    /**
     * @description: 发送群自定义消息
     * @author: zouxy@akulaku.com
     */
    public static Integer sendGroupMessageWithRetries(SendGroupCustomMsgRequest request, int maxRetries, int intervalInMilli) {
        Instant start = Instant.now();
        ensureGroupMsgIdempotency(request);
        IGroupService iGroupService = ApplicationContextProvider.getDubboBean(IGroupService.class);
        AtomicInteger result = new AtomicInteger();

        PollerUtils.poll(maxRetries, intervalInMilli, () -> {
            try {
                ALResponse response = iGroupService != null ? iGroupService.sendGroupCustomMsg(request) : ALResponse.error(ErrorCode.SEND_MSG_FAILED);
                LOGGER.info("Send group message,request -> {},response -> {}", request, response);

                if (response.resultIsSuccess()) {
                    result.set(MessageSendStatusEnum.SUCCESS.getValue());
                    return true;
                } else {
                    result.set(MessageSendStatusEnum.FAILED.getValue());
                    return false;
                }

            } catch (Throwable t) {
                LOGGER.warn("Failed to send group message,request -> {}", request, t);
                result.set(MessageSendStatusEnum.UNKNOWN.getValue());
                return false;
            }
        });

        LOGGER.info("Send message takes {} ms,request -> {},response -> {}", Duration.between(start, Instant.now()).toMillis(), request, result.get());
        return result.get();
    }

    /**
     * @description: 发送自定义消息
     * @author: zouxy@akulaku.com
     */
    public static Integer sendMessageWithRetries(BusinessMessageRequest request, int maxRetries, int intervalInMilli) {
        ensureMsgIdempotency(request);
        ITxService iTxService = ApplicationContextProvider.getDubboBean(ITxService.class);
        Instant start = Instant.now();
        AtomicInteger result = new AtomicInteger();

        PollerUtils.poll(maxRetries, intervalInMilli, () -> {
            try {
                ALResponse response = iTxService != null ? iTxService.sendBusinessMessageSync(request) : ALResponse.error(ErrorCode.SEND_MSG_FAILED);

                if (response.resultIsSuccess()) {
                    result.set(MessageSendStatusEnum.SUCCESS.getValue());
                    return true;
                } else {
                    result.set(MessageSendStatusEnum.FAILED.getValue());
                    return false;
                }
            } catch (Throwable t) {
                LOGGER.error("Send message errors,retry soon", t);
                result.set(MessageSendStatusEnum.UNKNOWN.getValue());
                return false;
            }
        });

        LOGGER.info("Send message takes {} ms,request -> {},response -> {}", Duration.between(start, Instant.now()).toMillis(), request, result.get());
        return result.get();
    }


    /**
     * @param: request
     * @description: 设置群聊消息请求参数，保证消息幂等
     * @author: zouxy@akulaku.com
     * @date: 2022/1/13
     */
    private static void ensureGroupMsgIdempotency(SendGroupCustomMsgRequest request) {
        Preconditions.checkArgument(Objects.nonNull(request));
        long random = ThreadLocalRandom.current().nextLong(0, (long) (MAX_RANDOM * 0.25));
        random += Instant.now().getEpochSecond();

        request.setSendTime(Instant.now().toEpochMilli());
        request.setRandom(random);
    }

    /**
     * @param: request
     * @description: 设置单聊消息请求参数，保证消息幂等
     * @author: zouxy@akulaku.com
     * @date: 2022/1/13
     */
    private static void ensureMsgIdempotency(BusinessMessageRequest request) {
        Preconditions.checkArgument(Objects.nonNull(request));
        long seq = Instant.now().getEpochSecond();
        long random = ThreadLocalRandom.current().nextLong(0, MAX_RANDOM);

        request.setSendTime(Instant.now().toEpochMilli());
        request.setSeq(seq);
        request.setRandom(random);
    }
}
