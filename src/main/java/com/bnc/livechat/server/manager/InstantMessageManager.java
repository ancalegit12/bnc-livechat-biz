package com.bnc.livechat.server.manager;

import com.bnc.livechat.server.dto.red.packet.RedPacketGroupMsgReq;
import com.bnc.livechat.server.dto.red.packet.RedPacketMsgReq;
import com.bnc.livechat.server.dto.split.bill.SplitBillMsgReq;

/**
 * @description: 提供发送红包消息的方法
 * @author: zouxy@akulaku.com
 * @date: 2022/1/6
 */
public interface InstantMessageManager {

    /**
     * @description: 发送群红包消息，该方法包含重试逻辑，外部无需重复调用
     * @return: int 发送结果 1 发送成功 2 发送失败 3 发送结果未知(接口超时)
     * @author: zouxy@akulaku.com
     * @date: 2022/1/6
     */
    Integer sendGroupRedPacketMessage(RedPacketGroupMsgReq req);


    /**
     * @description: 发送一对一红包消息，该方法包含重试逻辑，外部无需重复调用
     * @return: int 发送结果 1 发送成功 2 发送失败 3 发送结果未知(接口超时)
     * @author: zouxy@akulaku.com
     * @date: 2022/2/23
     */
    Integer sendRedPacketMessage(RedPacketMsgReq req);

    /**
     * @description: 发送AA收款通知消息，该方法包含重试逻辑，外部无需重复调用
     * @return: int 发送结果 1 发送成功 2 发送失败 3 发送结果未知(接口超时)
     * @author: zouxy@akulaku.com
     * @date: 2022/8/9
     */
    Integer sendSplitBillMessage(SplitBillMsgReq req);
}
