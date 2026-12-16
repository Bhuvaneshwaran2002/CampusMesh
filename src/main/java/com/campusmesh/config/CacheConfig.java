package com.campusmesh.config;

import org.springframework.cache.annotation.EnableCaching;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableCaching
public class CacheConfig implements org.springframework.cache.annotation.CachingConfigurer {
    @Override public org.springframework.cache.interceptor.CacheErrorHandler errorHandler(){
        return new org.springframework.cache.interceptor.LoggingCacheErrorHandler();
    }
}