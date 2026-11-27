package com.ruoyi.quartz.service;

import com.ruoyi.quartz.domain.SysJobLog;

import java.util.List;

/**
 * 定时任务调度日志信息信息，服务层
 */
public interface ISysJobLogService {
    /**
     * 获取quartz调度器日志的计划任务
     */
    public List<SysJobLog> selectJobLogList(SysJobLog jobLog);

    /**
     * 通过调度任务日志ID查询调度信息
     */
    public SysJobLog selectJobLogById(Long jobLogId);

    /**
     * 新增任务日志
     */
    public void addJobLog(SysJobLog jobLog);

    /**
     * 批量删除调度日志信息
     */
    public int deleteJobLogByIds(Long[] logIds);

    /**
     * 删除任务日志
     */
    public int deleteJobLogById(Long jobId);

    /**
     * 清空任务日志
     */
    public void cleanJobLog();
}