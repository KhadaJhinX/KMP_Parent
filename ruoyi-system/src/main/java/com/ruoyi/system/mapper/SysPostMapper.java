package com.ruoyi.system.mapper;

import com.ruoyi.system.domain.SysPost;

import java.util.List;

/**
 * 岗位信息，数据层
 */
public interface SysPostMapper {
    /**
     * 查询岗位数据集合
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
     * 查询用户所属岗位组
     */
    public List<SysPost> selectPostsByUserName(String userName);

    /**
     * 删除岗位信息
     */
    public int deletePostById(Long postId);

    /**
     * 批量删除岗位信息
     */
    public int deletePostByIds(Long[] postIds);

    /**
     * 修改岗位信息
     */
    public int updatePost(SysPost post);

    /**
     * 新增岗位信息
     */
    public int insertPost(SysPost post);

    /**
     * 校验岗位名称
     */
    public SysPost checkPostNameUnique(String postName);

    /**
     * 校验岗位编码
     */
    public SysPost checkPostCodeUnique(String postCode);
}