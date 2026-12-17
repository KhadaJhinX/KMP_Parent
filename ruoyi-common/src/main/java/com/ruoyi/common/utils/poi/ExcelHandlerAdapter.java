package com.ruoyi.common.utils.poi;

import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.Workbook;

/**
 * Excel数据格式处理适配器
 */
public interface ExcelHandlerAdapter {
    /**
     * 格式化
     */
    Object format(Object value, String[] args, Cell cell, Workbook wb);
}