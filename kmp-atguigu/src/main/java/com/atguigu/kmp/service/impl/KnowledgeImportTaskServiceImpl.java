package com.atguigu.kmp.service.impl;

import com.alibaba.fastjson2.JSON;
import com.atguigu.kmp.config.KmpConfig;
import com.atguigu.kmp.constant.KnowledgeImportConstants;
import com.atguigu.kmp.dto.ExternalKnowledgeTaskStatus;
import com.atguigu.kmp.entity.KnowledgeImportTask;
import com.atguigu.kmp.entity.KnowledgeUnit;
import com.atguigu.kmp.mapper.KnowledgeImportTaskMapper;
import com.atguigu.kmp.mapper.KnowledgeUnitMapper;
import com.atguigu.kmp.service.KnowledgeImportTaskService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.exception.ServiceException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;
import org.springframework.web.client.RestClient;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 知识导入任务表，服务实现类
 */
@Service
public class KnowledgeImportTaskServiceImpl extends ServiceImpl<KnowledgeImportTaskMapper, KnowledgeImportTask> implements KnowledgeImportTaskService {
    @Autowired
    private KnowledgeUnitMapper knowledgeUnitMapper;
    @Qualifier("knowledgeSystemRestClient")
    @Autowired
    private RestClient restClient;
    @Autowired
    private KmpConfig kmpConfig;

    @Override
    public TableDataInfo getPageList(Long pageNum, Long pageSize) {
        // 创建Page对象
        Page<KnowledgeImportTask> knowledgeImportTaskPage = new Page<>(pageNum, pageSize);
        // 调用baseMapper中分页的方法
        baseMapper.selectPage(knowledgeImportTaskPage, new LambdaQueryWrapper<KnowledgeImportTask>().orderByDesc(KnowledgeImportTask::getCreateTime));
        // 创建TableDataInfo对象
        TableDataInfo tableDataInfo = new TableDataInfo();
        // 设置总记录数
        tableDataInfo.setTotal(knowledgeImportTaskPage.getTotal());
        // 设置当前页的数据
        tableDataInfo.setRows(knowledgeImportTaskPage.getRecords());
        return tableDataInfo;
    }

    @Override
    public Map<String, Object> duplicateCheck(String fileSha256) {
        // 创建返回的Map
        Map<String, Object> returnMap = new HashMap<>();
        // 根据指纹查询知识单元表
        LambdaQueryWrapper<KnowledgeUnit> knowledgeUnitLambdaQueryWrapper = new LambdaQueryWrapper<>();
        // 封装查询条件
        knowledgeUnitLambdaQueryWrapper.eq(KnowledgeUnit::getFileSha256, fileSha256);
        // 调用KnowledgeUnitMapper中查询一条的方法
        KnowledgeUnit knowledgeUnit = knowledgeUnitMapper.selectOne(knowledgeUnitLambdaQueryWrapper);
        if (null == knowledgeUnit) {
            // 文件没有导入过
            returnMap.put("duplicate", false);
        } else {
            // 文件导入过，返回duplicate=true，知识单元的id和知识单元的名
            returnMap.put("duplicate", true);
            returnMap.put("knowledgeUnitId", knowledgeUnit.getId());
            returnMap.put("knowledgeUnitName", knowledgeUnit.getKnowledgeUnitName());
        }
        return returnMap;
    }

    @Override
    public Long init(KnowledgeImportTask knowledgeImportTask) {
        // 设置导入任务的状态为待上传
        knowledgeImportTask.setTaskStatus(KnowledgeImportConstants.TASK_STATUS_PENDING);
        // 调用baseMapper中插入的方法
        baseMapper.insert(knowledgeImportTask);
        return knowledgeImportTask.getId();
    }

    @Override
    public KnowledgeImportTask bundleExternalTask(Long id, KnowledgeImportTask knowledgeImportTask) {
        // 调用带条件更新的方法
        boolean flag = this.lambdaUpdate()
                // 设置要更新的字段
                .set(KnowledgeImportTask::getExternalTaskId, knowledgeImportTask.getExternalTaskId())
                .set(KnowledgeImportTask::getTaskStatus, KnowledgeImportConstants.TASK_STATUS_PROCESSING)
                .set(KnowledgeImportTask::getUpdateUserId, knowledgeImportTask.getUpdateUserId())
                .set(KnowledgeImportTask::getUpdateTime, LocalDateTime.now())
                // 设置查询条件
                .eq(KnowledgeImportTask::getId, id)
                .eq(KnowledgeImportTask::getTaskStatus, KnowledgeImportConstants.TASK_STATUS_PENDING)
                .isNull(KnowledgeImportTask::getExternalTaskId)
                .update();
        if (!flag) {
            // 抛出异常
            throw new ServiceException("绑定掌柜智库任务编号失败");
        }
        return knowledgeImportTask;
    }

