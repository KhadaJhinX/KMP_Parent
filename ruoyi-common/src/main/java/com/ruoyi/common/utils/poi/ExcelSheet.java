package com.ruoyi.common.utils.poi;

import java.util.ArrayList;
import java.util.List;

/**
 * 多Sheet导出时的数据信息
 */
public class ExcelSheet<T> {
    /**
     * Sheet名称
     */
    private String sheetName;
    /**
     * 导出数据集合
     */
    private List<T> list;
    /**
     * 数据对应的实体Class
     */
    private Class<T> clazz;
    /**
     * Sheet顶部大标题（可为空）
     */
    private String title;

    public ExcelSheet(String sheetName, List<T> list, Class<T> clazz) {
        this(sheetName, list, clazz, "");
    }

    public ExcelSheet(String sheetName, List<T> list, Class<T> clazz, String title) {
        this.sheetName = sheetName;
        this.list = list != null ? list : new ArrayList<>();
        this.clazz = clazz;
        this.title = title != null ? title : "";
    }

    public String getSheetName() {
        return sheetName;
    }

    public List<T> getList() {
        return list;
    }

    public Class<T> getClazz() {
        return clazz;
    }

    public String getTitle() {
        return title;
    }

    public void setSheetName(String sheetName) {
        this.sheetName = sheetName;
    }

    public void setList(List<T> list) {
        this.list = list;
    }

    public void setClazz(Class<T> clazz) {
        this.clazz = clazz;
    }

    public void setTitle(String title) {
        this.title = title;
    }
}