package com.atguigu.kmp.service;

import com.atguigu.kmp.entity.KnowledgeQuestionCluster;

import java.util.List;

public interface KnowledgeMilvusService {
    // 向Milvus向量数据库中保存或者更新
    Boolean addOrUpdate(KnowledgeQuestionCluster knowledgeQuestionCluster);

    // 根据问题簇id删除Milvus中的数据
    void deleteById(Long id);

    /**
     * 按知识单元ID和规范名称双重过滤召回候选
     */
    List<KnowledgeQuestionCluster> searchCandidates(
            String rewrittenQuestion, String itemName, Long knowledgeUnitId, int topK);
}