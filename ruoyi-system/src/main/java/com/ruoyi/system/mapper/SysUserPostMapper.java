package com.ruoyi.system.mapper;

import com.ruoyi.system.domain.SysUserPost;

import java.util.List;

/**
 * 用户与岗位关联表，数据层
 */
public interface SysUserPostMapper {
    /**
     * 通过用户ID删除用户和岗位关联
     */
    public int deleteUserPostByUserId(Long userId);

    /**
     * 通过岗位ID查询岗位使用数量
     */
    public int countUserPostById(Long postId);

    /**
     * 批量删除用户和岗位关联
     */
    public int deleteUserPost(Long[] ids);

    /**
     * 批量新增用户岗位信息
     */
    public int batchUserPost(List<SysUserPost> userPostList);
}