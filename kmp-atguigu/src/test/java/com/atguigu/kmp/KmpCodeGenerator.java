package com.atguigu.kmp;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.generator.FastAutoGenerator;
import com.baomidou.mybatisplus.generator.config.OutputFile;
import com.ruoyi.common.core.controller.BaseController;

import java.util.Collections;

/**
 * 知识库模块MyBatis Plus基础代码生成器
 */
public final class KmpCodeGenerator {
    public static void main(String[] args) {
        // 数据库凭据只从环境变量读取，避免将密码提交到代码仓库
        String databaseUrl = "jdbc:mysql://127.0.0.1:3306/kmp?useUnicode=true&characterEncoding=UTF-8&serverTimezone=Asia/Shanghai";
        String databaseUsername = System.getenv().getOrDefault("KMP_DB_USERNAME", "root");
        String databasePassword = System.getenv().getOrDefault("KMP_DB_PASSWORD", "");
        String moduleRoot = System.getProperty("user.dir") + "/kmp-atguigu";
        FastAutoGenerator.create(databaseUrl, databaseUsername, databasePassword)
                .globalConfig(builder -> builder
                        .author("atguigu")
                        .disableOpenDir()
                        .outputDir(moduleRoot + "/src/main/java"))
                .packageConfig(builder -> builder
                        .parent("com.atguigu.kmp")
                        .entity("entity1")
                        .mapper("mapper")
                        .service("service")
                        .serviceImpl("service.impl")
                        .controller("controller")
                        // 配置Mapper XML文件生成路径
                        .pathInfo(Collections.singletonMap(
                                OutputFile.xml,
                                moduleRoot + "/src/main/resources/mapper")))
                .strategyConfig(builder -> builder
                        // 配置需要生成的所有表名
                        .addInclude(
                                "kmp_knowledge_import_task",
                                "kmp_knowledge_query_session",
                                "kmp_knowledge_auth",
                                "kmp_knowledge_question_cluster",
                                "kmp_knowledge_question_cluster_check_task",
                                "kmp_knowledge_query_log",
                                "kmp_knowledge_faq_log")
                        .addTablePrefix("kmp_")
                        .entityBuilder()
                        .enableLombok()
                        .idType(IdType.AUTO)
                        .logicDeleteColumnName("is_deleted")
                        .serviceBuilder()
                        .formatServiceFileName("%sService")
                        .formatServiceImplFileName("%sServiceImpl")
                        .controllerBuilder()
                        .enableRestStyle()
                        .superClass(BaseController.class))
                .execute();
    }
}