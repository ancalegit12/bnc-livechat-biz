package com.bnc.livechat.server.dto.red.packet;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.List;

public class RedPacketSendOutList4ActivityWebResp implements Serializable {

    private Integer pageSize;
    private Integer pages;
    private Long total;
    private Integer currentPage;
    private boolean hasMore;

    private List<RedPacketSendOutList4ActivityWebResp.SendOutRedPacket4ActivityWeb> list;

    public List<RedPacketSendOutList4ActivityWebResp.SendOutRedPacket4ActivityWeb> getList() {
        return list;
    }

    public void setList(List<RedPacketSendOutList4ActivityWebResp.SendOutRedPacket4ActivityWeb> list) {
        this.list = list;
    }

    public Integer getPageSize() {
        return pageSize;
    }

    public void setPageSize(Integer pageSize) {
        this.pageSize = pageSize;
    }

    public Integer getPages() {
        return pages;
    }

    public void setPages(Integer pages) {
        this.pages = pages;
    }

    public Long getTotal() {
        return total;
    }

    public void setTotal(Long total) {
        this.total = total;
    }

    public Integer getCurrentPage() {
        return currentPage;
    }

    public void setCurrentPage(Integer currentPage) {
        this.currentPage = currentPage;
    }

    public boolean isHasMore() {
        return hasMore;
    }

    public void setHasMore(boolean hasMore) {
        this.hasMore = hasMore;
    }

    @Override
    public String toString() {
        return "SendOutRedPacketListQueryResp{" +
                "pageSize=" + pageSize +
                ", pages=" + pages +
                ", total=" + total +
                ", currentPage=" + currentPage +
                ", hasMore=" + hasMore +
                ", list=" + list +
                '}';
    }

    public static RedPacketSendOutList4ActivityWebResp.SendOutRedPacket4ActivityWeb buildSendOutRedPacket(){
        return new RedPacketSendOutList4ActivityWebResp.SendOutRedPacket4ActivityWeb();
    }
    public static class SendOutRedPacket4ActivityWeb implements Serializable{
        private String packetId;
        private String avatar;
        private Integer type;
        private BigDecimal amount;
        private Integer number;
        private Integer accepted;
        private Integer status;
        private String expired_interval;
        private Integer packetType;
        private BigDecimal acceptedTotalBonus;
        private Boolean groupCreated = Boolean.TRUE;
        private String groupId;
        private String groupName;

        public String getPacketId() {
            return packetId;
        }

        public void setPacketId(String packetId) {
            this.packetId = packetId;
        }

        public String getAvatar() {
            return avatar;
        }

        public void setAvatar(String avatar) {
            this.avatar = avatar;
        }

        public Integer getType() {
            return type;
        }

        public void setType(Integer type) {
            this.type = type;
        }

        public BigDecimal getAmount() {
            return amount;
        }

        public void setAmount(BigDecimal amount) {
            this.amount = amount;
        }

        public Integer getNumber() {
            return number;
        }

        public void setNumber(Integer number) {
            this.number = number;
        }

        public Integer getAccepted() {
            return accepted;
        }

        public void setAccepted(Integer accepted) {
            this.accepted = accepted;
        }

        public Integer getStatus() {
            return status;
        }

        public void setStatus(Integer status) {
            this.status = status;
        }

        public Integer getPacketType() {
            return packetType;
        }

        public void setPacketType(Integer packetType) {
            this.packetType = packetType;
        }

        public BigDecimal getAcceptedTotalBonus() {
            return acceptedTotalBonus;
        }

        public void setAcceptedTotalBonus(BigDecimal acceptedTotalBonus) {
            this.acceptedTotalBonus = acceptedTotalBonus;
        }

        public String getExpired_interval() {
            return expired_interval;
        }

        public void setExpired_interval(String expired_interval) {
            this.expired_interval = expired_interval;
        }

        public Boolean getGroupCreated() {
            return groupCreated;
        }

        public void setGroupCreated(Boolean groupCreated) {
            this.groupCreated = groupCreated;
        }

        public String getGroupId() {
            return groupId;
        }

        public void setGroupId(String groupId) {
            this.groupId = groupId;
        }

        public String getGroupName() {
            return groupName;
        }

        public void setGroupName(String groupName) {
            this.groupName = groupName;
        }

        @Override
        public String toString() {
            return "SendOutRedPacket4ActivityWeb{" +
                    "packetId=" + packetId +
                    ", avatar='" + avatar + '\'' +
                    ", type=" + type +
                    ", amount=" + amount +
                    ", number=" + number +
                    ", accepted=" + accepted +
                    ", status=" + status +
                    ", expired_interval='" + expired_interval + '\'' +
                    ", packetType=" + packetType +
                    ", acceptedTotalBonus=" + acceptedTotalBonus +
                    ", groupCreated=" + groupCreated +
                    ", groupId='" + groupId + '\'' +
                    ", groupName='" + groupName + '\'' +
                    '}';
        }
    }
}
