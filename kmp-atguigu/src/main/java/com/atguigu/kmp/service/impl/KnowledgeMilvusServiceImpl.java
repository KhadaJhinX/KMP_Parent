package com.atguigu.kmp.service.impl;

import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson2.JSONArray;
import com.atguigu.kmp.client.KnowledgeMilvusClient;
import com.atguigu.kmp.client.KnowledgeQwenEmbeddingClient;
import com.atguigu.kmp.entity.KnowledgeQuestionCluster;
import com.atguigu.kmp.entity.KnowledgeUnit;
import com.atguigu.kmp.mapper.KnowledgeUnitMapper;
import com.atguigu.kmp.service.KnowledgeMilvusService;
import com.atguigu.kmp.service.KnowledgeQuestionClusterService;
import com.atguigu.kmp.service.KnowledgeUnitService;
import com.ruoyi.common.exception.ServiceException;
import io.milvus.client.MilvusServiceClient;
import io.milvus.grpc.MutationResult;
import io.milvus.grpc.SearchResults;
import io.milvus.param.MetricType;
import io.milvus.param.R;
import io.milvus.param.dml.SearchParam;
import io.milvus.param.dml.UpsertParam;
import io.milvus.param.highlevel.dml.DeleteIdsParam;
import io.milvus.response.SearchResultsWrapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;

import java.util.*;

@Slf4j
@Service
public class KnowledgeMilvusServiceImpl implements KnowledgeMilvusService {
    @Autowired
    private KnowledgeMilvusClient knowledgeMilvusClient;
    @Autowired
    private KnowledgeQwenEmbeddingClient knowledgeQwenEmbeddingClient;
    @Autowired
    private MilvusServiceClient milvusServiceClient;
    @Autowired
    private KnowledgeUnitMapper knowledgeUnitMapper;
    @Autowired
    private KnowledgeUnitService knowledgeUnitService;

    @Override
    public Boolean addOrUpdate(KnowledgeQuestionCluster knowledgeQuestionCluster) {
        // 获取知识单元的id和名称
        Long knowledgeUnitId = knowledgeQuestionCluster.getKnowledgeUnitId();
        String knowledgeUnitName = knowledgeUnitMapper.selectById(knowledgeUnitId).getKnowledgeUnitName();
        // 创建JSON Object对象并设置字段
        JSONObject row = new JSONObject();
        row.put("question_cluster_id", knowledgeQuestionCluster.getId());
        row.put("knowledge_unit_id", knowledgeUnitId);
        row.put("item_name", knowledgeUnitName);
        // 调用千问嵌入模型将知识单元名称转换为稠密向量
        float[] embedding = knowledgeQwenEmbeddingClient.embed(knowledgeUnitName);
        JSONArray vector = new JSONArray();
        for (float value : embedding) {
            vector.add(value);
        }
        row.put("embedding", vector);
        // 向Milvus中保存或者更新数据
        R<MutationResult> upsert = milvusServiceClient.upsert(
                UpsertParam
                        .newBuilder()
                        .withCollectionName(knowledgeMilvusClient.getCollectionName())
                        .withRows(Collections.singletonList(row))
                        .build()
        );
        // 获取Ack
        return upsert.getData().getAcknowledged();
    }

    @Override
    public void deleteById(Long id) {
        milvusServiceClient.delete(
                DeleteIdsParam.newBuilder()
                        .withCollectionName(knowledgeMilvusClient.getCollectionName())
                        .withPrimaryIds(Collections.singletonList(id))
                        .build());
    }

    @Autowired
    @Lazy // 解决循环引用的问题
    private KnowledgeQuestionClusterService knowledgeQuestionClusterService;
    @Value("${kmp.milvus.embedding-dimension}")
    private int embeddingDimension;

    @Override
    public List<KnowledgeQuestionCluster> searchCandidates(
            String rewrittenQuestion, String itemName, Long knowledgeUnitId, int topK
    ) {
        KnowledgeUnit unit = knowledgeUnitService.getById(knowledgeUnitId);
        if (unit == null || unit.getKnowledgeUnitName() == null
                || !unit.getKnowledgeUnitName().trim().equals(itemName == null ? null : itemName.trim())) {
            throw new ServiceException("知识单元名称与归属不一致");
        }
        float[] embedding = knowledgeQwenEmbeddingClient.embed(rewrittenQuestion);
        List<Float> vector = new ArrayList<>(embeddingDimension);
        // Milvus SDK的搜索向量使用装箱List，维度必须保持固定
        for (float value : embedding) {
            // 自动装箱
            vector.add(value);
        }
        // id：必填的唯一条件
        // item_name：它的真实身份是“复核断言”
        // 相当于：我不仅要求这些向量属于这个单元，还要求它们当初写入时记录的名字和现在我说的这个名字对得上
        String expression = "knowledge_unit_id==" + knowledgeUnitId;
        R<SearchResults> response;
        try {
            response = milvusServiceClient.search(
                    SearchParam
                            .newBuilder()
                            .withCollectionName(knowledgeMilvusClient.getCollectionName())
                            .withVectorFieldName("embedding")
                            .withMetricType(MetricType.COSINE)
                            .withTopK(topK)
                            .withExpr(expression)
                            // 只需要返回问题簇ID
                            .withOutFields(Collections.singletonList("question_cluster_id"))
                            // 将vector交给Milvus，做相似度比对
                            // Milvus，拿这个向量（这个问题），去库里找出和它最像的前TopK个问题簇
                            .withVectors(Collections.singletonList(vector))
                            .build()
            );
        } catch (RuntimeException exception) {
            throw new ServiceException("问题簇向量召回失败");
        }
        // 从Milvus响应里取出查询向量的比对结果（ID+分数的榜单）
        List<SearchResultsWrapper.IDScore> idScores =
                new SearchResultsWrapper(response.getData().getResults()).getIDScore(0);
        // 一个候选都没召回，返回空列表
        if (idScores == null || idScores.isEmpty()) {
            return Collections.emptyList();
        }
        // 和用户问题最相关的问题簇的前10名
        // 只留ID，按相似度从高到低排好序
        List<Long> candidateIds = idScores.stream().map(SearchResultsWrapper.IDScore::getLongID).toList();
        // 拿这批ID去MySQL查回完整的问题簇记录
        List<KnowledgeQuestionCluster> clusters = knowledgeQuestionClusterService.listByIds(candidateIds);
        // 建ID到问题簇的查找表
        Map<Long, KnowledgeQuestionCluster> clusterMap = new HashMap<>();
        // MySQL是归属与有效性的事实来源，Milvus脏数据在此被忽略
        for (KnowledgeQuestionCluster cluster : clusters) {
            // 归属对不上的（已被删/已改到别的单元）丢弃
            if (Objects.equals(knowledgeUnitId, cluster.getKnowledgeUnitId())) {
                // 只把校验通过的放进查找表
                clusterMap.put(cluster.getId(), cluster);
            }
        }
        // 按Milvus的相似度顺序回排有效结果，查不到的（null）跳过
        List<KnowledgeQuestionCluster> ordered = candidateIds.stream()
                .map(clusterMap::get).filter(Objects::nonNull).toList();
        // 记录召回数量与有效数量的对比，便于发现向量库脏数据
        log.debug("完成问题簇向量召回，knowledgeUnitId={}，milvusCount={}，validCount={}",
                knowledgeUnitId, candidateIds.size(), ordered.size());
        // 返回最终候选列表
        return ordered;
    }
}