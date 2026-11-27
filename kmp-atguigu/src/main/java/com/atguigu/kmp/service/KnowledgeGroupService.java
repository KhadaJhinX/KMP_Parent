package com.atguigu.kmp.service;

import com.atguigu.kmp.entity.KnowledgeGroup;
import com.baomidou.mybatisplus.spring.service.IService;
import com.ruoyi.common.core.page.TableDataInfo;

import java.util.List;

public interface KnowledgeGroupService extends IService<KnowledgeGroup> {
    /**
     * 分页及带条件查询的方法
     */
    TableDataInfo getPageList(Long pageNum, Long pageSize, String knowledgeGroupName);

    /**
     * 添加知识组的方法
     */
    Long saveKnowledgeGroup(KnowledgeGroup knowledgeGroup);

    /**
     * 根据id查询详情
     */
    KnowledgeGroup getKnowledgeGroupById(Long id);

    /**
     * 更新知识组
     */
    void updateKnowledgeGroupById(KnowledgeGroup knowledgeGroup);

    /**
     * 根据id删除
     */
    void removeKnowledgeGroupById(Long id);

    /**
     * 获取所有知识组
     */
    List<KnowledgeGroup> getGroupOptions();
}