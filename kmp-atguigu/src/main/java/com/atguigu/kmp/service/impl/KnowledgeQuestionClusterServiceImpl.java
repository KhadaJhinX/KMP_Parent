package com.atguigu.kmp.service.impl;

import com.atguigu.kmp.config.KmpConfig;
import com.atguigu.kmp.constant.QuestionClusterConstants;
import com.atguigu.kmp.dto.KnowledgeFaqModels;
import com.atguigu.kmp.dto.KnowledgeQuestionClusterDto;
import com.atguigu.kmp.entity.KnowledgeQuestionCluster;
import com.atguigu.kmp.mapper.KnowledgeQuestionClusterMapper;
import com.atguigu.kmp.service.KnowledgeMilvusService;
import com.atguigu.kmp.service.KnowledgeQuestionClusterService;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.exception.ServiceException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 问题簇表，服务实现类
 */
@Slf4j
@Service
public class KnowledgeQuestionClusterServiceImpl extends ServiceImpl<KnowledgeQuestionClusterMapper, KnowledgeQuestionCluster> implements KnowledgeQuestionClusterService {
    @Autowired
    private KnowledgeMilvusService knowledgeMilvusService;
    @Qualifier("faqSearchRestClient")
    @Autowired
    private RestClient restClient;
    @Autowired
    private KmpConfig kmpConfig;

    @Override
    public TableDataInfo getPageList(KnowledgeQuestionClusterDto knowledgeQuestionClusterDto) {
        // 获取分页数据
        Long pageNum = knowledgeQuestionClusterDto.getPageNum();
        Long pageSize = knowledgeQuestionClusterDto.getPageSize();
        // 创建Page对象
        Page<KnowledgeQuestionCluster> knowledgeQuestionClusterPage = new Page<>(pageNum, pageSize);
        // 调用baseMapper中带条件查询的方法
        IPage<KnowledgeQuestionCluster> knowledgeQuestionClusterIPage = baseMapper.getPageList(knowledgeQuestionClusterPage, knowledgeQuestionClusterDto);
        // 创建TableDataInfo对象
        TableDataInfo tableDataInfo = new TableDataInfo();
        // 设置总记录数
        tableDataInfo.setTotal(knowledgeQuestionClusterIPage.getTotal());
        // 设置当前页的数据
        tableDataInfo.setRows(knowledgeQuestionClusterIPage.getRecords());
        return tableDataInfo;
    }

    @Override
    public KnowledgeQuestionCluster getDetailsById(Long id) {
        return baseMapper.getDetailsById(id);
    }

    @Transactional
    @Override
    public Map<String, Object> add(KnowledgeQuestionCluster knowledgeQuestionCluster, Long userId) {
        // 设置问题簇的状态为沉淀中
        knowledgeQuestionCluster.setStatus(QuestionClusterConstants.STATUS_ACCUMULATING);
        // 设置创建人的id
        knowledgeQuestionCluster.setCreateUserId(userId);
        // 设置最近关联的问题
        knowledgeQuestionCluster.setRecentQuestions(new ArrayList<>());
        // 调用baseMapper中的insert方法
        baseMapper.insert(knowledgeQuestionCluster);
        // 创建返回的Map
        Map<String, Object> returnMap = new HashMap<>();
        // 将问题簇存储到Milvus向量数据库中
        Boolean flag = knowledgeMilvusService.addOrUpdate(knowledgeQuestionCluster);
        // 设置返回的id
        returnMap.put("id", knowledgeQuestionCluster.getId());
        // 设置操作Milvus向量数据库的返回值
        returnMap.put("vectorSynced", flag);
        return returnMap;
    }

    @Transactional
    @Override
    public void updateQuestionCluster(KnowledgeQuestionCluster knowledgeQuestionCluster, Long userId) {
        // 设置更新人的id和更新时间
        knowledgeQuestionCluster.setUpdateUserId(userId);
        knowledgeQuestionCluster.setUpdateTime(LocalDateTime.now());
        // 调用baseMapper中根据id更新的方法
        baseMapper.updateById(knowledgeQuestionCluster);
        // 更新Milvus向量数据库
        knowledgeMilvusService.addOrUpdate(knowledgeQuestionCluster);
        // 根据主键获取数据库中的问题簇
        KnowledgeQuestionCluster dbKnowledgeQuestionCluster = baseMapper.selectById(knowledgeQuestionCluster.getId());
        // 更新ES中的FAQ
        saveOrUpdateEsFaq(dbKnowledgeQuestionCluster);
    }

