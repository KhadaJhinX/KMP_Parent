package com.atguigu.kmp.task;

import com.atguigu.kmp.service.KnowledgeQuestionClusterCheckTaskService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

/**
 * 若依Quartz问题簇周期检测调用入口
 */
@Slf4j
@Component("knowledgeQuestionClusterCheckJob")
public class KnowledgeQuestionClusterCheckJob {
    @Autowired
    private KnowledgeQuestionClusterCheckTaskService knowledgeQuestionClusterService;

    public void execute() {
        // 调用KnowledgeQuestionClusterCheckTaskService中自动保存任务检测记录的方法
        knowledgeQuestionClusterService.createAutoTask();
        log.info("Quartz问题簇检测完成，当前时间是：{}", LocalDateTime.now());
    }
}