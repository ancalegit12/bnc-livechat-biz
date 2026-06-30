package com.bnc.livechat.server.aop;

import com.bnc.livechat.red.packet.api.annotation.DecryptBillId;
import com.bnc.livechat.red.packet.api.core.bill.BillUtil;
import com.bnc.livechat.red.packet.api.exception.SplitBillErrorCode;
import com.bnc.neith.basic.exception.BybException;
import org.apache.commons.lang3.StringUtils;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Before;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.lang.reflect.Field;
import java.util.Arrays;
import java.util.Objects;
import java.util.Optional;

@Aspect
@Component
public class BillIdAspect {

    private static final Logger LOGGER = LoggerFactory.getLogger(BillIdAspect.class);

    @Before("@annotation(com.bnc.livechat.red.packet.api.annotation.BillIdProcess)")
    public void decrypt(JoinPoint joinPoint) {
        Object[] args = joinPoint.getArgs();

        Optional.ofNullable(args).map(Arrays::stream).ifPresent(s -> s.filter(Objects::nonNull).forEach(o -> {
                    for (Field field : o.getClass().getDeclaredFields()) {
                        if (field.isAnnotationPresent(DecryptBillId.class)) {
                            decryptBillId(field, o);
                        }
                    }
                }
        ));
    }


    private void decryptBillId(Field field, Object obj) {
        try {
            field.setAccessible(true);
            Object billId = field.get(obj);
            String decryptedId = BillUtil.decryptBillId(billId.toString());

            if (StringUtils.isBlank(decryptedId)) {
                throw new RuntimeException(BybException.getBybException(SplitBillErrorCode.INVALID_BILL_ID, "Failed to decrypt id"));
            }

            field.set(obj, decryptedId);
        } catch (Throwable t) {
            LOGGER.warn("Failed to decrypt bill id {}", obj, t);
            throw new RuntimeException(BybException.getBybException(SplitBillErrorCode.INVALID_BILL_ID, t.getMessage()));
        }
    }
}
