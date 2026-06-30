package com.bnc.livechat.server.util;

import com.akulaku.chat.service.api.util.AccountUtil;
import com.bnc.livechat.api.dto.FriendDetailsResp;
import com.bnc.livechat.api.eum.FriendBlockStatusEnum;
import com.bnc.livechat.server.constant.FieldConstants;
import com.bnc.neith.basic.utils.MessageUtil;
import com.bnc.neith.ceph.utils.OssPropertiesConfig;
import com.byb.api.dto.PageReq;
import com.google.common.cache.Cache;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.stream.Collectors;

import static com.bnc.livechat.api.constant.FieldConstants.FRIEND_BLOCK_STATUS_MAP;
import static com.bnc.livechat.api.constant.FieldConstants.UN_PRESENT_FLAG;
import static com.byb.api.constant.FieldConstants.SECRITY;

/**
 * 通用工具方法类
 *
 * @author lixg
 */
public final class CommonUtil {

    private static final Logger log = LoggerFactory.getLogger(CommonUtil.class);

    private static String ONE_TENOR = "ONE_TENOR";

    private static final String ASTERISK = "*";

    private static final String DOUBLE_ASTERISK = "**";

    /**
     * 分页参数校验&调整
     *
     * @param pageReq 分页信息
     * @return 分页信息
     */
    public static <T extends PageReq> T adjustPage(T pageReq) {
        if (pageReq.getCurrentPage() < 0) {
            pageReq.setCurrentPage(1);
        }
        if (pageReq.getPageSize() < 1) {
            pageReq.setPageSize(FieldConstants.DEFAULT_PAGE_SIZE);
        }
        return pageReq;
    }

    /**
     * KTP 掩码处理
     */
    public static String maskKtpId(String originalKtpId) {
        String masktp = StringUtils.EMPTY;
        if (StringUtils.isNotBlank(originalKtpId)) {
            masktp = originalKtpId.substring(0, 4) + com.byb.api.constant.FieldConstants.SECRITY + originalKtpId.substring(originalKtpId.length() - 3, originalKtpId.length());
        }
        return masktp;
    }

    /**
     * Account No 掩码处理
     */
    public static String maskAccountNo(String accountNu) {
        String masAcctNo = StringUtils.EMPTY;
        if (StringUtils.isNotEmpty(accountNu)) {
            masAcctNo = StringUtils.overlay(accountNu, SECRITY, 0, accountNu.length() - 4);
        }
        return masAcctNo;
    }

    /**
     * 手机号 掩码处理
     */
    public static String maskMobile(String mobile) {
        return "+62 " + StringUtils.overlay(mobile, SECRITY, 3, mobile.length() - 2);
    }

    /**
     * 去掉手机号前缀：+62、62或者0开头
     *
     * @param phoneNumber
     * @return
     */
    public static String removeMobilePrefix(String phoneNumber) {
        if (StringUtils.isEmpty(phoneNumber)) {
            return StringUtils.EMPTY;
        }
        return phoneNumber.replaceAll("^(\\+62|62|0)", StringUtils.EMPTY);
    }

    /**
     * 账户名掩码，每个单词都需要处理：
     * 1、小于或等于3位显示首位
     * 2、4位展示首2位
     * 3、5位或者超过5位展示首2位和末尾1位
     *
     * @param accountName
     * @return
     */
    public static String maskAccountName(String accountName) {
        if (StringUtils.isBlank(accountName)) {
            return StringUtils.EMPTY;
        }

        return Arrays.stream(accountName.split(StringUtils.SPACE)).map(word -> {
            int length = word.length();
            if (length <= 1) {
                return word;
            }
            if (length <= 3) {
                return StringUtils.overlay(word, DOUBLE_ASTERISK, 1, length);
            }
            if (length <= 4) {
                return StringUtils.overlay(word, DOUBLE_ASTERISK, 2, length);
            }

            StringBuilder asteriskStr = new StringBuilder();
            for (int index = 0; index < length - 3; index++) {
                asteriskStr.append(ASTERISK);
            }
            return StringUtils.overlay(word, asteriskStr.toString(), 2, length - 1);
        }).collect(Collectors.joining(StringUtils.SPACE));
    }


