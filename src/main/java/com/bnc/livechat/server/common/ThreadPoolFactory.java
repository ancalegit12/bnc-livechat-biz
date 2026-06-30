package com.bnc.livechat.server.common;

import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

public class ThreadPoolFactory {

    private static final org.slf4j.Logger LOGGER = org.slf4j.LoggerFactory.getLogger(ThreadPoolFactory.class);

    private final ThreadPoolExecutor pool;

    private static final ThreadPoolFactory FACTORY = new ThreadPoolFactory();

    private final AtomicInteger count = new AtomicInteger(0);

    private ThreadPoolFactory() {
        pool = new ThreadPoolExecutor(
                1,
                200,
                1,
                TimeUnit.MINUTES,
                new SynchronousQueue<>(true),
                new CustomThreadFactory(),
                new CustomRejectedExecutionHandler());
    }


    public static ThreadPoolFactory getInstance() {
        return FACTORY;
    }

    public ExecutorService getThreadPoolExecutor() {
        return this.pool;
    }

    private class CustomThreadFactory implements ThreadFactory {

        @Override
        public Thread newThread(Runnable r) {
            Thread t = new Thread(r);
            String threadName = ThreadPoolFactory.class.getSimpleName() + "-" + count.addAndGet(1);
            t.setName(threadName);
            return t;
        }
    }

    private static class CustomRejectedExecutionHandler implements RejectedExecutionHandler {
        @Override
        public void rejectedExecution(Runnable r, ThreadPoolExecutor executor) {
            try {
                LOGGER.info("Pool blocked while adding task,core {},max {},active {}", executor.getCorePoolSize(), executor.getMaximumPoolSize(), executor.getActiveCount());
                executor.getQueue().put(r);
            } catch (Exception e) {
                LOGGER.error("RejectedExecutionHandler errors ", e);
            }
        }
    }
}
