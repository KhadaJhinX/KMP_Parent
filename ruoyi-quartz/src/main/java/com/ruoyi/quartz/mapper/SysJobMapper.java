package com.ruoyi.quartz.mapper;

import com.ruoyi.quartz.domain.SysJob;

import java.util.List;

/**
 * 调度任务信息 数据层
 */
public interface SysJobMapper {
    /**
     * 查询调度任务日志集合
     */
    public List<SysJob> selectJobList(SysJob job);

    /**
     * 查询所有调度任务
     */
    public List<SysJob> selectJobAll();

    /**
     * 通过调度ID查询调度任务信息
     */
    public SysJob selectJobById(Long jobId);

    /**
     * 通过调度ID删除调度任务信息
     */
    public int deleteJobById(Long jobId);

    /**
     * 批量删除调度任务信息
     */
    public int deleteJobByIds(Long[] ids);

    /**
     * 修改调度任务信息
     */
    public int updateJob(SysJob job);

    /**
     * 新增调度任务信息
     */
    public int insertJob(SysJob job);
}