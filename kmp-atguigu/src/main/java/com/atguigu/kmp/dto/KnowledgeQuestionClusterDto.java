package com.atguigu.kmp.dto;

import lombok.Data;

@Data
public class KnowledgeQuestionClusterDto {
    private Long pageNum;
    private Long pageSize;
    private String knowledgeUnitName;
    private String standardQuestion;
    private Integer status;
}