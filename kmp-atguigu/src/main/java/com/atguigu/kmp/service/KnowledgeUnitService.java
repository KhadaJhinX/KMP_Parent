package com.atguigu.kmp.service;

import com.atguigu.kmp.dto.KnowledgeChunk;
import com.atguigu.kmp.dto.KnowledgeChunkPageResponse;
import com.atguigu.kmp.dto.KnowledgeUnitDto;
import com.atguigu.kmp.entity.KnowledgeUnit;
import com.baomidou.mybatisplus.spring.service.IService;
import com.ruoyi.common.core.page.TableDataInfo;

public interface KnowledgeUnitService extends IService<KnowledgeUnit> {
    /**
     * 分页及带条件查询的方法
     */
    TableDataInfo getPageList(KnowledgeUnitDto knowledgeUnitDto);

    /**
     * 根据id查询知识单元
     */
    KnowledgeUnit getKnowledgeUnitById(Long id);

    /**
     * 根据id删除知识单元
     */
    void removeKnowledgeUnitById(Long id);

    /**
     * 根据知识单元id分页查询知识切片
     */
    KnowledgeChunkPageResponse getChunksByUnitId(Long id, Integer pageNum, Integer pageSize, Long userId);

    /**
     * 添加切片
     */
    KnowledgeChunk addChunk(Long id, KnowledgeChunk knowledgeChunk, Long userId);

    /**
     * 更新切片
     */
    KnowledgeChunk updateChunk(Long id, String chunkId, KnowledgeChunk knowledgeChunk, Long userId);

    /**
     * 删除切片
     */
    void deleteChunk(Long id, String chunkId, Long userId);
}