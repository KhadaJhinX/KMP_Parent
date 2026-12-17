package com.ruoyi.generator.mapper;

import com.ruoyi.generator.domain.GenTable;

import java.util.List;

/**
 * 业务，数据层
 */
public interface GenTableMapper {
    /**
     * 查询业务列表
     */
    public List<GenTable> selectGenTableList(GenTable genTable);

    /**
     * 查询据库列表
     */
    public List<GenTable> selectDbTableList(GenTable genTable);

    /**
     * 查询据库列表
     */
    public List<GenTable> selectDbTableListByNames(String[] tableNames);

    /**
     * 查询所有表信息
     */
    public List<GenTable> selectGenTableAll();

    /**
     * 查询表ID业务信息
     */
    public GenTable selectGenTableById(Long id);

    /**
     * 查询表名称业务信息
     */
    public GenTable selectGenTableByName(String tableName);

    /**
     * 新增业务
     */
    public int insertGenTable(GenTable genTable);

    /**
     * 修改业务
     */
    public int updateGenTable(GenTable genTable);

    /**
     * 批量删除业务
     */
    public int deleteGenTableByIds(Long[] ids);

    /**
     * 创建表
     */
    public int createTable(String sql);
}