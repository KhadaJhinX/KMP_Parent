package com.ruoyi.system.service;

import com.ruoyi.system.domain.SysNotice;

import java.util.List;
import java.util.Map;

/**
 * 公告已读记录，服务层
 */
public interface ISysNoticeReadService {
    /**
     * 标记已读（幂等，重复调用不报错）
     */
    public void markRead(Long noticeId, Long userId);

    /**
     * 查询某用户未读公告数量
     */
    public int selectUnreadCount(Long userId);

    /**
     * 查询公告列表并标记当前用户已读状态（用于首页展示）
     */
    public List<SysNotice> selectNoticeListWithReadStatus(Long userId, int limit);

    /**
     * 批量标记已读
     */
    public void markReadBatch(Long userId, Long[] noticeIds);

    /**
     * 查询已阅读某公告的用户列表
     */
    public List<Map<String, Object>> selectReadUsersByNoticeId(Long noticeId, String searchValue);

    /**
     * 删除公告时清理对应已读记录
     */
    public void deleteByNoticeIds(Long[] noticeIds);
}