package com.bnc.livechat.server.config;

import org.apache.commons.collections4.MapUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.Objects;

/**
 * 会员等级图标配置
 */
@Component
public class MemberShipConfig {

    /**
     * k为服务消息类型type,v为对应uid
     * k,v -> 1,123456
     */
    @Value("#{${member.ship.level.badgeUrl:{1:\"https://profile-img.bankneo.co.id/badge/badgeLevel1.png\",2:\"https://profile-img.bankneo.co.id/badge/badgeLevel2.png\",3:\"https://profile-img.bankneo.co.id/badge/badgeLevel3.png\",4:\"https://profile-img.bankneo.co.id/badge/badgeLevel4.png\",5:\"https://profile-img.bankneo.co.id/badge/badgeLevel5.png\"}}}")
    private Map<String, String> badgeLevelMapping;

    /**
     * 根据等级获取对应的等级图标
     *
     * @param level
     * @return
     */
    public String selectBadgeLevel(Integer level) {
        if (MapUtils.isEmpty(badgeLevelMapping)) {
            return "";
        }

        if (null == level || Objects.equals(0, level)) {
            // 默认使用等级1
            level = 1;
        }
        return MapUtils.getString(badgeLevelMapping, level.toString());
    }
}
