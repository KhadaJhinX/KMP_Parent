package com.atguigu.kmp.service;

import com.atguigu.kmp.entity.KnowledgeQueryLog;
import com.baomidou.mybatisplus.spring.service.IService;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 直接知识查询日志表，服务类
 */
public interface KnowledgeQueryLogService extends IService<KnowledgeQueryLog> {
    /**
     * 获取待检测的问题的方法
     */
    List<KnowledgeQueryLog> findPendingQuestions(LocalDateTime rangeEndTime);
}