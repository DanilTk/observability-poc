package com.poc.notification.observability;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.ReentrantLock;

/** Demo helpers that produce real thread problems for the dashboards. Both always clean up after themselves. */
public final class ThreadTrouble {
    private static final Logger log = LoggerFactory.getLogger(ThreadTrouble.class);
    private ThreadTrouble() {}

    /** Two threads take two locks in opposite order -> a genuine deadlock, broken by interrupt after {@code seconds}. */
    public static void deadlock(int seconds) {
        ReentrantLock a = new ReentrantLock(), b = new ReentrantLock();
        CountDownLatch bothHoldFirst = new CountDownLatch(2);
        Thread t1 = new Thread(() -> take(a, b, bothHoldFirst), "demo-deadlock-1");
        Thread t2 = new Thread(() -> take(b, a, bothHoldFirst), "demo-deadlock-2");
        t1.setDaemon(true); t2.setDaemon(true); t1.start(); t2.start();
        Thread killer = new Thread(() -> {
            try { Thread.sleep(seconds * 1000L); } catch (InterruptedException ignored) {}
            t1.interrupt(); t2.interrupt(); log.info("Demo deadlock released");
        }, "demo-deadlock-releaser");
        killer.setDaemon(true); killer.start();
    }

    private static void take(ReentrantLock first, ReentrantLock second, CountDownLatch ready) {
        try {
            first.lockInterruptibly();
            try {
                ready.countDown(); ready.await();
                second.lockInterruptibly();
                second.unlock();
            } finally { first.unlock(); }
        } catch (InterruptedException ignored) { }
    }

    /** N threads fight for one monitor that is held for {@code seconds}: blocked threads + lock profile. */
    public static void contention(int threads, int seconds) {
        Object monitor = new Object();
        for (int i = 0; i < threads; i++) {
            Thread t = new Thread(() -> {
                synchronized (monitor) {
                    try { Thread.sleep(seconds * 1000L / threads); } catch (InterruptedException ignored) {}
                }
            }, "demo-contention-" + i);
            t.setDaemon(true); t.start();
        }
    }
}
