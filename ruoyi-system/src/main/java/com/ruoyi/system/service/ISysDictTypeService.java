package com.ruoyi.system.service;

import com.ruoyi.common.core.domain.entity.SysDictData;
import com.ruoyi.common.core.domain.entity.SysDictType;

import java.util.List;

/**
 * 字典，业务层
 */
public interface ISysDictTypeService {
    /**
     * 根据条件分页查询字典类型
     */
    public List<SysDictType> selectDictTypeList(SysDictType dictType);

    /**
     * 根据所有字典类型
     */
    public List<SysDictType> selectDictTypeAll();

    /**
     * 根据字典类型查询字典数据
     */
    public List<SysDictData> selectDictDataByType(String dictType);

    /**
     * 根据字典类型ID查询信息
     */
    public SysDictType selectDictTypeById(Long dictId);

    /**
     * 根据字典类型查询信息
     */
    public SysDictType selectDictTypeByType(String dictType);

    /**
     * 批量删除字典信息
     */
    public void deleteDictTypeByIds(Long[] dictIds);

    /**
     * 加载字典缓存数据
     */
    public void loadingDictCache();

    /**
     * 清空字典缓存数据
     */
    public void clearDictCache();

    /**
     * 重置字典缓存数据
     */
    public void resetDictCache();

    /**
     * 新增保存字典类型信息
     */
    public int insertDictType(SysDictType dictType);

    /**
     * 修改保存字典类型信息
     */
    public int updateDictType(SysDictType dictType);

    /**
     * 校验字典类型称是否唯一
     */
    public boolean checkDictTypeUnique(SysDictType dictType);
}