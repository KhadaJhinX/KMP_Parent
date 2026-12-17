package com.ruoyi.generator.service;

import com.ruoyi.generator.domain.GenTable;

import java.util.List;
import java.util.Map;

/**
 * 业务，服务层
 */
public interface IGenTableService {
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
     * 查询业务信息
     */
    public GenTable selectGenTableById(Long id);

    /**
     * 修改业务
     */
    public void updateGenTable(GenTable genTable);

    /**
     * 删除业务信息
     */
    public void deleteGenTableByIds(Long[] tableIds);

    /**
     * 创建表
     */
    public boolean createTable(String sql);

    /**
     * 导入表结构
     */
    public void importGenTable(List<GenTable> tableList, String tplWebType, String operName);

    /**
     * 预览代码
     */
    public Map<String, String> previewCode(Long tableId);

    /**
     * 生成代码（下载方式）
     */
    public byte[] downloadCode(String tableName);

    /**
     * 生成代码（自定义路径）
     */
    public void generatorCode(String tableName);

    /**
     * 同步数据库
     */
    public void synchDb(String tableName);

    /**
     * 批量生成代码（下载方式）
     */
    public byte[] downloadCode(String[] tableNames);

    /**
     * 修改保存参数校验
     */
    public void validateEdit(GenTable genTable);
}