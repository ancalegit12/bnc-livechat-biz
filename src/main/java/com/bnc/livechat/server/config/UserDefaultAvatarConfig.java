package com.bnc.livechat.server.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.cloud.context.config.annotation.RefreshScope;
import org.springframework.context.annotation.Configuration;
import org.springframework.stereotype.Component;

import java.util.HashSet;
import java.util.Set;

/**
 * @author jiangxw
 * @date 2022/5/31 19:35
 */
@RefreshScope
@Configuration
@Component
@ConfigurationProperties(prefix = "avatar")
public class UserDefaultAvatarConfig {

    /**
     * 默认图片列表
     */
    private Set<String> defaultImageSet = new HashSet<>();

    public Set<String> getDefaultImageSet() {
        return defaultImageSet;
    }

    public void setDefaultImageSet(Set<String> defaultImageSet) {
        this.defaultImageSet = defaultImageSet;
    }
}
