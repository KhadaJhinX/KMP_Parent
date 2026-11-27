package com.ruoyi.system.service;

import com.ruoyi.common.core.domain.TreeSelect;
import com.ruoyi.common.core.domain.entity.SysMenu;
import com.ruoyi.system.domain.vo.RouterVo;

import java.util.List;
import java.util.Set;

/**
 * 菜单，业务层
 */
public interface ISysMenuService {
    /**
     * 根据用户查询系统菜单列表
     */
    public List<SysMenu> selectMenuList(Long userId);

    /**
     * 根据用户查询系统菜单列表
     */
    public List<SysMenu> selectMenuList(SysMenu menu, Long userId);

    /**
     * 根据用户ID查询权限
     */
    public Set<String> selectMenuPermsByUserId(Long userId);

    /**
     * 根据角色ID查询权限
     */
    public Set<String> selectMenuPermsByRoleId(Long roleId);

    /**
     * 根据用户ID查询菜单树信息
     */
    public List<SysMenu> selectMenuTreeByUserId(Long userId);

    /**
     * 根据角色ID查询菜单树信息
     */
    public List<Long> selectMenuListByRoleId(Long roleId);

    /**
     * 构建前端路由所需要的菜单
     */
    public List<RouterVo> buildMenus(List<SysMenu> menus);

    /**
     * 构建前端所需要树结构
     */
    public List<SysMenu> buildMenuTree(List<SysMenu> menus);

    /**
     * 构建前端所需要下拉树结构
     */
    public List<TreeSelect> buildMenuTreeSelect(List<SysMenu> menus);

    /**
     * 根据菜单ID查询信息
     */
    public SysMenu selectMenuById(Long menuId);

    /**
     * 是否存在菜单子节点
     */
    public boolean hasChildByMenuId(Long menuId);

    /**
     * 查询菜单是否存在角色
     */
    public boolean checkMenuExistRole(Long menuId);

    /**
     * 新增保存菜单信息
     */
    public int insertMenu(SysMenu menu);

    /**
     * 修改保存菜单信息
     */
    public int updateMenu(SysMenu menu);

    /**
     * 保存菜单排序
     */
    public void updateMenuSort(String[] menuIds, String[] orderNums);

    /**
     * 删除菜单管理信息
     */
    public int deleteMenuById(Long menuId);

    /**
     * 校验菜单名称是否唯一
     */
    public boolean checkMenuNameUnique(SysMenu menu);

    /**
     * 校验路由组合是否唯一
     */
    public boolean checkRouteConfigUnique(SysMenu menu);
}