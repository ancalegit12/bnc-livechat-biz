package com.bnc.livechat.server.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.cloud.context.config.annotation.RefreshScope;
import org.springframework.context.annotation.Configuration;
import org.springframework.stereotype.Component;

@RefreshScope
@Configuration
@Component
@ConfigurationProperties(prefix = "feature")
public class FeatureConfig {
    /**
     * 特征url
     */
    private String baseUrl;
    private String androidVer;
    private String iosVer;
    /**
     * 数据上报开关
     */
    private Boolean dataReportSwitch;

    public String getBaseUrl() {
        return baseUrl;
    }

    public void setBaseUrl(String baseUrl) {
        this.baseUrl = baseUrl;
    }

    public String getAndroidVer() {
        return androidVer;
    }

    public void setAndroidVer(String androidVer) {
        this.androidVer = androidVer;
    }

    public String getIosVer() {
        return iosVer;
    }

    public void setIosVer(String iosVer) {
        this.iosVer = iosVer;
    }

    public Boolean getDataReportSwitch() {
        return dataReportSwitch;
    }

    public void setDataReportSwitch(Boolean dataReportSwitch) {
        this.dataReportSwitch = dataReportSwitch;
    }
}
