package com.atguigu.kmp.service.impl;

import com.atguigu.kmp.entity.KnowledgeFaqLog;
import com.atguigu.kmp.mapper.KnowledgeFaqLogMapper;
import com.atguigu.kmp.service.KnowledgeFaqLogService;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import org.springframework.stereotype.Service;

/**
 * FAQ成功访问日志表，服务实现类
 */
@Service
public class KnowledgeFaqLogServiceImpl extends ServiceImpl<KnowledgeFaqLogMapper, KnowledgeFaqLog> implements KnowledgeFaqLogService {
}