    @Transactional
    @Override
    public void pollingImportStatus() {
        // 查询所有处理中的任务，安装更新时间正序排序
        List<KnowledgeImportTask> knowledgeImportTaskList = lambdaQuery()
                // 封装查询条件
                .eq(KnowledgeImportTask::getTaskStatus, KnowledgeImportConstants.TASK_STATUS_PROCESSING)
                .orderByAsc(KnowledgeImportTask::getUpdateTime)
                .isNotNull(KnowledgeImportTask::getExternalTaskId)
                // 一次取前100条
                .last("limit " + kmpConfig.getKnowledgeImportBatchSize())
                // 查询列表
                .list();
        // 验空
        if (!CollectionUtils.isEmpty(knowledgeImportTaskList)) {
            // 遍历列表
            knowledgeImportTaskList.forEach(knowledgeImportTask -> {
                // 远程调用掌柜智库并更新导入任务状态
                remoteCallKnowledgeBaseAndUpdateImportTaskStatus(knowledgeImportTask);
            });
        }
    }

    @Override
    public void deleteById(Long id, Long userId) {
        // 带条件的更新
        boolean flag = lambdaUpdate()
                // 设置要更新的字段
                .set(KnowledgeImportTask::getIsDeleted, 1)
                .set(KnowledgeImportTask::getUpdateUserId, userId)
                .set(KnowledgeImportTask::getUpdateTime, LocalDateTime.now())
                // 设置查询条件
                .eq(KnowledgeImportTask::getId, id)
                .eq(KnowledgeImportTask::getTaskStatus, KnowledgeImportConstants.TASK_STATUS_FAILED)
                // 执行带条件的更新
                .update();
        if (!flag) {
            // 该导入任务记录不能删除
            throw new ServiceException("该导入任务不能删除");
        }
    }

