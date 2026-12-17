package com.atguigu.kmp.service;

import com.atguigu.kmp.dto.KnowledgeFaqModels;
import com.atguigu.kmp.dto.KnowledgeQuestionClusterDto;
import com.atguigu.kmp.entity.KnowledgeQuestionCluster;
import com.baomidou.mybatisplus.spring.service.IService;
import com.ruoyi.common.core.page.TableDataInfo;

import java.util.List;
import java.util.Map;

/**
 * 问题簇表，服务类
 */
public interface KnowledgeQuestionClusterService extends IService<KnowledgeQuestionCluster> {
    /**
     * 分页及带条件查询的方法
     */
    TableDataInfo getPageList(KnowledgeQuestionClusterDto knowledgeQuestionClusterDto);

    /**
     * 根据id查看详情
     */
    KnowledgeQuestionCluster getDetailsById(Long id);

    /**
     * 添加问题簇的方法
     */
    Map<String, Object> add(KnowledgeQuestionCluster knowledgeQuestionCluster, Long userId);

    /**
     * 更新问题簇
     */
    void updateQuestionCluster(KnowledgeQuestionCluster knowledgeQuestionCluster, Long userId);

    /**
     * 根据id删除
     */
    void deleteById(Long id, Long userId);

    /**
     * 发布为FAQ
     */
    void publish(Long id, Long userId);

    /**
     * 取消发布
     */
    void unPublish(Long id, Long userId);

    /**
     * 查询热门FAQ
     */
    List<KnowledgeFaqModels.KnowledgeFaqItem> listRecommendedFaqs(String itemName, Long userId);

    /**
     * 搜索建议方法
     */
    List<KnowledgeFaqModels.KnowledgeFaqItem> listSuggestedFaqs(String keyword);

    /**
     * 点击FAQ直接获取答案
     */
    KnowledgeFaqModels.KnowledgeFaqAnswer getFaqAnswer(Long id, Long userId, String requestId);
}