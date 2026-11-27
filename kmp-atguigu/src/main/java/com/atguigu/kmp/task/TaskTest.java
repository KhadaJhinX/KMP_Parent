package com.atguigu.kmp.task;

import org.springframework.scheduling.annotation.Scheduled;

import java.time.LocalDateTime;

// @Component
public class TaskTest {
    // 每隔3秒在控制台打印当前的时间
    // @Scheduled(cron = "0/3 * * * * ?")
    // 新需求：在任务执行完成之后隔5秒再次执行
    @Scheduled(fixedDelayString = "5000")
    public void printLocalDateTime() {
        System.out.println("调用掌柜智库查询状态之前的时间是：" + LocalDateTime.now());
        // 查询掌柜智库的状态
        getKnowledgeTaskStatus();
    }

    public void getKnowledgeTaskStatus() {
        // 假设该方法需要执行5秒
        try {
            Thread.sleep(5000);
        } catch (InterruptedException e) {
            throw new RuntimeException(e);
        }
    }
}