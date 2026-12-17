package com.ruoyi.system.service;

import com.ruoyi.common.core.domain.entity.SysDictData;

import java.util.List;

/**
 * 字典，业务层
 */
public interface ISysDictDataService {
    /**
     * 根据条件分页查询字典数据
     */
    public List<SysDictData> selectDictDataList(SysDictData dictData);

    /**
     * 根据字典类型和字典键值查询字典数据信息
     */
    public String selectDictLabel(String dictType, String dictValue);

    /**
     * 根据字典数据ID查询信息
     */
    public SysDictData selectDictDataById(Long dictCode);

    /**
     * 批量删除字典数据信息
     */
    public void deleteDictDataByIds(Long[] dictCodes);

    /**
     * 新增保存字典数据信息
     */
    public int insertDictData(SysDictData dictData);

    /**
     * 修改保存字典数据信息
     */
    public int updateDictData(SysDictData dictData);
}