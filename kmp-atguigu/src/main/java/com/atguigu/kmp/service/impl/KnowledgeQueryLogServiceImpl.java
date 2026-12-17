package com.atguigu.kmp.service.impl;

import com.atguigu.kmp.constant.KnowledgeQuestionClusterCheckConstants;
import com.atguigu.kmp.entity.KnowledgeQueryLog;
import com.atguigu.kmp.mapper.KnowledgeQueryLogMapper;
import com.atguigu.kmp.service.KnowledgeQueryLogService;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 直接知识查询日志表，服务实现类
 */
@Slf4j
@Service
public class KnowledgeQueryLogServiceImpl extends ServiceImpl<KnowledgeQueryLogMapper, KnowledgeQueryLog> implements KnowledgeQueryLogService {
    @Override
    public List<KnowledgeQueryLog> findPendingQuestions(LocalDateTime rangeEndTime) {
        log.info("开始读取待检测问题，rangeEnd={}", rangeEndTime);
        List<KnowledgeQueryLog> questions = lambdaQuery()
                // 查询查询日志表中请求开始时间小于当前时间的记录
                .lt(KnowledgeQueryLog::getRequestStartTime, rangeEndTime)
                // 查询查日志表中问题簇是待检测状态的记录
                .eq(KnowledgeQueryLog::getClusterCheckStatus, KnowledgeQuestionClusterCheckConstants.CHECK_PENDING)
                // 重写问题不能为空
                .apply("CHAR_LENGTH(TRIM(rewirtten_query)) > 0")
                // 掌柜智库中识别的主题名，即智能体中台中的知识单元的名称不能为空
                .apply("JSON_LENGTH(item_names) > 0")
                // 先按照请求开始的时间升序排，再按照id升序排，保证先到先处理
                .orderByAsc(KnowledgeQueryLog::getRequestStartTime, KnowledgeQueryLog::getId)
                .list();
        log.info("待检测问题读取完成，count={}", questions.size());
        return questions;
    }
}