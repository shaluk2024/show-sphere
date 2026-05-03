package com.showsphere.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import java.util.concurrent.Executor;

/**
 * AsyncConfig - Custom thread pool for @Async tasks
 *
 * Used for:
 * - Sending booking confirmation notifications
 * - Generating booking PDFs
 * - Async seat availability cache refresh
 * - Payment processing callbacks
 */
@Configuration
public class AsyncConfig {

    @Value("${showsphere.thread-pool.core-size:10}")
    private int corePoolSize;

    @Value("${showsphere.thread-pool.max-size:50}")
    private int maxPoolSize;

    @Value("${showsphere.thread-pool.queue-capacity:100}")
    private int queueCapacity;

    /**
     * Primary async executor for booking-related tasks
     */
    @Bean(name = "bookingTaskExecutor")
    public Executor bookingTaskExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(corePoolSize);
        executor.setMaxPoolSize(maxPoolSize);
        executor.setQueueCapacity(queueCapacity);
        executor.setThreadNamePrefix("Booking-Async-");
        executor.setWaitForTasksToCompleteOnShutdown(true);
        executor.setAwaitTerminationSeconds(30);
        executor.initialize();
        return executor;
    }

    /**
     * Separate pool for notification tasks (email/SMS)
     * Isolated so notification delays don't block booking threads
     */
    @Bean(name = "notificationTaskExecutor")
    public Executor notificationTaskExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(5);
        executor.setMaxPoolSize(20);
        executor.setQueueCapacity(200);
        executor.setThreadNamePrefix("Notification-Async-");
        executor.initialize();
        return executor;
    }
}