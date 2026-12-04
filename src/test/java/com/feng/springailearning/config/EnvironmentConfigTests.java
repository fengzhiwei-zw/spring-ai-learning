package com.feng.springailearning.config;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.ConfigDataApplicationContextInitializer;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import redis.clients.jedis.JedisClientConfig;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** 读取实际 YAML，检查环境选择、属性覆盖与连接配置绑定；不连接外部服务。 */
class EnvironmentConfigTests {
    private final ApplicationContextRunner runner = new ApplicationContextRunner()
            .withInitializer(new ConfigDataApplicationContextInitializer())
            .withUserConfiguration(ProfileSelectionConfig.class);

    @Test
    void defaultsToLocalWithoutExternalStorageSettings() {
        runner.run(context -> {
            assertThat(context).hasNotFailed();
            var environment = context.getEnvironment();
            assertThat(environment.getDefaultProfiles()).containsExactly("local");
            assertThat(environment.getProperty("spring.autoconfigure.exclude[0]"))
                    .contains("RedisChatMemoryAutoConfiguration");
            assertThat(environment.getProperty("app.ai.chroma.base-url")).isNull();
        });
    }

    @Test
    void prodBindsCredentialsTlsTimeoutsAndStorageSettingsFromEnvironment() {
        prodRunner().withPropertyValues(
                "REDIS_USERNAME=learning-user", "REDIS_PASSWORD=test-password", "REDIS_SSL=true",
                "REDIS_CONNECT_TIMEOUT=3s", "REDIS_READ_TIMEOUT=8s",
                "REDIS_MEMORY_PREFIX=prod:memory:", "CHROMA_TENANT=learning-prod")
                .run(context -> {
                    assertThat(context).hasNotFailed();
                    var config = context.getBean(JedisClientConfig.class);
                    assertThat(config.getUser()).isEqualTo("learning-user");
                    assertThat(config.getPassword()).isEqualTo("test-password");
                    assertThat(config.isSsl()).isTrue();
                    assertThat(config.getConnectionTimeoutMillis()).isEqualTo(3000);
                    assertThat(config.getSocketTimeoutMillis()).isEqualTo(8000);
                    var environment = context.getEnvironment();
                    assertThat(environment.getProperty("spring.data.redis.host")).isEqualTo("redis.example.internal");
                    assertThat(environment.getProperty("spring.ai.openai.chat.options.model")).isEqualTo("prod-model");
                    assertThat(environment.getProperty("spring.ai.chat.memory.redis.key-prefix"))
                            .isEqualTo("prod:memory:");
                    assertThat(environment.getProperty("app.ai.chroma.tenant-name")).isEqualTo("learning-prod");
                    assertThat(environment.getProperty("spring.autoconfigure.exclude[0]")).isNull();
                });
    }

    @Test
    void rejectsLocalAndProdTogether() {
        runner.withPropertyValues("spring.profiles.active=local,prod").run(context -> {
            assertThat(context).hasFailed();
            assertThat(context.getStartupFailure()).hasMessageContaining("请仅启用 local 或 prod");
        });
    }

    @Test
    void rejectsAnUnknownEnvironmentInsteadOfPartlyWiringStorage() {
        runner.withPropertyValues("spring.profiles.active=unknown").run(context -> {
            assertThat(context).hasFailed();
            assertThat(context.getStartupFailure()).hasMessageContaining("请仅启用 local 或 prod");
        });
    }

    @Test
    void prodRequiresAnExplicitRedisHost() {
        runner.withPropertyValues("spring.profiles.active=prod",
                "DASHSCOPE_API_KEY=test-key", "AI_CHAT_MODEL=prod-model",
                "AI_EMBEDDING_MODEL=prod-embedding", "AI_EMBEDDING_DIMENSIONS=1024",
                "CHROMA_BASE_URL=http://chroma.example.internal:8000")
                .withUserConfiguration(RedisConnectionConfig.class).run(context -> {
                    assertThat(context).hasFailed();
                    assertThat(context.getStartupFailure()).hasStackTraceContaining("REDIS_HOST");
                });
    }

    @Test
    void prodRejectsInfiniteRedisTimeouts() {
        prodRunner().withPropertyValues("REDIS_READ_TIMEOUT=0ms").run(context -> {
            assertThat(context).hasFailed();
            assertThat(context.getStartupFailure()).hasStackTraceContaining("Redis 超时必须为正毫秒数");
        });
    }

    private ApplicationContextRunner prodRunner() {
        return runner.withPropertyValues("spring.profiles.active=prod",
                "REDIS_HOST=redis.example.internal", "AI_CHAT_MODEL=prod-model",
                "DASHSCOPE_API_KEY=test-key", "AI_EMBEDDING_MODEL=prod-embedding",
                "AI_EMBEDDING_DIMENSIONS=1024", "CHROMA_BASE_URL=http://chroma.example.internal:8000")
                .withUserConfiguration(RedisConnectionConfig.class);
    }
}
