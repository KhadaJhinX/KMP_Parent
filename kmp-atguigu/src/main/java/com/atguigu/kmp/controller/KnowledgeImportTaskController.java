package com.atguigu.kmp.controller;

import com.atguigu.kmp.entity.KnowledgeImportTask;
import com.atguigu.kmp.service.KnowledgeImportTaskService;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.page.TableDataInfo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * 知识导入任务表，前端控制器
 */
@RestController
@RequestMapping("/kmp/knowledgeImportTask")
public class KnowledgeImportTaskController extends BaseController {
    @Autowired
    private KnowledgeImportTaskService knowledgeImportTaskService;

    // 分页的方法
    @GetMapping("/list")
    public TableDataInfo getPageList(@RequestParam Long pageNum, @RequestParam Long pageSize) {
        // 调用KnowledgeImportTaskService中分页的方法
        TableDataInfo tableDataInfo = knowledgeImportTaskService.getPageList(pageNum, pageSize);
        return tableDataInfo;
    }

    // 根据文件指纹查询文件是否导入过
    @GetMapping("/duplicate-check")
    public AjaxResult duplicateCheck(String fileSha256) {
        //调用KnowledgeImportTaskService中查询文件是否导入过的方法
        Map<String, Object> returnMap = knowledgeImportTaskService.duplicateCheck(fileSha256);
        return AjaxResult.success(returnMap);
    }

    // 初始化平台任务
    @PostMapping("/init")
    public AjaxResult init(@RequestBody KnowledgeImportTask knowledgeImportTask) {
        // 获取创建人的id
        Long userId = getUserId();
        knowledgeImportTask.setCreateUserId(userId);
        // 调用KnowledgeImportTaskService中初始化平台任务的方法
        Long importTaskId = knowledgeImportTaskService.init(knowledgeImportTask);
        return AjaxResult.success(importTaskId);
    }

    // 绑定掌柜智库返回的任务编号
    @PutMapping("/{id}/external-task")
    public AjaxResult bundleExternalTask(@PathVariable Long id, @RequestBody KnowledgeImportTask knowledgeImportTask) {
        // 获取用户id
        Long userId = getUserId();
        // 设置更新人的id
        knowledgeImportTask.setUpdateUserId(userId);
        // 调用KnowledgeImportTaskService中绑定掌柜智库返回的任务编号的方法
        KnowledgeImportTask returnKnowledgeImportTask = knowledgeImportTaskService.bundleExternalTask(id, knowledgeImportTask);
        return AjaxResult.success(returnKnowledgeImportTask);
    }

    // 手动删除一次失败的任务
    @DeleteMapping("/{id}")
    public AjaxResult deleteById(@PathVariable Long id) {
        // 获取用户id
        Long userId = getUserId();
        // 调用KnowledgeImportTaskService中根据id删除的方法
        knowledgeImportTaskService.deleteById(id, userId);
        return AjaxResult.success();
    }
}