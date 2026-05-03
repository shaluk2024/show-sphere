package com.showsphere.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * SeatLockService
 *
 * Uses Redis to implement distributed seat locking.
 * Prevents double-booking in concurrent scenarios.
 *
 * Lock Key Pattern: "seat:lock:{showId}:{seatId}"
 * Lock Value: userId (who holds the lock)
 * TTL: 5 minutes (configurable)
 *
 * Algorithm:
 * 1. User selects seats → tryLockSeats() called
 * 2. Redis SETNX (SET if Not eXists) used atomically
 * 3. If ANY seat is already locked → release all acquired locks → throw exception
 * 4. On payment confirm → locks converted to DB booking → locks released
 * 5. On timeout/expiry → Redis TTL auto-removes locks
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class SeatLockService {

    private final RedisTemplate<String, Object> redisTemplate;

    @Value("${showsphere.redis.seat-lock-ttl-seconds:300}")
    private long seatLockTtlSeconds;

    private static final String SEAT_LOCK_PREFIX = "seat:lock:";

    /**
     * Attempts to lock all requested seats atomically.
     * If any seat is already locked → rolls back and throws exception.
     */
    public void lockSeats(Long showId, List<Long> seatIds, String userId) {
        List<String> acquiredKeys = new java.util.ArrayList<>();

        for (Long seatId : seatIds) {
            String key = buildKey(showId, seatId);
            Boolean locked = redisTemplate.opsForValue()
                    .setIfAbsent(key, userId, seatLockTtlSeconds, TimeUnit.SECONDS);

            if (Boolean.TRUE.equals(locked)) {
                acquiredKeys.add(key);
                log.debug("Seat locked: {} by user: {}", key, userId);
            } else {
                // Seat already locked - rollback all acquired locks
                log.warn("Seat {} already locked. Rolling back {} acquired locks.", seatId, acquiredKeys.size());
                releaseKeys(acquiredKeys);
                throw new com.showsphere.exception.SeatAlreadyLockedException(seatId);
            }
        }
    }

    /**
     * Releases locks for a given booking (after confirm or cancel).
     */
    public void releaseSeats(Long showId, List<Long> seatIds) {
        List<String> keys = seatIds.stream()
                .map(seatId -> buildKey(showId, seatId))
                .toList();
        releaseKeys(keys);
        log.debug("Released {} seat locks for show {}", keys.size(), showId);
    }

    /**
     * Checks if a seat is currently locked (by anyone).
     */
    public boolean isSeatLocked(Long showId, Long seatId) {
        return redisTemplate.hasKey(buildKey(showId, seatId));
    }

    /**
     * Returns userId who holds the lock, or null if not locked.
     */
    public String getLockHolder(Long showId, Long seatId) {
        Object value = redisTemplate.opsForValue().get(buildKey(showId, seatId));
        return value != null ? value.toString() : null;
    }

    /**
     * Extends TTL of existing locks (called when user is actively in payment flow).
     */
    public void refreshLocks(Long showId, List<Long> seatIds) {
        for (Long seatId : seatIds) {
            redisTemplate.expire(buildKey(showId, seatId), seatLockTtlSeconds, TimeUnit.SECONDS);
        }
    }

    // ---- Private Helpers ----

    private String buildKey(Long showId, Long seatId) {
        return SEAT_LOCK_PREFIX + showId + ":" + seatId;
    }

    private void releaseKeys(List<String> keys) {
        if (!keys.isEmpty()) {
            redisTemplate.delete(keys);
        }
    }
}
