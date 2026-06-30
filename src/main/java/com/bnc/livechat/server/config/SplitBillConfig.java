package com.bnc.livechat.server.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

@Component
public class SplitBillConfig {

    @Value("${split.bill.max.amount:50000000}")
    private BigDecimal maximumSplitBillAmount;

    @Value("${split.bill.min.amount:1}")
    private BigDecimal minimumSplitBillAmount;

    @Value("${split.bill.max.participants:100}")
    private BigDecimal maximumParticipants;

    @Value("${split.bill.min.participants:1}")
    private BigDecimal minimumParticipants;

    @Value("${split.bill.daily.limit:100}")
    private Integer dailyLimit;

    @Value("${split.bill.block.scene.id:CT002}")
    private String blockSceneId;

    @Value("${split.bill.product.id:92}")
    private Integer productId;

    @Value("${split.bill.appId:bnc0000001}")
    private String appId;

    @Value("${split.bill.trans.id.source:92}")
    private Byte traxIdSource;

    @Value("${split.bill.group.default.name.in:Grup chat}")
    private String groupDefaultNameIn;

    @Value("${split.bill.group.default.name.en:Group chat}")
    private String groupDefaultNameEn;

    @Value("${split.bill.group.default.avatar:https://img.bankneo.co.id/bnc-public-bucket/news/img/lud6naQwPp1VVtBEWql6BuRh63z6NNrEvh3Lrf0qmGc.png}")
    private String groupDefaultAvatar;

    @Value("${split.bill.guide.url.extension:pro/collection/guide?nfl=1}")
    private String splitBillGuideUrl;

    public BigDecimal getMaximumSplitBillAmount() {
        return maximumSplitBillAmount;
    }

    public void setMaximumSplitBillAmount(BigDecimal maximumSplitBillAmount) {
        this.maximumSplitBillAmount = maximumSplitBillAmount;
    }

    public BigDecimal getMinimumSplitBillAmount() {
        return minimumSplitBillAmount;
    }

    public void setMinimumSplitBillAmount(BigDecimal minimumSplitBillAmount) {
        this.minimumSplitBillAmount = minimumSplitBillAmount;
    }

    public BigDecimal getMaximumParticipants() {
        return maximumParticipants;
    }

    public void setMaximumParticipants(BigDecimal maximumParticipants) {
        this.maximumParticipants = maximumParticipants;
    }

    public BigDecimal getMinimumParticipants() {
        return minimumParticipants;
    }

    public void setMinimumParticipants(BigDecimal minimumParticipants) {
        this.minimumParticipants = minimumParticipants;
    }

    public Integer getDailyLimit() {
        return dailyLimit;
    }

    public void setDailyLimit(Integer dailyLimit) {
        this.dailyLimit = dailyLimit;
    }

    public String getBlockSceneId() {
        return blockSceneId;
    }

    public void setBlockSceneId(String blockSceneId) {
        this.blockSceneId = blockSceneId;
    }

    public Integer getProductId() {
        return productId;
    }

    public void setProductId(Integer productId) {
        this.productId = productId;
    }

    public String getAppId() {
        return appId;
    }

    public void setAppId(String appId) {
        this.appId = appId;
    }

    public Byte getTraxIdSource() {
        return traxIdSource;
    }

    public void setTraxIdSource(Byte traxIdSource) {
        this.traxIdSource = traxIdSource;
    }


    public String getGroupDefaultNameIn() {
        return groupDefaultNameIn;
    }

    public void setGroupDefaultNameIn(String groupDefaultNameIn) {
        this.groupDefaultNameIn = groupDefaultNameIn;
    }

    public String getGroupDefaultNameEn() {
        return groupDefaultNameEn;
    }

    public void setGroupDefaultNameEn(String groupDefaultNameEn) {
        this.groupDefaultNameEn = groupDefaultNameEn;
    }

    public String getGroupDefaultAvatar() {
        return groupDefaultAvatar;
    }

    public void setGroupDefaultAvatar(String groupDefaultAvatar) {
        this.groupDefaultAvatar = groupDefaultAvatar;
    }

    public String getSplitBillGuideUrl() {
        return splitBillGuideUrl;
    }

    public void setSplitBillGuideUrl(String splitBillGuideUrl) {
        this.splitBillGuideUrl = splitBillGuideUrl;
    }
}
