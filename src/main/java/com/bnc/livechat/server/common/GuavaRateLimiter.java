package com.bnc.livechat.server.common;

import com.google.common.util.concurrent.RateLimiter;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

/**
 * 限流工具类
 */
public class GuavaRateLimiter {

    public static ConcurrentHashMap<String, RateLimiter> resourceRateLimiter = new ConcurrentHashMap<String, RateLimiter>();

    /**
     * 电商侧-群组信息查询接口，因腾迅端有200qps的限制，此处也做限流
     */
    public static String JOINED_GROUP_INFO_QUERY = "joinedGroupInfoQuery";

    /**
     *  初始化限流工具RateLimiter
     */
    static {
        /**
         *   key : 要限制的名称 value ： qps/tps
         */
        createResourceRateLimiter(JOINED_GROUP_INFO_QUERY, 200);
    }

    public static void createResourceRateLimiter(String resource, double qps) {
        if (resourceRateLimiter.contains(resource)) {
            resourceRateLimiter.get(resource).setRate(qps);
        } else {
            // 创建限流工具，每秒发出N个令牌指令
            RateLimiter rateLimiter = RateLimiter.create(qps);
            resourceRateLimiter.putIfAbsent(resource, rateLimiter);

        }

    }
}