package com.ruoyi.system.mapper;

import com.ruoyi.system.domain.SysNotice;

import java.util.List;

/**
 * 通知公告表，数据层
 */
public interface SysNoticeMapper {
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
     * 批量删除公告
     */
    public int deleteNoticeById(Long noticeId);

    /**
     * 批量删除公告信息
     */
    public int deleteNoticeByIds(Long[] noticeIds);
}