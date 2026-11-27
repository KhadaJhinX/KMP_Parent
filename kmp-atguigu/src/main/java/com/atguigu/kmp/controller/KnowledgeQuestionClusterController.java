package com.atguigu.kmp.controller;

import com.atguigu.kmp.dto.KnowledgeFaqModels;
import com.atguigu.kmp.dto.KnowledgeQuestionClusterDto;
import com.atguigu.kmp.entity.KnowledgeQuestionCluster;
import com.atguigu.kmp.service.KnowledgeQuestionClusterService;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.page.TableDataInfo;
import jakarta.validation.constraints.Positive;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 问题簇表，前端控制器
 */
@RestController
@RequestMapping("/kmp/questionCluster")
public class KnowledgeQuestionClusterController extends BaseController {
    @Autowired
    private KnowledgeQuestionClusterService knowledgeQuestionClusterService;

    // 分页及带条件的查询
    @GetMapping("/list")
    public TableDataInfo getPageList(KnowledgeQuestionClusterDto knowledgeQuestionClusterDto) {
        // 用KnowledgeQuestionClusterService中分页及带条件查询的方法
        TableDataInfo tableDataInfo = knowledgeQuestionClusterService.getPageList(knowledgeQuestionClusterDto);
        return tableDataInfo;
    }

    // 查看详情
    @GetMapping("/{id}")
    public AjaxResult getDetails(@PathVariable Long id) {
        // 调用KnowledgeQuestionClusterService中查看详情的方法
        KnowledgeQuestionCluster knowledgeQuestionCluster = knowledgeQuestionClusterService.getDetailsById(id);
        return AjaxResult.success(knowledgeQuestionCluster);
    }

    // 添加问题簇
    @PostMapping
    public AjaxResult add(@RequestBody KnowledgeQuestionCluster knowledgeQuestionCluster) {
        // 调用KnowledgeQuestionClusterService中添加问题簇的方法
        Map<String, Object> returnMap = knowledgeQuestionClusterService.add(knowledgeQuestionCluster, getUserId());
        return AjaxResult.success(returnMap);
    }

    // 更新问题簇
    @PutMapping
    public AjaxResult update(@RequestBody KnowledgeQuestionCluster knowledgeQuestionCluster) {
        // 调用KnowledgeQuestionClusterService中更新的方法
        knowledgeQuestionClusterService.updateQuestionCluster(knowledgeQuestionCluster, getUserId());
        return AjaxResult.success();
    }

    // 根据id删除
    @DeleteMapping("/{id}")
    public AjaxResult deleteById(@PathVariable Long id) {
        // 调用KnowledgeQuestionClusterService中根据id删除的方法
        knowledgeQuestionClusterService.deleteById(id, getUserId());
        return AjaxResult.success();
    }

    // 发布FAQ
    @PostMapping("/{id}/publish")
    public AjaxResult publish(@PathVariable Long id) {
        // 调用KnowledgeQuestionClusterService中发布的方法
        knowledgeQuestionClusterService.publish(id, getUserId());
        return AjaxResult.success();
    }

    // 取消发布
    @PostMapping("/{id}/unpublish")
    public AjaxResult unpublish(@PathVariable Long id) {
        // 调用KnowledgeQuestionClusterService中发布的方法
        knowledgeQuestionClusterService.unPublish(id, getUserId());
        return AjaxResult.success();
    }

    /**
     * GET /kmp/questionCluster/faq/recommendations：查询当前知识单元的热门FAQ
     */
    @PreAuthorize("@ss.hasPermi('kmp:knowledgeQuery:query')")
    @GetMapping("/faq/recommendations")
    public AjaxResult recommendFaqs(@RequestParam(required = false) String itemName) {
        List<KnowledgeFaqModels.KnowledgeFaqItem> faqItems = knowledgeQuestionClusterService.listRecommendedFaqs(itemName, getUserId());
        return AjaxResult.success(faqItems);
    }

    /**
     * GET /kmp/questionCluster/faq/suggestions：查询FAQ输入联想
     */
    @PreAuthorize("@ss.hasPermi('kmp:knowledgeQuery:query')")
    @GetMapping("/faq/suggestions")
    public AjaxResult suggestFaqs(@RequestParam(required = false) String keyword) {
        List<KnowledgeFaqModels.KnowledgeFaqItem> faqItems = knowledgeQuestionClusterService.listSuggestedFaqs(keyword);
        return AjaxResult.success(faqItems);
    }

    @PreAuthorize("@ss.hasPermi('kmp:knowledgeQuery:query')")
    @PostMapping("/faq/{id}/answer")
    public AjaxResult getFaqAnswer(
            @PathVariable @Positive(message = "FAQ ID不正确") Long id,
            @Validated @RequestBody KnowledgeFaqModels.KnowledgeFaqAnswerRequest request) {
        KnowledgeFaqModels.KnowledgeFaqAnswer answer = knowledgeQuestionClusterService.getFaqAnswer(id, this.getUserId(), request.getRequestId());
        return AjaxResult.success(answer);
    }
}