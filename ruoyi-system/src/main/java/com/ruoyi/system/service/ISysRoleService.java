package com.ruoyi.system.service;

import com.ruoyi.common.core.domain.entity.SysRole;
import com.ruoyi.system.domain.SysUserRole;

import java.util.List;
import java.util.Set;

/**
 * 角色业务层
 */
public interface ISysRoleService {
    /**
     * 根据条件分页查询角色数据
     */
    public List<SysRole> selectRoleList(SysRole role);

    /**
     * 根据用户ID查询角色列表
     */
    public List<SysRole> selectRolesByUserId(Long userId);

    /**
     * 根据用户ID查询角色权限
     */
    public Set<String> selectRolePermissionByUserId(Long userId);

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
     * 校验角色名称是否唯一
     */
    public boolean checkRoleNameUnique(SysRole role);

    /**
     * 校验角色权限是否唯一
     */
    public boolean checkRoleKeyUnique(SysRole role);

    /**
     * 校验角色是否允许操作
     */
    public void checkRoleAllowed(SysRole role);

    /**
     * 校验角色是否有数据权限
     */
    public void checkRoleDataScope(Long... roleIds);

    /**
     * 通过角色ID查询角色使用数量
     */
    public int countUserRoleByRoleId(Long roleId);

    /**
     * 新增保存角色信息
     */
    public int insertRole(SysRole role);

    /**
     * 修改保存角色信息
     */
    public int updateRole(SysRole role);

    /**
     * 修改角色状态
     */
    public int updateRoleStatus(SysRole role);

    /**
     * 修改数据权限信息
     */
    public int authDataScope(SysRole role);

    /**
     * 通过角色ID删除角色
     */
    public int deleteRoleById(Long roleId);

    /**
     * 批量删除角色信息
     */
    public int deleteRoleByIds(Long[] roleIds);

    /**
     * 取消授权用户角色
     */
    public int deleteAuthUser(SysUserRole userRole);

    /**
     * 批量取消授权用户角色
     */
    public int deleteAuthUsers(Long roleId, Long[] userIds);

    /**
     * 批量选择授权用户角色
     */
    public int insertAuthUsers(Long roleId, Long[] userIds);
}