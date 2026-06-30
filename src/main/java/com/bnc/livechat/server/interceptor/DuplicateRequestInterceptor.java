package com.bnc.livechat.server.interceptor;

import com.bnc.livechat.api.exception.ErrorCode;
import com.bnc.neith.basic.exception.BybException;
import com.bnc.neith.basic.request.dto.RequestWrap;
import com.bnc.neith.cache.redis.RedisManager;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.collections4.MapUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.handler.HandlerInterceptorAdapter;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.TimeUnit;

/**
 * 拦截重复请求
 */
@Component
public class DuplicateRequestInterceptor extends HandlerInterceptorAdapter {

    @Resource
    private RedisManager redisManager;

    @Value("#{'${check.uri.set:null}'.split(',')}")
    private Set<String> checkUriSet;

    @Value("#{${request.limit:null}}")
    private Map<String, String> requestLimitMap;

    private static final org.slf4j.Logger LOGGER = org.slf4j.LoggerFactory.getLogger(DuplicateRequestInterceptor.class);

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        String uri = request.getRequestURI();
        if (CollectionUtils.isEmpty(checkUriSet)) {
            return true;
        }

        if (!checkUriSet.contains(uri)) {
            return true;
        }

        Long uid = RequestWrap.getUid();
        if (Objects.isNull(uid)) {
            return true;
        }

        Long limitInSeconds = MapUtils.getLong(requestLimitMap, uri);

        if (Objects.isNull(limitInSeconds) || limitInSeconds <= 0) {
            return true;
        }

        boolean flag;
        try {
            flag = redisManager.setIfAbsent(uid.toString(), uri.replaceAll("/", "-"), uri, limitInSeconds, TimeUnit.SECONDS);
        } catch (Exception e) {
            LOGGER.error("Set key errors", e);
            return true;
        }

        if (!flag) {
            LOGGER.warn("Denied duplicate request {} {}", uri, uid);
            throw BybException.getBybException(ErrorCode.OPERATION_TOO_FREQUENT, "");
        }

        return true;
    }
}
