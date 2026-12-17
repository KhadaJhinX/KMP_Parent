package com.ruoyi.system.service;

import com.ruoyi.system.domain.SysNotice;

import java.util.List;

/**
 * 公告，服务层
 */
public interface ISysNoticeService {
    /**
     * 查询公告信息
     */
    public SysNotice selectNoticeById(Long noticeId);

    /**
     * 查询公告列表
     */
    public List<SysNotice> selectNoticeList(SysNotice notice);

    /**
     * 新增公告
     */
    public int insertNotice(SysNotice notice);

    /**
     * 修改公告
     */
    public int updateNotice(SysNotice notice);

    /**
     * 删除公告信息
     */
    public int deleteNoticeById(Long noticeId);

    /**
     * 批量删除公告信息
     */
    public int deleteNoticeByIds(Long[] noticeIds);
}