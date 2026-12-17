package com.atguigu.kmp.task;

import com.atguigu.kmp.service.KnowledgeImportTaskService;
import org.springframework.scheduling.annotation.Scheduled;

public class KnowledgeImportPollingTask {
    private KnowledgeImportTaskService knowledgeImportTaskService;

    @Scheduled(fixedDelayString = "#{@kmpConfig.knowledgeImportPollIntervalMs}")
    public void pollingImportStatus() {
        // 调用KnowledgeImportTaskService中轮询查询掌柜智库任务状态的方法
        knowledgeImportTaskService.pollingImportStatus();
    }
}