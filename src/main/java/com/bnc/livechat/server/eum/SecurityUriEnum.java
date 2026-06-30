package com.bnc.livechat.server.eum;

import com.bnc.neith.basic.enums.BncSecurityScenesEnum;
import lombok.Getter;
import org.apache.commons.lang3.StringUtils;

import java.util.Arrays;

/**
 * @author jiangyangang
 * @see BncSecurityScenesEnum
 */
@Getter
public enum SecurityUriEnum {
    SECURITY_1025_1(BncSecurityScenesEnum.SEND_REDPACKET, "/livechat/private/red/packet/delivery"),
    SECURITY_1025_2(BncSecurityScenesEnum.SEND_REDPACKET, "/livechat/private/red/packet/delivery/v2"),
    SECURITY_1025_3(BncSecurityScenesEnum.SEND_REDPACKET, "/livechat/private/red/packet/bonus/delivery"),
    SECURITY_1025_4(BncSecurityScenesEnum.SEND_REDPACKET, "/livechat/private/red/packet/single/delivery"),
    SECURITY_1025_5(BncSecurityScenesEnum.SEND_REDPACKET, "/livechat/private/red/packet/single/delivery/v2"),
    SECURITY_1054(BncSecurityScenesEnum.LIVECHAT_AA_PAY, "/livechat/private/split/bill/pay"),

    ;


    private BncSecurityScenesEnum scenesEnum;
    private String url ;

    SecurityUriEnum(BncSecurityScenesEnum scenesEnum, String url) {
        this.scenesEnum = scenesEnum;
        this.url = url;
    }

    /**
     * 判断当前uri是否属于安全场景
     * @param uri
     * @return
     */
    public static boolean uriIsSecurityScene(String uri){
        if (StringUtils.isBlank(uri)){
            return false;
        }

        return Arrays.stream(SecurityUriEnum.values())
                .filter(uriEnum -> uriEnum.getUrl().equals(uri))
                .findAny()
                .isPresent();
    }

}
