package com.feng.springailearning.config;

import org.springframework.beans.factory.config.BeanFactoryPostProcessor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.util.Assert;

@Configuration(proxyBeanMethods = false)
public class ProfileSelectionConfig {

    /** 在实例化存储客户端之前检查，避免 local,prod 同时启用导致混合装配。 */
    @Bean
    public static BeanFactoryPostProcessor validateSelectedProfile(Environment environment) {
        return beanFactory -> {
            boolean local = environment.acceptsProfiles(Profiles.of("local"));
            boolean prod = environment.acceptsProfiles(Profiles.of("prod"));
            Assert.state(local != prod, "请仅启用 local 或 prod 中的一个 Profile，不能同时启用或全部禁用");
            if (prod) {
                // 属性绑定对 String 可能保留未解析的 ${...}，必须在连接客户端之前严格解析。
                for (String property : new String[] { "spring.ai.openai.api-key",
                        "spring.ai.openai.chat.options.model", "spring.ai.openai.embedding.options.model",
                        "spring.ai.openai.embedding.dimensions", "spring.data.redis.host", "app.ai.chroma.base-url" }) {
                    String value = environment.getProperty(property);
                    Assert.hasText(value, "prod 必须配置 " + property);
                    environment.resolveRequiredPlaceholders(value);
                }
            }
        };
    }
}