    /**
     * Term Code 转换可读文本
     * 7D => 7 days or 7 hari
     * 3M => 3 months or 1 bulan
     * 1Y => 1 year or 1 tahun
     */
    public static String getTermTxt(String termCode, String languageId) {
        if (StringUtils.isBlank(termCode)) {
            return MessageUtil.getMessage(languageId, ONE_TENOR);
        }

        int amount = Integer.parseInt(StringUtils.substring(termCode, 0, -1));

        // 处理复数形式的多语言 ex. D = day; DS = days;
        String code = StringUtils.right(termCode, 1);
        if (amount > 1) {
            code = code + "S";
        }
        return String.format("%s %s", amount, MessageUtil.getMessage(languageId, code));
    }

    public static String getTermTxt(Integer tenor, String period, String languageId) {
        if (StringUtils.isBlank(period)) {
            return MessageUtil.getMessage(languageId, ONE_TENOR);
        }
        String code = StringUtils.EMPTY;
        //daily
        if (StringUtils.equals(period, "1")) {
            code = "D";
        } else if (StringUtils.equals(period, "2")) {
            //month
            code = "M";
        }
        if (tenor > 1) {
            code = code + "S";
        }
        return String.format("%s %s", tenor, MessageUtil.getMessage(languageId, code));
    }

    private static <T> Object convertToType(String value, Class<T> clazz) {
        if (Integer.class.equals(clazz) || int.class.equals(clazz)) {
            return Integer.parseInt(value);
        } else if (Long.class.equals(clazz) || long.class.equals(clazz)) {
            return Long.parseLong(value);
        } else if (BigDecimal.class.equals(clazz)) {
            return new BigDecimal(value);
        } else if (Byte.class.equals(clazz) || byte.class.equals(clazz)) {
            return Byte.valueOf(value);
        } else if (Boolean.class.equals(clazz) || boolean.class.equals(clazz)) {
            return Boolean.valueOf(value);
        } else {
            return value;
        }
    }

    public static <T> Predicate<T> distinctByKey(Function<? super T, ?> keyExtractor) {
        Map<Object, Boolean> seen = new ConcurrentHashMap<>();
        return t -> seen.putIfAbsent(keyExtractor.apply(t), Boolean.TRUE) == null;
    }

    public static <K, V> V getCacheOrDefault(Cache<K, V> cache, K key, Supplier<V> supplier) {
        V value = cache.getIfPresent(key);

        if (Objects.isNull(value)) {
            value = supplier.get();
            cache.put(key, value);
        }

        return value;
    }

    /**
     * 匹配封锁状态
     */
    public static FriendBlockStatusEnum getBlockStatus(FriendDetailsResp friendDetailsResp, FriendDetailsResp reversedFriendDetailsResp) {
        Optional<FriendDetailsResp> friendDetails = Optional.ofNullable(friendDetailsResp);
        Optional<FriendDetailsResp> reversedFriendDetails = Optional.ofNullable(reversedFriendDetailsResp);
        String key = friendDetails.map(x -> String.valueOf(x.getBlockStatus())).orElse(UN_PRESENT_FLAG);
        String reversedKey = reversedFriendDetails.map(x -> String.valueOf(x.getBlockStatus())).orElse(UN_PRESENT_FLAG);
        return FRIEND_BLOCK_STATUS_MAP.get(key + reversedKey);
    }


    public static String uidToAccount(Long uid, Boolean accountForUser) {
        if (Objects.isNull(uid)) {
            return null;
        }
        try {
            return accountForUser ? AccountUtil.getUserAccount(uid) : AccountUtil.getSubjectAccount(uid);
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * @description: 将图片url域名替换成cdn域名并去掉参数
     * @return: java.lang.String
     * @author: zouxy@akulaku.com
     * @date: 2022/8/22
     */
    public static String replaceCdnDomain(String url, String key) {
        if (StringUtils.isBlank(url) || StringUtils.isBlank(OssPropertiesConfig.getInstance().getCdnUrl()) || StringUtils.isBlank(key)) {
            return url;
        }

        //remove params
        url = url.contains("?") ? url.substring(0, url.indexOf("?")) : url;

        String target = url.substring(0, url.indexOf(key));
        return url.replace(target, OssPropertiesConfig.getInstance().getCdnUrl());
    }
}
