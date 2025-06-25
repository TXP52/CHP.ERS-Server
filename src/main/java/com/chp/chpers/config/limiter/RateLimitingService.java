package com.chp.chpers.config.limiter;

import io.github.bucket4j.Bandwidth;
import io.github.bucket4j.Bucket;
import io.github.bucket4j.Refill;
import io.github.bucket4j.BucketConfiguration;
import io.github.bucket4j.distributed.proxy.ProxyManager;
import io.github.bucket4j.redis.redisson.cas.RedissonBasedProxyManager;
import org.redisson.Redisson;
import org.redisson.api.RedissonClient;
import org.redisson.command.CommandAsyncExecutor;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.function.Supplier;

@Service
public class RateLimitingService {

    private static final String GENERAL_KEY = "rate:general:";
    private static final String AUTH_KEY    = "rate:auth:";

    private final ProxyManager<String> generalManager;
    private final ProxyManager<String> authManager;

    public RateLimitingService(RedissonClient redissonClient) {
        // Lấy executor từ implementation class org.redisson.Redisson
        CommandAsyncExecutor executor = ((Redisson) redissonClient).getCommandExecutor();

        // Tạo ProxyManager từ executor
        this.generalManager = RedissonBasedProxyManager.builderFor(executor).build();
        this.authManager    = RedissonBasedProxyManager.builderFor(executor).build();
    }

    public Bucket resolveGeneralBucket(String ip) {
        Supplier<BucketConfiguration> configSupplier = () -> BucketConfiguration.builder()
                .addLimit(Bandwidth.classic(100, Refill.greedy(100, Duration.ofMinutes(1))))
                .build();
        return generalManager.getProxy(GENERAL_KEY + ip, configSupplier);
    }

    public Bucket resolveAuthBucket(String ip) {
        Supplier<BucketConfiguration> configSupplier = () -> BucketConfiguration.builder()
                .addLimit(Bandwidth.classic(5, Refill.greedy(5, Duration.ofMinutes(1))))
                .build();
        return authManager.getProxy(AUTH_KEY + ip, configSupplier);
    }
}
