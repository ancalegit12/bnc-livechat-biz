package com.bnc.livechat.server.util;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Instant;
import java.util.concurrent.TimeUnit;

/**
 * @author zouxy@akulaku.com
 * @description PollerUtils
 */
public class PollerUtils {

    private static final Logger LOGGER = LoggerFactory.getLogger(PollerUtils.class);

    public static void pollWithRetries(int maxRetries, int intervalInMilli, Evaluator evaluator) {
        int counter = 0;
        boolean success;
        do {
            success = evaluator.eval();
            counter++;
            LOGGER.info("PollerUtils counter {}", counter);
            if (!success && intervalInMilli > 0) {
                try {
                    TimeUnit.MILLISECONDS.sleep(intervalInMilli);
                } catch (InterruptedException ignored) {
                }
            }
        } while (!success && maxRetries > counter);
    }

    public static void poll(int timeoutInInMilli, int intervalInMilli, Evaluator evaluator) {
        int counter = 1;
        boolean result = evaluator.eval();
        long start = Instant.now().toEpochMilli();
        while (!result) {
            long end = Instant.now().toEpochMilli();
            if ((end - start) > timeoutInInMilli) {
                return;
            }
            try {
                TimeUnit.MILLISECONDS.sleep(intervalInMilli);
            } catch (InterruptedException ignored) {
            }
            result = evaluator.eval();
            LOGGER.info("PollerUtils counter {}", ++counter);
        }
    }

    public interface Evaluator {
        boolean eval();
    }
}