    @Override
    public void deleteById(Long id, Long userId) {
        // 删除Milvus向量数据库中的数据
        knowledgeMilvusService.deleteById(id);
        // 删除数据库中的问题簇
        lambdaUpdate()
                .set(KnowledgeQuestionCluster::getIsDeleted, 1)
                .set(KnowledgeQuestionCluster::getUpdateUserId, userId)
                .set(KnowledgeQuestionCluster::getUpdateTime, LocalDateTime.now())
                .eq(KnowledgeQuestionCluster::getId, id)
                .update();

    }

    @Transactional
    @Override
    public void publish(Long id, Long userId) {
        // 1.更新问题簇的状态为已发布
        lambdaUpdate()
                .set(KnowledgeQuestionCluster::getStatus, QuestionClusterConstants.STATUS_PUBLISHED)
                .set(KnowledgeQuestionCluster::getUpdateUserId, userId)
                .set(KnowledgeQuestionCluster::getUpdateTime, LocalDateTime.now())
                .eq(KnowledgeQuestionCluster::getId, id)
                .eq(KnowledgeQuestionCluster::getStatus, QuestionClusterConstants.STATUS_PENDING)
                .update();
        // 获取问题簇
        KnowledgeQuestionCluster knowledgeQuestionCluster = baseMapper.selectById(id);
        // 2.TODO：将问题添加到ES中
        saveOrUpdateEsFaq(knowledgeQuestionCluster);
    }

    // 向ES中添加或者更新FAQ的方法
    private void saveOrUpdateEsFaq(KnowledgeQuestionCluster knowledgeQuestionCluster) {
        // 判断问题簇的状态，如果是已发布再添加
        if (Integer.valueOf(QuestionClusterConstants.STATUS_PUBLISHED).equals(knowledgeQuestionCluster.getStatus())) {
            // 创建一个Map
            Map<String, Object> paramMap = new HashMap<>();
            paramMap.put("question_cluster_id", knowledgeQuestionCluster.getId());
            paramMap.put("standard_question", knowledgeQuestionCluster.getStandardQuestion());
            // 远程调用ES添加或者更新FAQ
            restClient
                    .put()
                    .uri("/{index_name}/_doc/{question_cluster_id}", kmpConfig.getFaqSearchIndexName(), knowledgeQuestionCluster.getId())
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(paramMap)
                    .retrieve()
                    // 不需要响应体
                    .toBodilessEntity();
        }
    }

    @Transactional
    @Override
    public void unPublish(Long id, Long userId) {
        // 根据主键获取问题簇
        KnowledgeQuestionCluster knowledgeQuestionCluster = baseMapper.selectById(id);
        // 1.TODO：将问题从ES中移除
        removeEsFaq(knowledgeQuestionCluster);
        // 2.更新问题簇的状态为待发布
        lambdaUpdate()
                .set(KnowledgeQuestionCluster::getStatus, QuestionClusterConstants.STATUS_PENDING)
                .set(KnowledgeQuestionCluster::getUpdateUserId, userId)
                .set(KnowledgeQuestionCluster::getUpdateTime, LocalDateTime.now())
                .eq(KnowledgeQuestionCluster::getId, id)
                .eq(KnowledgeQuestionCluster::getStatus, QuestionClusterConstants.STATUS_PUBLISHED)
                .update();

    }

