package com.ruoyi.system.mapper;

import com.ruoyi.system.domain.SysRoleMenu;

import java.util.List;

/**
 * 角色与菜单关联表，数据层
 */
public interface SysRoleMenuMapper {
    /**
     * 查询菜单使用数量
     */
    public int checkMenuExistRole(Long menuId);

    /**
     * 通过角色ID删除角色和菜单关联
     */
    public int deleteRoleMenuByRoleId(Long roleId);

    /**
     * 批量删除角色菜单关联信息
     */
    public int deleteRoleMenu(Long[] ids);

    /**
     * 批量新增角色菜单信息
     */
    public int batchRoleMenu(List<SysRoleMenu> roleMenuList);
}