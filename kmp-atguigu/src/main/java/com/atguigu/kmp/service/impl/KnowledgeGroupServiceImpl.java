package com.atguigu.kmp.service.impl;

import com.atguigu.kmp.entity.KnowledgeGroup;
import com.atguigu.kmp.mapper.KnowledgeGroupMapper;
import com.atguigu.kmp.service.KnowledgeGroupService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.system.mapper.SysUserMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class KnowledgeGroupServiceImpl extends ServiceImpl<KnowledgeGroupMapper, KnowledgeGroup> implements KnowledgeGroupService {
    @Autowired
    private SysUserMapper sysUserMapper;

    @Override
    public TableDataInfo getPageList(Long pageNum, Long pageSize, String knowledgeGroupName) {
        // 创建Page对象
        Page<KnowledgeGroup> knowledgeGroupPage = new Page<>(pageNum, pageSize);
        // 创建LambdaQueryWrapper对象
        LambdaQueryWrapper<KnowledgeGroup> knowledgeGroupLambdaQueryWrapper = new LambdaQueryWrapper<>();
        // 封装查询条件
        knowledgeGroupLambdaQueryWrapper
                // 按照知识库的名字模块查询
                .like(StringUtils.hasText(knowledgeGroupName), KnowledgeGroup::getKnowledgeGroupName, knowledgeGroupName)
                // 按照创建时间降序排序
                .orderByDesc(KnowledgeGroup::getCreateTime);
        // 调用KnowledgeGroupMapper中的分页及带条件查询的方法
        baseMapper.selectPage(knowledgeGroupPage, knowledgeGroupLambdaQueryWrapper);
        // 创建TableDataInfo对象
        TableDataInfo tableDataInfo = new TableDataInfo();
        // 设置总记录数
        tableDataInfo.setTotal(knowledgeGroupPage.getTotal());
        // 设置当前页的数据
        tableDataInfo.setRows(knowledgeGroupPage.getRecords());
        return tableDataInfo;
    }

    @Override
    public Long saveKnowledgeGroup(KnowledgeGroup knowledgeGroup) {
        // 调用baseMapper中insert方法
        baseMapper.insert(knowledgeGroup);
        // 获取当前知识组的id
        Long id = knowledgeGroup.getId();
        // 获取创建人的id
        Long createUserId = knowledgeGroup.getCreateUserId();
        // 判断是否是默认组
        isDefaultGroup(knowledgeGroup, createUserId, id);
        return id;
    }

    @Override
    public KnowledgeGroup getKnowledgeGroupById(Long id) {
        // 调用baseMapper中根据id查询的方法
        KnowledgeGroup knowledgeGroup = baseMapper.selectById(id);
        // 获取创建人的id
        Long createUserId = knowledgeGroup.getCreateUserId();
        // 根据创建人id查询创建人的名称
        String userName = sysUserMapper.selectUserById(createUserId).getUserName();
        // 设置创建人的名称
        knowledgeGroup.setCreateUserName(userName);
        // 获取更新人的id
        Long updateUserId = knowledgeGroup.getUpdateUserId();
        if (null != updateUserId) {
            // 根据更新人id查询更新人的名称
            String updateUserName = sysUserMapper.selectUserById(updateUserId).getUserName();
            // 设置更新人的名称
            knowledgeGroup.setUpdateUserName(updateUserName);
        }
        return knowledgeGroup;
    }

    @Override
    public void updateKnowledgeGroupById(KnowledgeGroup knowledgeGroup) {
        // 调用baseMapper中根据id更新的方法
        baseMapper.updateById(knowledgeGroup);
        // 判断当前知识组是否是默认组
        isDefaultGroup(knowledgeGroup, knowledgeGroup.getUpdateUserId(), knowledgeGroup.getId());
    }

    @Override
    public void removeKnowledgeGroupById(Long id) {
        // 判断当前知识组是否是默认的知识组
        KnowledgeGroup knowledgeGroup = baseMapper.selectById(id);
        // 获取当前知识组是否是默认组
        Integer isDefault = knowledgeGroup.getIsDefault();
        if (Integer.valueOf(1).equals(isDefault)) {
            // 是默认组不能删除
            throw new ServiceException("当前知识组是默认组，不能删除");
        }
        // 调用baseMapper中根据id删除的方法
        baseMapper.deleteById(id);
    }

    @Override
    public List<KnowledgeGroup> getGroupOptions() {
        List<KnowledgeGroup> knowledgeGroupList = lambdaQuery()
                // 设置查询的字段
                .select(KnowledgeGroup::getId, KnowledgeGroup::getKnowledgeGroupName, KnowledgeGroup::getIsDefault)
                // 按照是否默认排序
                .orderByDesc(KnowledgeGroup::getIsDefault)
                // 按照创建时间排序
                .orderByDesc(KnowledgeGroup::getCreateTime)
                // 查询所有数据
                .list();
        return knowledgeGroupList;
    }

    // 判断是否是默认组
    private void isDefaultGroup(KnowledgeGroup knowledgeGroup, Long createUserId, Long id) {
        // 获取当前知识组是否是默认组
        Integer isDefault = knowledgeGroup.getIsDefault();
        if (Integer.valueOf(1).equals(isDefault)) {
            // 当前知识组是默认组，需要将其他所有的知识组改为非默认
            // 创建LambdaUpdateWrapper对象
            LambdaUpdateWrapper<KnowledgeGroup> knowledgeGroupLambdaUpdateWrapper = new LambdaUpdateWrapper<>();
            // 设置要更新的字段
            knowledgeGroupLambdaUpdateWrapper
                    .set(KnowledgeGroup::getIsDefault, 0)
                    .set(KnowledgeGroup::getUpdateTime, LocalDateTime.now())
                    .set(KnowledgeGroup::getUpdateUserId, createUserId)
                    // 设置查询条件：非当前组的其他组（id不是当前组id的其他组）
                    .ne(KnowledgeGroup::getId, id);
            // 调用baseMapper中带条件更新的方法
            baseMapper.update(null, knowledgeGroupLambdaUpdateWrapper);
        }
    }
}