    @Override
    public List<KnowledgeFaqModels.KnowledgeFaqItem> listRecommendedFaqs(String itemName, Long userId) {
        // 调用baseMapper中根据知识单元名获取热门FAQ的方法
        List<KnowledgeQuestionCluster> clusters = baseMapper.selectRecommendedFaqs(
                itemName, QuestionClusterConstants.FAQ_RECOMMENDATION_LIMIT);
        // 将List<KnowledgeQuestionCluster>转换为List<KnowledgeFaqModels.KnowledgeFaqItem>
        List<KnowledgeFaqModels.KnowledgeFaqItem> knowledgeFaqItemList = clusters.stream().map(knowledgeQuestionCluster -> {
            // 创建KnowledgeFaqItem对象
            KnowledgeFaqModels.KnowledgeFaqItem knowledgeFaqItem = new KnowledgeFaqModels.KnowledgeFaqItem();
            // 使用BeanUtils工具类复制属性值
            BeanUtils.copyProperties(knowledgeQuestionCluster, knowledgeFaqItem);
            return knowledgeFaqItem;
        }).toList();
        // 将List<KnowledgeQuestionCluster>转换为List<Long>
        List<Long> clusterIds = clusters.stream().map(KnowledgeQuestionCluster::getId).toList();
        // 添加问题簇的曝光次数
        addExposureCount(clusterIds, userId);
        return knowledgeFaqItemList;
    }

    @Override
    public List<KnowledgeFaqModels.KnowledgeFaqItem> listSuggestedFaqs(String keyword) {
        // 字符串过短直接返回，避免意义不大的ES请求
        if (keyword.length() < QuestionClusterConstants.FAQ_SUGGESTION_MIN_LENGTH) {
            return Collections.emptyList();
        }
        // 第一段：ES全文匹配，返回按相关度排序的候选ID
        List<Long> candidateIds = searchFaqIds(
                keyword,
                QuestionClusterConstants.FAQ_SUGGESTION_LIMIT,
                QuestionClusterConstants.FAQ_SUGGESTION_MIN_SCORE
        );
        // 空候选直接返回
        if (candidateIds.isEmpty()) {
            return Collections.emptyList();
        }
        // 第二段：根据ES返回的排好序问题簇的id查收MySQL数据库获取标准问题列表
        // 根据从ES查询出的id获取问题簇列表
        List<KnowledgeQuestionCluster> knowledgeQuestionClusterList = lambdaQuery()
                .eq(KnowledgeQuestionCluster::getStatus, QuestionClusterConstants.STATUS_PUBLISHED)
                .in(KnowledgeQuestionCluster::getId, candidateIds)
                .list();
        // 创建一个Map<Long,String>
        Map<Long, String> questionClusterMap;
        if (!CollectionUtils.isEmpty(knowledgeQuestionClusterList)) {
            //将List<KnowledgeQuestionCluster>转换为Map<Long,String>
            // questionClusterMap = knowledgeQuestionClusterList.stream().collect(Collectors.toMap(
            // questionCluster -> questionCluster.getId(),
            // qustionCluster -> qustionCluster.getStandardQuestion()
            // ));
            questionClusterMap = knowledgeQuestionClusterList.stream().collect(Collectors.toMap(
                    KnowledgeQuestionCluster::getId,
                    KnowledgeQuestionCluster::getStandardQuestion
            ));
        } else {
            questionClusterMap = null;
        }
        // 创建一个返回的集合
        List<KnowledgeFaqModels.KnowledgeFaqItem> knowledgeFaqItemList = new ArrayList<>();
        // 遍历从ES中查询出来的问题的id
        candidateIds.forEach(questionClusterId -> {
            // 根据id从Map中获取问题
            String standardQuestion = questionClusterMap.get(questionClusterId);
            if (StringUtils.hasText(standardQuestion)) {
                // 创建KnowledgeFaqItem对象
                KnowledgeFaqModels.KnowledgeFaqItem knowledgeFaqItem = new KnowledgeFaqModels.KnowledgeFaqItem();
                // 设置id和问题
                knowledgeFaqItem.setId(questionClusterId);
                knowledgeFaqItem.setStandardQuestion(standardQuestion);
                // 添加到返回的集合中
                knowledgeFaqItemList.add(knowledgeFaqItem);
            }
        });
        return knowledgeFaqItemList;
    }

