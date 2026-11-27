package com.atguigu.kmp.config;

import lombok.Data;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.SpringBootConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.web.client.RestClient;

import java.time.Duration;

@Data
@EnableScheduling // 开启Spring的定时任务
@SpringBootConfiguration
public class KmpConfig {
    @Value("${kmp.knowledge-import.poll-interval-ms:5000}")
    private long knowledgeImportPollIntervalMs;
    @Value("${kmp.knowledge-import.batch-size:100}")
    private int knowledgeImportBatchSize;
    @Value("${kmp.knowledge-import.pending-expire-minutes:30}")
    private long knowledgeImportPendingExpireMinutes;
    @Value("${kmp.knowledge-system.base-url}")
    private String knowledgeSystemBaseUrl;
    @Value("${kmp.knowledge-system.base-query-url}")
    private String knowledgeSystemQueryBaseUrl;
    @Value("${kmp.knowledge-system.connect-timeout}")
    private Duration knowledgeSystemConnectTimeout;
    @Value("${kmp.knowledge-system.read-timeout}")
    private Duration knowledgeSystemReadTimeout;

    /**
     * RestClient客户端：调用知识库导入接口
     */
    @Bean("knowledgeSystemRestClient")
    public RestClient knowledgeSystemRestImportClient() {
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(knowledgeSystemConnectTimeout);
        requestFactory.setReadTimeout(knowledgeSystemReadTimeout);
        return RestClient
                .builder()
                .requestFactory(requestFactory)
                .baseUrl(knowledgeSystemBaseUrl)
                .build();
    }

    /**
     * RestClient客户端：调用知识库导入接口
     */
    @Bean("knowledgeSystemRestQueryClient")
    public RestClient knowledgeSystemRestClient() {
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(knowledgeSystemConnectTimeout);
        requestFactory.setReadTimeout(knowledgeSystemReadTimeout);
        return RestClient
                .builder()
                .requestFactory(requestFactory)
                .baseUrl(knowledgeSystemQueryBaseUrl)
                .build();
    }

    @Value("${kmp.qwen.base-url}")
    private String qwenBaseUrl;
    @Value("${kmp.qwen.connect-timeout}")
    private Duration qwenConnectTimeout;
    @Value("${kmp.qwen.read-timeout}")
    private Duration qwenReadTimeout;

    /**
     * 百炼REST客户端统一使用五秒连接、二十秒读取超时
     */
    @Bean("qwenRestClient")
    public RestClient qwenRestClient() {
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(qwenConnectTimeout);
        requestFactory.setReadTimeout(qwenReadTimeout);
        return RestClient
                .builder()
                .requestFactory(requestFactory)
                .baseUrl(qwenBaseUrl)
                .build();
    }

    /**
     * FAQ Elasticsearch基础地址
     */
    @Value("${kmp.faq-search.base-url}")
    private String faqSearchBaseUrl;
    /**
     * FAQ Elasticsearch索引名称
     */
    @Value("${kmp.faq-search.index-name}")
    private String faqSearchIndexName;
    /**
     * FAQ Elasticsearch HTTP连接超时
     */
    @Value("${kmp.faq-search.connect-timeout}")
    private Duration faqSearchConnectTimeout;
    /**
     * FAQ Elasticsearch HTTP读取超时
     */
    @Value("${kmp.faq-search.read-timeout}")
    private Duration faqSearchReadTimeout;

    /**
     * 创建 FAQ Elasticsearch客户端
     */
    @Bean("faqSearchRestClient")
    public RestClient faqSearchRestClient() {
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(faqSearchConnectTimeout);
        requestFactory.setReadTimeout(faqSearchReadTimeout);
        return RestClient
                .builder()
                .requestFactory(requestFactory)
                .baseUrl(faqSearchBaseUrl)
                .build();
    }
}