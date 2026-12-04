package com.feng.springailearning.config;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.data.redis.autoconfigure.DataRedisProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.util.Assert;
import org.springframework.util.StringUtils;
import redis.clients.jedis.DefaultJedisClientConfig;
import redis.clients.jedis.JedisClientConfig;
import redis.clients.jedis.RedisClient;

import java.time.Duration;

/** Spring AI 2.0.0 的默认 Jedis 装配仅使用 host/port，这里接入完整连接参数。 */
@Configuration(proxyBeanMethods = false)
@Profile("prod")
@EnableConfigurationProperties(DataRedisProperties.class)
public class RedisConnectionConfig {

    @Bean
    public JedisClientConfig jedisClientConfig(DataRedisProperties properties) {
        Assert.hasText(properties.getHost(), "spring.data.redis.host 不能为空");
        // 当前只提供单节点 host/port 连接，不让其他连接形式被静默忽略。
        Assert.isTrue(!StringUtils.hasText(properties.getUrl()) && properties.getCluster() == null
                && properties.getSentinel() == null && properties.getMasterreplica() == null,
                "当前 Redis 连接仅支持单节点 host/port，不支持 URL、Cluster、Sentinel 或主从配置");
        var builder = DefaultJedisClientConfig.builder()
                .database(properties.getDatabase())
                .ssl(properties.getSsl().isEnabled())
                .connectionTimeoutMillis(timeoutMillis(properties.getConnectTimeout()))
                .socketTimeoutMillis(timeoutMillis(properties.getTimeout()));
        if (StringUtils.hasText(properties.getUsername()))
            builder.user(properties.getUsername());
        if (StringUtils.hasLength(properties.getPassword()))
            builder.password(properties.getPassword());
        if (StringUtils.hasText(properties.getClientName()))
            builder.clientName(properties.getClientName());
        return builder.build();
    }

    @Bean(destroyMethod = "close")
    public RedisClient jedisClient(DataRedisProperties properties, JedisClientConfig clientConfig) {
        return RedisClient.builder().hostAndPort(properties.getHost(), properties.getPort())
                .clientConfig(clientConfig).build();
    }

    private static int timeoutMillis(Duration configured) {
        Duration timeout = configured == null ? Duration.ofSeconds(5) : configured;
        Assert.isTrue(!timeout.isNegative() && timeout.toMillis() > 0 && timeout.toMillis() <= Integer.MAX_VALUE,
                "Redis 超时必须为正毫秒数且不超过 Integer.MAX_VALUE");
        return Math.toIntExact(timeout.toMillis());
    }
}
