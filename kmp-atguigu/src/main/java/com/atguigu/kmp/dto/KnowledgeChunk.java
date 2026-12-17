package com.atguigu.kmp.dto;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

import java.io.Serializable;

/**
 * 外部知识库切片契约
 * 该对象不映射平台数据表
 */
@Data
@JsonInclude(JsonInclude.Include.NON_NULL)
public class KnowledgeChunk implements Serializable {
    private static final long serialVersionUID = 1L;
    /**
     * 切片ID
     */
    @JsonProperty("chunk_id")
    private String chunkId;
    /**
     * 外部文档ID，从知识单元读取
     */
    @JsonProperty("document_id")
    private String documentId;
    @JsonProperty("chunk_order") // JSON正式字段名（下划线），控制输入与输出两个方向
    @JsonAlias("chunkOrder")    // 接收时的兼容别名（驼峰），仅用于入参反序列化
    private Long chunkOrder;
    /**
     * 切片标题
     */
    private String title;
    /**
     * 切片父标题
     */
    @JsonProperty("parent_title") // 输出时前端需要的是下划线格式
    @JsonAlias("parentTitle") // 输出时前端需要的是驼峰格式
    private String parentTitle;
    /**
     * 切片完整正文
     */
    // @JsonProperty("content")
    private String content;
    /**
     * 外部服务计算的正文长度
     */
    @JsonProperty("content_length")
    private Long contentLength;
    /**
     * 变更后的文档切片数
     */
    @JsonProperty("chunk_count")
    private Long chunkCount;
    /**
     * 变更后的文档文本总长度
     */
    @JsonProperty("total_text_length")
    private Long totalTextLength;
}