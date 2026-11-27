package com.ruoyi.generator.mapper;

import com.ruoyi.generator.domain.GenTableColumn;

import java.util.List;

/**
 * 业务字段，数据层
 */
public interface GenTableColumnMapper {
    /**
     * 根据表名称查询列信息
     */
    public List<GenTableColumn> selectDbTableColumnsByName(String tableName);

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
     * 删除业务字段
     */
    public int deleteGenTableColumns(List<GenTableColumn> genTableColumns);

    /**
     * 批量删除业务字段
     */
    public int deleteGenTableColumnByIds(Long[] ids);
}