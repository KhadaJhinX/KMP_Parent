package com.ruoyi.generator.service;

import com.ruoyi.generator.domain.GenTableColumn;

import java.util.List;

/**
 * 业务字段，服务层
 */
public interface IGenTableColumnService {
    /**
     * 查询业务字段列表
     */
    public List<GenTableColumn> selectGenTableColumnListByTableId(Long tableId);

    /**
     * 新增业务字段
     */
    public int insertGenTableColumn(GenTableColumn genTableColumn);

    /**
     * 修改业务字段
     */
    public int updateGenTableColumn(GenTableColumn genTableColumn);

    /**
     * 删除业务字段信息
     */
    public int deleteGenTableColumnByIds(String ids);
}