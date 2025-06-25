package com.chp.chpers.config.cache;

import org.springframework.boot.autoconfigure.cache.JCacheManagerCustomizer;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import javax.cache.configuration.MutableConfiguration;
import javax.cache.expiry.CreatedExpiryPolicy;
import javax.cache.expiry.Duration;
import java.util.concurrent.TimeUnit;



@Configuration
@EnableCaching
public class CacheConfig {
  @Bean
  public JCacheManagerCustomizer cacheManagerCustomizer() {
    return cm -> {
      // Cấu hình cache cho Rate Limiting
      cm.createCache("buckets", new MutableConfiguration<>()
                              .setExpiryPolicyFactory(CreatedExpiryPolicy.factoryOf(new Duration(TimeUnit.MINUTES, 10)))
          .setStoreByValue(false)
          .setStatisticsEnabled(true));

      // Cấu hình cache cho phân quyền
      cm.createCache("userPermissions", new MutableConfiguration<>()
                              .setExpiryPolicyFactory(CreatedExpiryPolicy.factoryOf(new Duration(TimeUnit.HOURS, 1)))
          .setStoreByValue(false)
          .setStatisticsEnabled(true));
    };
  }
}

