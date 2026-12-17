package com.atguigu.kmp.controller;

import com.atguigu.kmp.entity.KnowledgeGroup;
import com.atguigu.kmp.service.KnowledgeGroupService;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.page.TableDataInfo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/kmp/knowledgeGroup")
public class KnowledgeGroupController extends BaseController {
    @Autowired
    private KnowledgeGroupService knowledgeGroupService;

    // 分页及带条件的查询
    @GetMapping("/list")
    public TableDataInfo getPageList(@RequestParam Long pageNum, @RequestParam Long pageSize, String knowledgeGroupName) {
        // 调用KnowledgeGroupService中分页及带条件查询的方法
        TableDataInfo tableDataInfo = knowledgeGroupService.getPageList(pageNum, pageSize, knowledgeGroupName);
        return tableDataInfo;
    }

    // 添加知识组
    @PostMapping
    public AjaxResult add(@Validated @RequestBody KnowledgeGroup knowledgeGroup) {
        // 获取登录的用户id
        Long userId = getUserId();
        // 给知识组对象设置创建人id
        knowledgeGroup.setCreateUserId(userId);
        // 调用KnowledgeGroupService中的添加知识组的方法
        Long id = knowledgeGroupService.saveKnowledgeGroup(knowledgeGroup);
        return AjaxResult.success(id);
    }

    // 根据id查询知识组详情
    @GetMapping("/{id}")
    public AjaxResult getById(@PathVariable Long id) {
        // 调用KnowledgeGroupService中根据id查询的方法
        KnowledgeGroup knowledgeGroup = knowledgeGroupService.getKnowledgeGroupById(id);
        return AjaxResult.success(knowledgeGroup);
    }

    // 更新知识组
    @PutMapping
    public AjaxResult update(@Validated @RequestBody KnowledgeGroup knowledgeGroup) {
        // 获取登录的用户id
        Long userId = getUserId();
        // 给知识组对象设置更新人id
        knowledgeGroup.setUpdateUserId(userId);
        // 调用KnowledgeGroupService中的更新知识组的方法
        knowledgeGroupService.updateKnowledgeGroupById(knowledgeGroup);
        return AjaxResult.success();
    }

    // 根据id删除知识组
    @DeleteMapping("/{id}")
    public AjaxResult deleteById(@PathVariable Long id) {
        // 调用KnowledgeGroupService中根据id删除的方法
        knowledgeGroupService.removeKnowledgeGroupById(id);
        return AjaxResult.success();
    }

    // 获取所有的知识组
    @GetMapping("/groupOptions")
    public AjaxResult getGroupOptions() {
        //调用KnowledgeGroupService中获取所有的知识组的方法
        List<KnowledgeGroup> knowledgeGroups = knowledgeGroupService.getGroupOptions();
        return AjaxResult.success(knowledgeGroups);
    }
}