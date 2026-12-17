package com.atguigu.kmp.controller;

import com.atguigu.kmp.dto.KnowledgeChunk;
import com.atguigu.kmp.dto.KnowledgeChunkPageResponse;
import com.atguigu.kmp.dto.KnowledgeUnitDto;
import com.atguigu.kmp.entity.KnowledgeUnit;
import com.atguigu.kmp.service.KnowledgeUnitService;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.page.TableDataInfo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;

@RestController
@RequestMapping("/kmp/knowledgeUnit")
public class KnowledgeUnitController extends BaseController {
    @Autowired
    private KnowledgeUnitService knowledgeUnitService;

    // 分页及带条件的查询
    @GetMapping("/list")
    public TableDataInfo getPageList(KnowledgeUnitDto knowledgeUnitDto) {
        // 调用KnowledgeUnitService中分页及带条件查询的方法
        TableDataInfo tableDataInfo = knowledgeUnitService.getPageList(knowledgeUnitDto);
        return tableDataInfo;
    }

    // 根据id查询详情
    @GetMapping("/{id}")
    public AjaxResult getById(@PathVariable Long id) {
        // 调用KnowledgeUnitService中根据id查询知识单元的方法
        KnowledgeUnit knowledgeUnit = knowledgeUnitService.getKnowledgeUnitById(id);
        return AjaxResult.success(knowledgeUnit);
    }

    // 根据id更新
    @PutMapping
    public AjaxResult updateById(@Validated(KnowledgeUnit.Edit.class) @RequestBody KnowledgeUnit knowledgeUnit) {
        // 获取更新人的id
        Long userId = getUserId();
        // 设置更新人id
        knowledgeUnit.setUpdateUserId(userId);
        // 设置更新时间
        knowledgeUnit.setUpdateTime(LocalDateTime.now());
        // 调用KnowledgeUnitService中根据id更新知识单元的方法
        knowledgeUnitService.updateById(knowledgeUnit);
        return AjaxResult.success();
    }

    // 根据id删除
    @DeleteMapping("/{id}")
    public AjaxResult deleteById(@PathVariable Long id) {
        // 调用KnowledgeUnitService中根据id删除知识单元的方法
        knowledgeUnitService.removeKnowledgeUnitById(id);
        return AjaxResult.success();
    }

    // 根据知识单元id分页查询对应的切片信息
    @GetMapping("/{id}/chunks")
    public AjaxResult getChunksByUnitId(@PathVariable Long id, Integer pageNum, Integer pageSize) {
        // 调用KnowledgeUnitService中根据id分页查询对应切片的方法
        KnowledgeChunkPageResponse knowledgeChunkPageResponse = knowledgeUnitService.getChunksByUnitId(id, pageNum, pageSize, getUserId());
        return AjaxResult.success(knowledgeChunkPageResponse);
    }

    // 添加切片
    @PostMapping("/{id}/chunks")
    public AjaxResult addChunk(@PathVariable Long id, @RequestBody KnowledgeChunk knowledgeChunk) {
        // 调用KnowledgeUnitService中添加切片的方法
        KnowledgeChunk returnKnowledgeChunk = knowledgeUnitService.addChunk(id, knowledgeChunk, getUserId());
        return AjaxResult.success(returnKnowledgeChunk);
    }

    // 更新切片
    @PutMapping("/{id}/chunks/{chunkId}")
    public AjaxResult updateChunk(@PathVariable Long id, @PathVariable String chunkId, @RequestBody KnowledgeChunk knowledgeChunk) {
        // 调用KnowledgeUnitService中更新切片的方法
        KnowledgeChunk returnKnowledgeChunk = knowledgeUnitService.updateChunk(id, chunkId, knowledgeChunk, getUserId());
        return AjaxResult.success(returnKnowledgeChunk);
    }

    // 根据id删除切片
    @DeleteMapping("/{id}/chunks/{chunkId}")
    public AjaxResult deleteChunk(@PathVariable Long id, @PathVariable String chunkId) {
        // 调用KnowledgeUnitService中删除切片的方法
        knowledgeUnitService.deleteChunk(id, chunkId, getUserId());
        return AjaxResult.success();
    }
}