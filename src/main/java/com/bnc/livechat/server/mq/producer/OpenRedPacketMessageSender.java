package com.bnc.livechat.server.mq.producer;

import com.akulaku.platform.components.mq.annotations.AlMQProducer;
import com.akulaku.platform.components.mq.common.producer.AlMessageProducer;
import com.akulaku.platform.components.mq.common.producer.MQSMessage;
import com.akulaku.platform.components.mq.common.producer.MessageSendResult;
import com.akulaku.platform.components.mq.constants.MQMessageStatus;
import com.akulaku.platform.components.mq.constants.MQType;
import com.bnc.livechat.red.packet.api.constant.RedPacketMqConstant;
import com.bnc.livechat.red.packet.api.mq.OpenRedPacketMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.concurrent.TimeUnit;


@Component
public class OpenRedPacketMessageSender {

    @AlMQProducer(producerGroup = RedPacketMqConstant.RED_PACKET_OPEN_GROUP, mqType = MQType.ROCKETMQ)
    private AlMessageProducer producer;

    private static final Logger LOGGER = LoggerFactory.getLogger(OpenRedPacketMessageSender.class);

    public boolean sendMessage(OpenRedPacketMessage message) {
        MQSMessage mqsMessage = new MQSMessage(RedPacketMqConstant.RED_PACKET_OPEN_TOPIC, message);
        MessageSendResult result=  producer.sendMessage(mqsMessage);
        return result.getMessageStatus().equals(MQMessageStatus.SUCCESS);
    }

    public void sendMessageAsync(OpenRedPacketMessage message) {
        MQSMessage mqsMessage = new MQSMessage(RedPacketMqConstant.RED_PACKET_OPEN_TOPIC, message);
        producer.sendMessageAsync(mqsMessage, sendResult -> {
            log(RedPacketMqConstant.RED_PACKET_OPEN_TOPIC, sendResult);
            if (sendResult.getMessageStatus().equals(MQMessageStatus.FAILED)) {
                resendMessage(mqsMessage);
            }
        });
    }

    private void resendMessage(MQSMessage mqsMessage) {
        try {
            TimeUnit.MILLISECONDS.sleep(300);
        } catch (InterruptedException ignored) {
        }

        LOGGER.info("Resend message {}", mqsMessage);
        MessageSendResult sendResult = producer.sendMessage(mqsMessage);
        log(RedPacketMqConstant.RED_PACKET_OPEN_TOPIC, sendResult);
    }

    private void log(String topic, MessageSendResult sendResult) {
        LOGGER.info("send message to topic {} completed, result:{}, err:{}", topic, sendResult.getMessageStatus(), sendResult.getE());
    }
}