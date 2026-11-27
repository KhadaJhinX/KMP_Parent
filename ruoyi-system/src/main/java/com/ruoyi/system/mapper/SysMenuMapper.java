package com.ruoyi.system.mapper;

import com.ruoyi.common.core.domain.entity.SysMenu;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 菜单表，数据层
 */
public interface SysMenuMapper {
    /**
     * 查询系统菜单列表
     */
    public List<SysMenu> selectMenuList(SysMenu menu);

    /**
     * 根据用户所有权限
     */
    public List<String> selectMenuPerms();

    /**
     * 根据用户查询系统菜单列表
     */
    public List<SysMenu> selectMenuListByUserId(SysMenu menu);

    /**
     * 根据角色ID查询权限
     */
    public List<String> selectMenuPermsByRoleId(Long roleId);

    /**
     * 根据用户ID查询权限
     */
    public List<String> selectMenuPermsByUserId(Long userId);

    /**
     * 根据用户ID查询菜单
     */
    public List<SysMenu> selectMenuTreeAll();

    /**
     * 根据用户ID查询菜单
     */
    public List<SysMenu> selectMenuTreeByUserId(Long userId);

    /**
     * 根据角色ID查询菜单树信息
     */
    public List<Long> selectMenuListByRoleId(@Param("roleId") Long roleId, @Param("menuCheckStrictly") boolean menuCheckStrictly);

    /**
     * 根据菜单ID查询信息
     */
    public SysMenu selectMenuById(Long menuId);

    /**
     * 是否存在菜单子节点
     */
    public int hasChildByMenuId(Long menuId);

    /**
     * 新增菜单信息
     */
    public int insertMenu(SysMenu menu);

    /**
     * 修改菜单信息
     */
    public int updateMenu(SysMenu menu);

    /**
     * 保存菜单排序
     */
    public void updateMenuSort(SysMenu menu);

    /**
     * 删除菜单管理信息
     */
    public int deleteMenuById(Long menuId);

    /**
     * 校验菜单名称是否唯一
     */
    public SysMenu checkMenuNameUnique(@Param("menuName") String menuName, @Param("parentId") Long parentId);

    /**
     * 根据路由路径或名称查询菜单信息（用于唯一性校验）
     */
    public List<SysMenu> selectMenusByPathOrRouteName(@Param("path") String path, @Param("routeName") String routeName);
}