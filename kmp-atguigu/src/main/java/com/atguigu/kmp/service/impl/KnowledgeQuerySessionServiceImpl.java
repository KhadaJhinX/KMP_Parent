package com.atguigu.kmp.service.impl;

import com.atguigu.kmp.entity.KnowledgeQuerySession;
import com.atguigu.kmp.mapper.KnowledgeQuerySessionMapper;
import com.atguigu.kmp.service.KnowledgeQuerySessionService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.utils.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;
import org.springframework.web.client.RestClient;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 知识查询会话索引表，服务实现类
 */
@Service
public class KnowledgeQuerySessionServiceImpl extends ServiceImpl<KnowledgeQuerySessionMapper, KnowledgeQuerySession> implements KnowledgeQuerySessionService {
    @Qualifier("knowledgeSystemRestQueryClient")
    @Autowired
    private RestClient restClient;

    @Override
    public TableDataInfo getPageList(Long pageNum, Long pageSize, String sessionTitle, Long userId) {
        // 创建Page对象
        Page<KnowledgeQuerySession> knowledgeQuerySessionPage = new Page<>(pageNum, pageSize);
        // 创建LambdaQueryWrapper对象
        LambdaQueryWrapper<KnowledgeQuerySession> knowledgeQuerySessionLambdaQueryWrapper = new LambdaQueryWrapper<>();
        // 设置查询条件
        knowledgeQuerySessionLambdaQueryWrapper
                .eq(KnowledgeQuerySession::getCreateUserId, userId)
                .like(StringUtils.isNotEmpty(sessionTitle), KnowledgeQuerySession::getSessionTitle, sessionTitle)
                .orderByDesc(KnowledgeQuerySession::getCreateTime);
        // 调用baseMapper中分页及带条件查询的方法
        baseMapper.selectPage(knowledgeQuerySessionPage, knowledgeQuerySessionLambdaQueryWrapper);
        // 创建TableDataInfo对象
        TableDataInfo tableDataInfo = new TableDataInfo();
        // 设置总记录数
        tableDataInfo.setTotal(knowledgeQuerySessionPage.getTotal());
        // 设置数据列表
        tableDataInfo.setRows(knowledgeQuerySessionPage.getRecords());
        return tableDataInfo;
    }

    @Override
    public Long createSession(String sessionTitle, Long userId) {
        // 创建KnowledgeQuerySession对象
        KnowledgeQuerySession knowledgeQuerySession = new KnowledgeQuerySession();
        // 设置属性值
        knowledgeQuerySession.setSessionTitle(sessionTitle);
        knowledgeQuerySession.setCreateUserId(userId);
        // 调用baseMapper中插入的方法
        baseMapper.insert(knowledgeQuerySession);
        return knowledgeQuerySession.getId();
    }

    @Override
    public void removeByIdAndUserId(Long id, Long userId) {
        // 1.远程调用掌柜智库删除聊天记录
        restClient
                .delete()
                .uri("/history/{session_id}", id)
                .retrieve()
                .toBodilessEntity();
        // 2.删除当前会话
        lambdaUpdate()
                .set(KnowledgeQuerySession::getIsDeleted, 1)
                .set(KnowledgeQuerySession::getUpdateUserId, userId)
                .set(KnowledgeQuerySession::getUpdateTime, LocalDateTime.now())
                .eq(KnowledgeQuerySession::getId, id)
                .eq(KnowledgeQuerySession::getCreateUserId, userId)
                .update();
    }

    @Override
    public void clearQuerySession(Long userId) {
        // 获取当前用户所有会话的会话id
        List<KnowledgeQuerySession> knowledgeQuerySessionList = lambdaQuery()
                // 设置查询条件
                .eq(KnowledgeQuerySession::getCreateUserId, userId)
                .list();
        List<String> sessionIdList = knowledgeQuerySessionList.stream().map(knowledgeQuerySession -> String.valueOf(knowledgeQuerySession.getId())).toList();
        if (!CollectionUtils.isEmpty(sessionIdList)) {
            // 远程调用掌柜智库删除聊天记录
            restClient
                    .post()
                    .uri("/history/clear_all")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(sessionIdList)
                    .retrieve()
                    .toBodilessEntity();
        }
        // 删除当前用户所有会话
        lambdaUpdate()
                .set(KnowledgeQuerySession::getIsDeleted, 1)
                .set(KnowledgeQuerySession::getUpdateUserId, userId)
                .set(KnowledgeQuerySession::getUpdateTime, LocalDateTime.now())
                .eq(KnowledgeQuerySession::getCreateUserId, userId)
                .update();
    }
}