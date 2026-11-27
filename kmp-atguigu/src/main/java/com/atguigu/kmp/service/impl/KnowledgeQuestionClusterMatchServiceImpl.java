package com.atguigu.kmp.service.impl;

import com.atguigu.kmp.client.KnowledgeQwenRerankerClient;
import com.atguigu.kmp.constant.KnowledgeQueryConstants;
import com.atguigu.kmp.constant.KnowledgeQuestionClusterCheckConstants;
import com.atguigu.kmp.constant.QuestionClusterConstants;
import com.atguigu.kmp.dto.KnowledgeQwenRerankerModels;
import com.atguigu.kmp.dto.KnowledgeRecentQuestion;
import com.atguigu.kmp.entity.KnowledgeQueryLog;
import com.atguigu.kmp.entity.KnowledgeQuestionCluster;
import com.atguigu.kmp.entity.KnowledgeUnit;
import com.atguigu.kmp.service.*;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.ruoyi.common.exception.ServiceException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 单题问题簇三层判断、关联和建簇实现
 */
@Slf4j
@Service
public class KnowledgeQuestionClusterMatchServiceImpl
        implements KnowledgeQuestionClusterMatchService {
    @Autowired
    private KnowledgeQueryLogService queryLogService;
    @Autowired
    private KnowledgeQuestionClusterService questionClusterService;
    @Autowired
    private KnowledgeUnitService knowledgeUnitService;
    @Autowired
    private KnowledgeMilvusService vectorService;
    @Autowired
    private KnowledgeQwenRerankerClient rerankerClient;
    @Autowired
    private KnowledgeQuestionClusterSemanticService semanticService;
    @Value("${kmp.question-cluster-check.candidate-top-k}")
    private int candidateTopK;
    @Value("${kmp.question-cluster-check.high-score}")
    private BigDecimal highScore;
    @Value("${kmp.question-cluster-check.medium-score}")
    private BigDecimal mediumScore;
    @Value("${kmp.question-cluster-check.pending-count}")
    private long pendingCount;

    @Override
    public int matchQuestion(Long taskId, KnowledgeQueryLog question, Long operatorUserId) {
        String rewrittenQuestion = question.getRewirttenQuery().trim();
        log.info("======[问题簇检测][单题开始]taskId={}，questionId={}======", taskId, question.getId());
        // 幂等性
        // 已保存问题簇ID表示上次仅向量写入失败，本次直接补写，禁止重复建簇
        if (question.getQuestionClusterId() != null) {
            // 读取原问题簇并补写向量
            KnowledgeQuestionCluster retryCluster = questionClusterService.getById(question.getQuestionClusterId());
            if (retryCluster == null) {
                throw new ServiceException("待补写向量的问题簇不存在");
            }
            log.info("[问题簇检测][恢复处理]复用已创建问题簇并补写向量，questionId={}，questionClusterId={}", question.getId(), retryCluster.getId());
            // 插入或者更新Milvus向量数据库
            vectorService.addOrUpdate(retryCluster);
            completeQuestion(question, retryCluster.getId());
            logSingleResult(taskId, question.getId(), "补写向量并完成", retryCluster.getId());
            return KnowledgeQuestionClusterCheckConstants.ACTION_CREATED;
        }
        // 获取识别的主题名
        List<String> itemNames = question.getItemNames();
        // 第一层：只接受唯一知识单元，多知识单元问题不适合自动归簇
        // 问题簇在数据模型上只能挂一个知识单元
        if (itemNames.size() > 1) {
            question.setClusterCheckStatus(KnowledgeQuestionClusterCheckConstants.CHECK_SKIPPED);
            question.setUpdateTime(LocalDateTime.now());
            queryLogService.updateById(question);
            log.info("[问题簇检测][第一层：知识单元判断]结果=跳过，questionId={}，有效知识单元数量={}",
                    question.getId(), itemNames.size());
            // 打印结果日志
            logSingleResult(taskId, question.getId(), "跳过多知识单元问题", null);
            return KnowledgeQuestionClusterCheckConstants.ACTION_SKIPPED;
        }
        String submittedItemName = itemNames.get(0).trim();
        // 根据识别的主题名查询知识单元列表
        List<KnowledgeUnit> units = knowledgeUnitService.list(
                new LambdaQueryWrapper<KnowledgeUnit>()
                        .eq(KnowledgeUnit::getKnowledgeUnitName, submittedItemName)
                        // LIMIT 2是一个“唯一性探针”——只取2条就够区分“有没有重名”，而且能顺带把要用的数据拿到
                        .last("LIMIT 2")
        );
        if (units.size() != 1) {
            throw new ServiceException("知识单元名称无法唯一匹配");
        }
        KnowledgeUnit unit = units.get(0);
        log.info("[问题簇检测][第一层：知识单元判断]结果=通过，questionId={}，knowledgeUnitId={}，itemName={}",
                question.getId(), unit.getId(), unit.getKnowledgeUnitName());
        // 计算问题的统计信息（该问题对用户有帮助还是无帮助）
        QuestionMetricDeltas metricDeltas = this.resolveQuestionMetricDeltas(question);
        // 获取当前知识单元下的所有问题簇
        List<KnowledgeQuestionCluster> activeClusters = questionClusterService.list(
                new LambdaQueryWrapper<KnowledgeQuestionCluster>()
                        .eq(KnowledgeQuestionCluster::getKnowledgeUnitId, unit.getId())
                        .orderByAsc(KnowledgeQuestionCluster::getId));
        // 当前知识单元没有历史问题簇时，没有必要调用任何模型
        if (activeClusters.isEmpty()) {
            log.info("[问题簇检测][第二层：候选判断]当前知识单元没有问题簇，直接新建，questionId={}",
                    question.getId());
            Long clusterId = this.createCluster(question, unit, operatorUserId, metricDeltas);
            logSingleResult(taskId, question.getId(), "新建问题簇", clusterId);
            return KnowledgeQuestionClusterCheckConstants.ACTION_CREATED;
        }
        // 获取候选对象，查询Milvus向量数据库，会调用千问嵌入模型
        List<KnowledgeQuestionCluster> candidates = vectorService.searchCandidates(
                rewrittenQuestion, unit.getKnowledgeUnitName().trim(), unit.getId(), candidateTopK
        );
        log.info("[问题簇检测][第二层：向量召回]questionId={}，有效候选数量={}，TopK={}",
                question.getId(), candidates.size(), candidateTopK);
        // 向量库无有效候选时按新问题处理，避免引入失败明细和人工重试
        if (candidates.isEmpty()) {
            Long clusterId = createCluster(question, unit, operatorUserId, metricDeltas);
            log.info("[问题簇检测][第二层：候选判断]结果=无候选，新建问题簇，questionId={}，questionClusterId={}",
                    question.getId(), clusterId);
            logSingleResult(taskId, question.getId(), "新建问题簇", clusterId);
            return KnowledgeQuestionClusterCheckConstants.ACTION_CREATED;
        }
        // 调用千问重排序的模型
        List<KnowledgeQwenRerankerModels.RankedCandidate> ranked = rerankerClient
                .rerank(rewrittenQuestion, candidates);
        KnowledgeQwenRerankerModels.RankedCandidate first = ranked.get(0);
        BigDecimal firstScore = first.getScore();
        log.info("[问题簇检测][第二层：重排判断]questionId={}，第一候选ID={}，得分={}，高分阈值={}，中分阈值={}",
                question.getId(), first.getCandidate().getId(), firstScore, highScore, mediumScore);
        // 高分直接关联，低分直接建簇，只有中间灰区才进入第三层LLM判断
        if (firstScore.compareTo(highScore) >= 0) {
            Long clusterId = associateCluster(first.getCandidate(), question, operatorUserId, metricDeltas);
            log.info("[问题簇检测][第二层：重排判断]结果=高分直接关联，questionId={}，questionClusterId={}",
                    question.getId(), clusterId);
            logSingleResult(taskId, question.getId(), "关联已有问题簇", clusterId);
            return KnowledgeQuestionClusterCheckConstants.ACTION_MATCHED;
        }
        if (firstScore.compareTo(mediumScore) < 0) {
            Long clusterId = createCluster(question, unit, operatorUserId, metricDeltas);
            log.info("[问题簇检测][第二层：重排判断]结果=低分新建，questionId={}，questionClusterId={}",
                    question.getId(), clusterId);
            logSingleResult(taskId, question.getId(), "新建问题簇", clusterId);
            return KnowledgeQuestionClusterCheckConstants.ACTION_CREATED;
        }
        // 让大模型当“终审裁判”，判断这个新问题和重排第一名的候选簇到底是不是同一件事，以决定是关联旧簇还是新建簇
        boolean matched = semanticService.shouldMatch(rewrittenQuestion, first.getCandidate());
        if (matched) {
            Long clusterId = associateCluster(first.getCandidate(), question, operatorUserId, metricDeltas);
            logSingleResult(taskId, question.getId(), "LLM 判断后关联", clusterId);
            return KnowledgeQuestionClusterCheckConstants.ACTION_MATCHED;
        }
        Long clusterId = createCluster(question, unit, operatorUserId, metricDeltas);
        logSingleResult(taskId, question.getId(), "LLM 判断后新建", clusterId);
        return KnowledgeQuestionClusterCheckConstants.ACTION_CREATED;
    }

    /**
     * 新建问题簇，先保存ID再写入向量，失败后可在下个批次原位补写
     */
    private Long createCluster(KnowledgeQueryLog question, KnowledgeUnit unit,
                               Long operatorUserId, QuestionMetricDeltas metricDeltas) {
        String rewrittenQuestion = question.getRewirttenQuery().trim();
        if (rewrittenQuestion.length() > QuestionClusterConstants.MAX_QUESTION_LENGTH) {
            throw new ServiceException("新建问题簇的标准问题不能超过200个字符");
        }
        KnowledgeQuestionCluster cluster = new KnowledgeQuestionCluster();
        cluster.setStandardQuestion(rewrittenQuestion);
        cluster.setStandardAnswer(null);
        cluster.setKnowledgeUnitId(unit.getId());
        cluster.setKnowledgeGroupId(unit.getKnowledgeGroupId());
        cluster.setStatus(QuestionClusterConstants.STATUS_ACCUMULATING);
        cluster.setAssociationCount(1L);
        cluster.setFaqClickCount(0L);
        cluster.setExposureCount(0L);
        cluster.setHelpfulCount((long) metricDeltas.helpfulDelta());
        cluster.setUnhelpfulCount((long) metricDeltas.unhelpfulDelta());
        cluster.setRefusalCount((long) metricDeltas.refusalDelta());
        cluster.setRecentQuestions(List.of(this.toRecentQuestion(question)));
        cluster.setCreateUserId(operatorUserId);
        cluster.setCreateTime(LocalDateTime.now());
        cluster.setIsDeleted(0);
        questionClusterService.save(cluster);
        // 将问题和刚创建的问题簇的id关联，并存储
        question.setQuestionClusterId(cluster.getId());
        question.setUpdateTime(LocalDateTime.now());
        queryLogService.updateById(question);
        // 生成当前问题的向量
        vectorService.addOrUpdate(cluster);
        // 设置当前问题日志的检测状态为“完成”
        completeQuestion(question, cluster.getId());
        return cluster.getId();
    }

    /**
     * 串行累计已有问题簇，并把查询日志标记为已完成
     */
    private Long associateCluster(KnowledgeQuestionCluster candidate, KnowledgeQueryLog question,
                                  Long operatorUserId, QuestionMetricDeltas metricDeltas) {
        KnowledgeQuestionCluster current = questionClusterService.getById(candidate.getId());
        if (current == null) {
            throw new ServiceException("候选问题簇已失效");
        }
        List<KnowledgeRecentQuestion> recentQuestions = new ArrayList<>(current.getRecentQuestions() == null
                ? List.of() : current.getRecentQuestions());
        recentQuestions.removeIf(item -> question.getId().toString().equals(item.getQuestionId()));
        recentQuestions.add(0, toRecentQuestion(question));
        if (recentQuestions.size() > 10) {
            recentQuestions = new ArrayList<>(recentQuestions.subList(0, 10));
        }
        long newCount = valueOrZero(current.getAssociationCount()) + 1;
        current.setAssociationCount(newCount);
        current.setHelpfulCount(valueOrZero(current.getHelpfulCount()) + metricDeltas.helpfulDelta());
        current.setUnhelpfulCount(valueOrZero(current.getUnhelpfulCount()) + metricDeltas.unhelpfulDelta());
        current.setRefusalCount(valueOrZero(current.getRefusalCount()) + metricDeltas.refusalDelta());
        current.setRecentQuestions(recentQuestions);
        // 串行任务不再使用旧值CAS，达到累计阈值时直接转为待发布
        if (newCount >= pendingCount
                && Integer.valueOf(QuestionClusterConstants.STATUS_ACCUMULATING).equals(current.getStatus())) {
            current.setStatus(QuestionClusterConstants.STATUS_PENDING);
        }
        current.setUpdateUserId(operatorUserId);
        current.setUpdateTime(LocalDateTime.now());
        questionClusterService.updateById(current);
        completeQuestion(question, current.getId());
        return current.getId();
    }

    /**
     * 将查询日志标记为已完成并保存问题簇ID
     */
    private void completeQuestion(KnowledgeQueryLog question, Long clusterId) {
        question.setClusterCheckStatus(KnowledgeQuestionClusterCheckConstants.CHECK_COMPLETED);
        question.setQuestionClusterId(clusterId);
        question.setUpdateTime(LocalDateTime.now());
        queryLogService.updateById(question);
    }

    /**
     * 将查询日志转换为最近关联问题快照
     */
    private KnowledgeRecentQuestion toRecentQuestion(KnowledgeQueryLog question) {
        KnowledgeRecentQuestion recentQuestion = new KnowledgeRecentQuestion();
        recentQuestion.setQuestionId(question.getId().toString());
        recentQuestion.setRewrittenQuestion(question.getRewirttenQuery().trim());
        recentQuestion.setQuestionTime(question.getRequestStartTime());
        return recentQuestion;
    }

    /**
     * 根据反馈状态和回答类型计算三个累计增量
     */
    private QuestionMetricDeltas resolveQuestionMetricDeltas(KnowledgeQueryLog question) {
        // 有帮助
        int helpfulDelta = Integer.valueOf(KnowledgeQueryConstants.FEEDBACK_HELPFUL)
                .equals(question.getFeedbackStatus()) ? 1 : 0;
        // 没帮助
        int unhelpfulDelta = Integer.valueOf(KnowledgeQueryConstants.FEEDBACK_UNHELPFUL)
                .equals(question.getFeedbackStatus()) ? 1 : 0;
        // 拒绝回答（资料缺失）
        // 这个字段的真正用途，是帮运营回答一个问题：“哪些问题很多人在问，但是我们的知识库答不上来？”——答案就是“该去补文档了”
        int refusalDelta = Integer.valueOf(KnowledgeQueryConstants.ANSWER_TYPE_MISSING)
                .equals(question.getAnswerType()) ? 1 : 0;
        return new QuestionMetricDeltas(helpfulDelta, unhelpfulDelta, refusalDelta);
    }

    /**
     * 将可能为空的累计值转换为零
     */
    private long valueOrZero(Long value) {
        return value == null ? 0L : value;
    }

    /**
     * 显著打印单题最终动作
     */
    private void logSingleResult(Long taskId, Long questionId, String result, Long clusterId) {
        log.info("======[问题簇检测][单题完成]taskId={}，questionId={}，结果={}，questionClusterId={}======",
                taskId, questionId, result, clusterId);
    }

    /**
     * 单个问题对问题簇三个统计字段的增量
     */
    // 这是一个Java的record（记录类），用于封装三个统计字段的增量
    private record QuestionMetricDeltas(int helpfulDelta, int unhelpfulDelta, int refusalDelta) {
    }
}