    @Override
    public KnowledgeFaqModels.KnowledgeFaqAnswer getFaqAnswer(Long id, Long userId, String requestId) {
        // 在数据落库之后，“发布”状态可能被别的操作破坏，所以读取时再做一次状态复核
        KnowledgeQuestionCluster cluster = this.lambdaQuery()
                .eq(KnowledgeQuestionCluster::getId, id)
                .eq(KnowledgeQuestionCluster::getStatus, QuestionClusterConstants.STATUS_PUBLISHED)
                .one();
        // 如果不存在则抛出异常
        if (cluster == null) {
            throw new ServiceException("该FAQ已失效，请刷新后重试");
        }
        // 组织返回结果
        KnowledgeFaqModels.KnowledgeFaqAnswer answer = new KnowledgeFaqModels.KnowledgeFaqAnswer();
        // 通过BeanUtils拷贝属性值
        BeanUtils.copyProperties(cluster, answer);
        try {
            // 点选累加问题簇点击次数
            boolean counted = increaseFaqClickCount(cluster.getId(), userId);
            if (!counted) {
                log.warn("FAQ点选未计数（可能刚被取消发布），userId={}，questionClusterId={}", userId, id);
            }
        } catch (RuntimeException exception) {
            // 计数是失败不回滚答案，只告警留痕
            // 计数丢了如果没有任何痕迹，长期会悄悄低估热门榜。所以不报错的前提是至少留下告警日志，让运维/老师能发现统计在漏数
            log.error("FAQ点选计数失败，userId={}，questionClusterId={}，errorType={}",
                    userId, id, exception.getClass().getSimpleName());
        }
        return answer;
    }

    // 点击FAQ累加点击次数的方法
    private boolean increaseFaqClickCount(Long id, Long userId) {
        boolean update = lambdaUpdate()
                .set(KnowledgeQuestionCluster::getUpdateUserId, userId)
                .set(KnowledgeQuestionCluster::getUpdateTime, LocalDateTime.now())
                .setSql("faq_click_count = faq_click_count + 1")
                .eq(KnowledgeQuestionCluster::getId, id)
                .update();
        return update;
    }

    // 给问题簇添加曝光次数的方法
    private void addExposureCount(List<Long> clusterIds, Long userId) {
        lambdaUpdate()
                // 设置更新的字段
                .set(KnowledgeQuestionCluster::getUpdateUserId, userId)
                .set(KnowledgeQuestionCluster::getUpdateTime, LocalDateTime.now())
                // 设置执行的SQL
                .setSql("exposure_count = exposure_count + 1")
                // 设置查询条件
                .in(KnowledgeQuestionCluster::getId, clusterIds)
                // 带条件的更新
                .update();
    }

    // 移除ES中FAQ的方法
    private void removeEsFaq(KnowledgeQuestionCluster knowledgeQuestionCluster) {
        if (Integer.valueOf(QuestionClusterConstants.STATUS_PUBLISHED).equals(knowledgeQuestionCluster.getStatus())) {
            // 远程调用ES移除FAQ
            restClient
                    .delete()
                    .uri("/{index_name}/_doc/{question_id}", kmpConfig.getFaqSearchIndexName(), knowledgeQuestionCluster.getId())
                    .retrieve()
                    .toBodilessEntity();
        }
    }

    // 调用ES查询匹配的文档的id
    public List<Long> searchFaqIds(String keyword, int limit, double minScore) {
        // 组织ES的请求对象
        // Map<String, Object> matchOptions = new HashMap<>();
        // matchOptions.put("query", keyword);
        Map<String, Object> match = new HashMap<>();
        match.put("standard_question", keyword);
        Map<String, Object> query = new HashMap<>();
        query.put("match", match);
        Map<String, Object> requestBody = new HashMap<>();
        requestBody.put("size", limit);
        requestBody.put("_source", List.of("question_cluster_id"));
        requestBody.put("min_score", minScore);
        requestBody.put("query", query);
        Map response = restClient
                .post()
                .uri("/{indexName}/_search", kmpConfig.getFaqSearchIndexName())
                .contentType(MediaType.APPLICATION_JSON)
                .body(requestBody)
                .retrieve()
                .body(Map.class);
        Map<String, Object> hitsContainer = (Map<String, Object>) response.get("hits");
        List<Map<String, Object>> hits = (List<Map<String, Object>>) hitsContainer.get("hits");
        List<Long> questionClusterIds = new ArrayList<>();
        for (Map<String, Object> hit : hits) {
            Map<String, Object> source = (Map<String, Object>) hit.get("_source");
            Number id = (Number) source.get("question_cluster_id");
            if (id == null) {
                continue;
            }
            long clusterId = id.longValue();
            if (!questionClusterIds.contains(clusterId)) {
                questionClusterIds.add(clusterId);
            }
        }
        return questionClusterIds;
    }
}