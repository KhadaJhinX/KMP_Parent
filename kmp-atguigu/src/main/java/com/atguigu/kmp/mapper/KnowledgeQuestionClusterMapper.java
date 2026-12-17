package com.atguigu.kmp.mapper;

import com.atguigu.kmp.dto.KnowledgeQuestionClusterDto;
import com.atguigu.kmp.entity.KnowledgeQuestionCluster;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 问题簇表Mapper接口
 */
public interface KnowledgeQuestionClusterMapper extends BaseMapper<KnowledgeQuestionCluster> {
    /**
     * 带条件的查询
     */
    IPage<KnowledgeQuestionCluster> getPageList(Page<KnowledgeQuestionCluster> knowledgeQuestionClusterPage, @Param("dto") KnowledgeQuestionClusterDto knowledgeQuestionClusterDto);

    KnowledgeQuestionCluster getDetailsById(Long id);

    List<KnowledgeQuestionCluster> selectRecommendedFaqs(String itemName, @Param("faqLimit") int faqRecommendationLimit);
}