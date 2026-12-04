package com.feng.springailearning;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.ai.chat.memory.repository.redis.RedisChatMemoryRepository;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationContext;
import org.springframework.ai.chat.memory.ChatMemoryRepository;
import org.springframework.ai.rag.advisor.RetrievalAugmentationAdvisor;
import redis.clients.jedis.RedisClient;

import static org.assertj.core.api.Assertions.assertThat;

@ActiveProfiles("prod")
@SpringBootTest(properties = {
        "DASHSCOPE_API_KEY=test-only-key", "AI_CHAT_MODEL=test-model",
        "AI_EMBEDDING_MODEL=test-embedding", "AI_EMBEDDING_DIMENSIONS=1024",
        "REDIS_HOST=127.0.0.1", "CHROMA_BASE_URL=http://127.0.0.1:18000"
})
class SpringAiDemoApplicationTests {

    @Autowired
    ApplicationContext context;

    @MockitoBean(name = "knowledgeVectorStore")
    VectorStore knowledgeVectorStore;

    @MockitoBean(name = "memoryVectorStore")
    VectorStore memoryVectorStore;

    @MockitoBean
    RedisChatMemoryRepository redisChatMemoryRepository;

    @MockitoBean
    EmbeddingModel embeddingModel;

    @Test
    void contextLoads() {
        assertThat(context.getBeansOfType(ChatMemoryRepository.class)).hasSize(1);
        assertThat(context.getBean(ChatMemoryRepository.class)).isSameAs(redisChatMemoryRepository);
        assertThat(context.getBeansOfType(RedisClient.class)).containsOnlyKeys("jedisClient");
        assertThat(context.getBeansOfType(RetrievalAugmentationAdvisor.class)).hasSize(1);
    }
}
