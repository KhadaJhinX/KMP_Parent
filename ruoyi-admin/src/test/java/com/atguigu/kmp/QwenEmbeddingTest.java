package com.atguigu.kmp;

import com.atguigu.kmp.client.KnowledgeQwenEmbeddingClient;
import com.ruoyi.RuoYiApplication;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@Tag("integration")
@SpringBootTest(classes = RuoYiApplication.class)
public class QwenEmbeddingTest {
    @Autowired
    private KnowledgeQwenEmbeddingClient knowledgeQwenEmbeddingClient;

    /**
     * 测试生成稠密向量
     */
    @Test
    public void testEmbedding() {
        float[] embed = knowledgeQwenEmbeddingClient.embed("你好，千问");
        System.out.println("稠密向量的维度是：" + embed.length);
        System.out.println("稠密向量是：" + embed);
    }
}