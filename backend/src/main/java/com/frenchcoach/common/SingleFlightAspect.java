package com.frenchcoach.common;

import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.locks.ReentrantLock;

/**
 * Outermost advice (before the transaction interceptor) so the monitor is
 * released only after the transaction has committed.
 */
@Aspect
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class SingleFlightAspect {

    private final ConcurrentHashMap<String, ReentrantLock> locks = new ConcurrentHashMap<>();

    @Around("@annotation(com.frenchcoach.common.SingleFlight)")
    public Object serialise(ProceedingJoinPoint joinPoint) throws Throwable {
        String key = joinPoint.getSignature().toLongString();
        ReentrantLock lock = locks.computeIfAbsent(key, ignored -> new ReentrantLock());
        lock.lock();
        try {
            return joinPoint.proceed();
        } finally {
            lock.unlock();
        }
    }
}
