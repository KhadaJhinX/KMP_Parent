package com.atguigu.kmp.service;

import com.atguigu.kmp.entity.KnowledgeQuerySession;
import com.baomidou.mybatisplus.spring.service.IService;
import com.ruoyi.common.core.page.TableDataInfo;

/**
 * 知识查询会话索引表，服务类
 */
public interface KnowledgeQuerySessionService extends IService<KnowledgeQuerySession> {
    /**
     * 分页及带条件的查询
     */
    TableDataInfo getPageList(Long pageNum, Long pageSize, String sessionTitle, Long userId);

    /**
     * 创建新会话
     */
    Long createSession(String sessionTitle, Long userId);

    /**
     * 根据用户id和id删除会话
     */
    void removeByIdAndUserId(Long id, Long userId);

    /**
     * 清除用户全部会话
     */
    void clearQuerySession(Long userId);
}