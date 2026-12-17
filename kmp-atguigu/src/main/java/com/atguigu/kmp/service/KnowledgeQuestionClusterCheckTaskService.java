package com.atguigu.kmp.service;

import com.atguigu.kmp.entity.KnowledgeQuestionClusterCheckTask;
import com.baomidou.mybatisplus.spring.service.IService;

/**
 * 问题簇检测任务表，服务类
 */
public interface KnowledgeQuestionClusterCheckTaskService extends IService<KnowledgeQuestionClusterCheckTask> {
    /**
     * 手动创建检测任务
     */
    Long createManualTask(Long userId);

    /**
     * 自动创建检测任务
     */
    void createAutoTask();

    /**
     * 让线程池中的线程异步执行任务的方法
     */
    void executeTask(Long taskId);
}