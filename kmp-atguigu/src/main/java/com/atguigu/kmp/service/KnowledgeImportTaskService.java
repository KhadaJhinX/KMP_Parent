package com.atguigu.kmp.service;

import com.atguigu.kmp.entity.KnowledgeImportTask;
import com.baomidou.mybatisplus.spring.service.IService;
import com.ruoyi.common.core.page.TableDataInfo;

import java.util.Map;

/**
 * 知识导入任务表，服务类
 */
public interface KnowledgeImportTaskService extends IService<KnowledgeImportTask> {
    /**
     * 分页的方法
     */
    TableDataInfo getPageList(Long pageNum, Long pageSize);

    /**
     * 检查文件是否导入的方法
     */
    Map<String, Object> duplicateCheck(String fileSha256);

    /**
     * 初始化平台任务
     */
    Long init(KnowledgeImportTask knowledgeImportTask);

    /**
     * 绑定掌柜智库返回的任务编号
     */
    KnowledgeImportTask bundleExternalTask(Long id, KnowledgeImportTask knowledgeImportTask);

    /**
     * 轮询查询掌柜智库任务状态的方法
     */
    void pollingImportStatus();

    /**
     * 根据id删除
     */
    void deleteById(Long id, Long userId);
}