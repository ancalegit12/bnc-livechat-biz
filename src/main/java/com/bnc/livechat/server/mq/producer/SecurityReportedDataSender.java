package com.bnc.livechat.server.mq.producer;

import com.alibaba.fastjson.JSON;
import com.byb.api.constant.MqConstant;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import com.akulaku.platform.components.mq.annotations.AlMQProducer;
import com.akulaku.platform.components.mq.common.producer.AlMessageProducer;
import com.akulaku.platform.components.mq.common.producer.MQSMessage;
import com.akulaku.platform.components.mq.common.producer.MessageSendResult;
import com.akulaku.platform.components.mq.constants.MQType;

/**
 * @author lirq
 * @date 2020/10/18
 */
@Component
@Slf4j
public class SecurityReportedDataSender {

    @AlMQProducer(producerGroup = MqConstant.SECURITY_REPORTED_DATA_GROUP, mqType = MQType.ROCKETMQ)
    private AlMessageProducer producer;
    public void sendSecurityReportedDataMessage(Object reportedDataMessage) {
        String topic = MqConstant.SECURITY_REPORTED_DATA_TOPIC;
        log.info("send message to topic {}, message is{}, completed", topic, JSON.toJSONString(reportedDataMessage));
        MessageSendResult msgRes = producer.sendMessage(new MQSMessage(topic, reportedDataMessage));
        log.info("send message to topic {} completed, msg id :{}", topic, msgRes.getMessageId());
    }

}