    // 远程调用掌柜智库并更新导入任务状态
    private void remoteCallKnowledgeBaseAndUpdateImportTaskStatus(KnowledgeImportTask knowledgeImportTask) {
        try {
            // 远程调用掌柜智库查询任务状态
            ExternalKnowledgeTaskStatus externalKnowledgeTaskStatus = restClient
                    .get()
                    .uri("/status/{task_id}", knowledgeImportTask.getExternalTaskId())
                    .retrieve()
                    .body(ExternalKnowledgeTaskStatus.class);
            // 获取任务状态
            String status = externalKnowledgeTaskStatus.getStatus();
            // 转换掌柜智库返回的任务状态的值
            Integer convertStatus = switch (status) {
                case "completed" -> KnowledgeImportConstants.TASK_STATUS_SUCCESS;
                case "failed" -> KnowledgeImportConstants.TASK_STATUS_FAILED;
                default -> KnowledgeImportConstants.TASK_STATUS_PROCESSING;
            };
            // 获取当前的时间
            LocalDateTime now = LocalDateTime.now();
            // 根据状态更新导入任务表中的数据
            if (KnowledgeImportConstants.TASK_STATUS_SUCCESS.equals(convertStatus)) {
                // 获取导入成功的结果
                ExternalKnowledgeTaskStatus.Result result = externalKnowledgeTaskStatus.getResult();
                // 向知道单元中插入数据
                Long knowledgeUnitId = insertKnowledgeUnit(knowledgeImportTask, result);
                // 更新导入任务表中的记录
                lambdaUpdate()
                        // 设置更新的字段
                        .set(KnowledgeImportTask::getTaskStatus, KnowledgeImportConstants.TASK_STATUS_SUCCESS)
                        .set(KnowledgeImportTask::getFinishTime, now)
                        .set(KnowledgeImportTask::getUpdateUserId, knowledgeImportTask.getUpdateUserId())
                        .set(KnowledgeImportTask::getUpdateTime, now)
                        .set(KnowledgeImportTask::getKnowledgeUnitId, knowledgeUnitId)
                        .set(KnowledgeImportTask::getTaskInfo, JSON.toJSONString(externalKnowledgeTaskStatus))
                        .set(KnowledgeImportTask::getDurationMs, Duration.between(knowledgeImportTask.getCreateTime(), now).toMillis())
                        // 设置查询条件
                        .eq(KnowledgeImportTask::getId, knowledgeImportTask.getId())
                        // 执行带条件的更新
                        .update();
            } else if (KnowledgeImportConstants.TASK_STATUS_PROCESSING.equals(convertStatus)) {
                // 任务还在处理中：更新导入任务表中的task_info和更新时间，等待下一轮轮询
                lambdaUpdate()
                        // 设置更新的字段
                        .set(KnowledgeImportTask::getUpdateUserId, knowledgeImportTask.getUpdateUserId())
                        .set(KnowledgeImportTask::getUpdateTime, now)
                        .set(KnowledgeImportTask::getTaskInfo, JSON.toJSONString(externalKnowledgeTaskStatus))
                        // 设置查询条件
                        .eq(KnowledgeImportTask::getId, knowledgeImportTask.getId())
                        // 执行带条件的更新
                        .update();
            } else {
                // 导入失败：记录完成时间和耗时
                lambdaUpdate()
                        // 设置更新的字段
                        .set(KnowledgeImportTask::getTaskStatus, KnowledgeImportConstants.TASK_STATUS_FAILED)
                        .set(KnowledgeImportTask::getUpdateUserId, knowledgeImportTask.getUpdateUserId())
                        .set(KnowledgeImportTask::getUpdateTime, now)
                        .set(KnowledgeImportTask::getFinishTime, now)
                        .set(KnowledgeImportTask::getFailureReason, "导入失败")
                        .set(KnowledgeImportTask::getDurationMs, Duration.between(knowledgeImportTask.getCreateTime(), now).toMillis())
                        .set(KnowledgeImportTask::getTaskInfo, JSON.toJSONString(externalKnowledgeTaskStatus))
                        // 设置查询条件
                        .eq(KnowledgeImportTask::getId, knowledgeImportTask.getId())
                        // 执行带条件的更新
                        .update();
            }
        } catch (Exception e) {
            lambdaUpdate()
                    // 设置更新的字段
                    .set(KnowledgeImportTask::getTaskStatus, KnowledgeImportConstants.TASK_STATUS_FAILED)
                    .set(KnowledgeImportTask::getUpdateUserId, knowledgeImportTask.getUpdateUserId())
                    .set(KnowledgeImportTask::getUpdateTime, LocalDateTime.now())
                    .set(KnowledgeImportTask::getFailureReason, "远程调用掌柜智库失败")
                    // 设置查询条件
                    .eq(KnowledgeImportTask::getId, knowledgeImportTask.getId())
                    // 执行带条件的更新
                    .update();
            // 远程调用一次
            throw new ServiceException("远程调用掌柜智库失败");
        }
    }

    // 向知识单元表中插入数据
    private Long insertKnowledgeUnit(KnowledgeImportTask knowledgeImportTask, ExternalKnowledgeTaskStatus.Result result) {
        // 创建KnowledgeUnit对象
        KnowledgeUnit knowledgeUnit = new KnowledgeUnit();
        // 设置文档id
        knowledgeUnit.setDocumentId(result.getDocumentId());
        // 设置知识组id
        knowledgeUnit.setKnowledgeGroupId(knowledgeImportTask.getKnowledgeGroupId());
        // 设置知识单元名
        knowledgeUnit.setKnowledgeUnitName(result.getItemName());
        // 设置原始文件名
        knowledgeUnit.setOriginalFileName(knowledgeImportTask.getFileName());
        // 设置原始文件下载的地址
        knowledgeUnit.setOriginalFileDownloadUrl(result.getOriginalFileDownloadUrl());
        // 设置文件的Sha256值
        knowledgeUnit.setFileSha256(result.getFileSha256());
        // 设置切片的总字符数
        knowledgeUnit.setTotalTextLength(result.getTotalTextLength());
        // 设置切片的数量
        knowledgeUnit.setChunkCount(result.getChunkCount());
        // 设置创建人id
        knowledgeUnit.setCreateUserId(knowledgeImportTask.getCreateUserId());
        // 调用知识单元表的插入方法
        knowledgeUnitMapper.insert(knowledgeUnit);
        return knowledgeUnit.getId();
    }
}