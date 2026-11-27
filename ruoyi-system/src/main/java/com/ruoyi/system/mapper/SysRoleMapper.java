package com.ruoyi.system.mapper;

import com.ruoyi.common.core.domain.entity.SysRole;

import java.util.List;

/**
 * 角色表，数据层
 */
public interface SysRoleMapper {
    /**
     * 根据条件分页查询角色数据
     */
    public List<SysRole> selectRoleList(SysRole role);

    /**
     * 根据用户ID查询角色
     */
    public List<SysRole> selectRolePermissionByUserId(Long userId);

    /**
     * 查询所有角色
     */
    public List<SysRole> selectRoleAll();

    /**
     * 根据用户ID获取角色选择框列表
     */
    public List<Long> selectRoleListByUserId(Long userId);

    /**
     * 通过角色ID查询角色
     */
    public SysRole selectRoleById(Long roleId);

    /**
     * 根据用户ID查询角色
     */
    public List<SysRole> selectRolesByUserName(String userName);

    /**
     * 校验角色名称是否唯一
     */
    public SysRole checkRoleNameUnique(String roleName);

    /**
     * 校验角色权限是否唯一
     */
    public SysRole checkRoleKeyUnique(String roleKey);

    /**
     * 修改角色信息
     */
    public int updateRole(SysRole role);

    /**
     * 新增角色信息
     */
    public int insertRole(SysRole role);

    /**
     * 通过角色ID删除角色
     */
    public int deleteRoleById(Long roleId);

    /**
     * 批量删除角色信息
     */
    public int deleteRoleByIds(Long[] roleIds);
}