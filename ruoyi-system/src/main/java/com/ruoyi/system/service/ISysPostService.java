package com.ruoyi.system.service;

import com.ruoyi.system.domain.SysPost;

import java.util.List;

/**
 * 岗位信息，服务层
 */
public interface ISysPostService {
    /**
     * 查询岗位信息集合
     */
    public List<SysPost> selectPostList(SysPost post);

    /**
     * 查询所有岗位
     */
    public List<SysPost> selectPostAll();

    /**
     * 通过岗位ID查询岗位信息
     */
    public SysPost selectPostById(Long postId);

    /**
     * 根据用户ID获取岗位选择框列表
     */
    public List<Long> selectPostListByUserId(Long userId);

    /**
     * 校验岗位名称
     */
    public boolean checkPostNameUnique(SysPost post);

    /**
     * 校验岗位编码
     */
    public boolean checkPostCodeUnique(SysPost post);

    /**
     * 通过岗位ID查询岗位使用数量
     */
    public int countUserPostById(Long postId);

    /**
     * 删除岗位信息
     */
    public int deletePostById(Long postId);

    /**
     * 批量删除岗位信息
     */
    public int deletePostByIds(Long[] postIds);

    /**
     * 新增保存岗位信息
     */
    public int insertPost(SysPost post);

    /**
     * 修改保存岗位信息
     */
    public int updatePost(SysPost post);
}