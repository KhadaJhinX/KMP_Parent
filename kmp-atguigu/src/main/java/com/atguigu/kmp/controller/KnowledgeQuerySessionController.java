package com.atguigu.kmp.controller;

import com.atguigu.kmp.entity.KnowledgeQuerySession;
import com.atguigu.kmp.service.KnowledgeQuerySessionService;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.page.TableDataInfo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

/**
 * 知识查询会话索引表，前端控制器
 */
@RestController
@RequestMapping("/kmp/knowledgeQuerySession")
public class KnowledgeQuerySessionController extends BaseController {
    @Autowired
    private KnowledgeQuerySessionService knowledgeQuerySessionService;

    // 分页及带条件的查询
    @GetMapping("/list")
    public TableDataInfo getPageList(Long pageNum, Long pageSize, String sessionTitle) {
        // 获取用户id
        Long userId = getUserId();
        // 调用KnowledgeQuerySessionService中分页及带条件查询的方法
        TableDataInfo tableDataInfo = knowledgeQuerySessionService.getPageList(pageNum, pageSize, sessionTitle, userId);
        return tableDataInfo;
    }

    // 创建新会话
    @PostMapping
    public AjaxResult createSession(@RequestBody KnowledgeQuerySession knowledgeQuerySession) {
        // 获取用户id
        Long userId = getUserId();
        // 调用KnowledgeQuerySessionService中创建新会话的方法
        Long sessionId = knowledgeQuerySessionService.createSession(knowledgeQuerySession.getSessionTitle(), userId);
        return AjaxResult.success(sessionId);
    }

    // 根据id删除会话
    @DeleteMapping("/{id}")
    public AjaxResult deleteQuerySessionById(@PathVariable Long id) {
        // 调用KnowledgeQuerySessionService中根据id删除会话的方法
        knowledgeQuerySessionService.removeByIdAndUserId(id, getUserId());
        return AjaxResult.success();
    }

    // 清除用户全部会话
    @DeleteMapping("/all")
    public AjaxResult clearQuerySession() {
        // 调用KnowledgeQuerySessionService中清除用户全部会话的方法
        knowledgeQuerySessionService.clearQuerySession(getUserId());
        return AjaxResult.success();
    }
}