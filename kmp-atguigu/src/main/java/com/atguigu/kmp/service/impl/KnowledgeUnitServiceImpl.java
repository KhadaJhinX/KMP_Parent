package com.atguigu.kmp.service.impl;

import com.atguigu.kmp.dto.DeleteDocumentChunksResponse;
import com.atguigu.kmp.dto.KnowledgeChunk;
import com.atguigu.kmp.dto.KnowledgeChunkPageResponse;
import com.atguigu.kmp.dto.KnowledgeUnitDto;
import com.atguigu.kmp.entity.KnowledgeGroup;
import com.atguigu.kmp.entity.KnowledgeUnit;
import com.atguigu.kmp.mapper.KnowledgeUnitMapper;
import com.atguigu.kmp.service.KnowledgeGroupService;
import com.atguigu.kmp.service.KnowledgeUnitService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.system.mapper.SysUserMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;
import org.springframework.web.client.RestClient;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@Service
public class KnowledgeUnitServiceImpl extends ServiceImpl<KnowledgeUnitMapper, KnowledgeUnit> implements KnowledgeUnitService {
    @Autowired
    private KnowledgeGroupService knowledgeGroupService;
    @Value("${kmp.minio-public-endpoint}")
    private String minioEndpoint;
    @Autowired
    private SysUserMapper sysUserMapper;
    @Qualifier("knowledgeSystemRestClient")
    @Autowired
    private RestClient restClient;

    @Override
    public TableDataInfo getPageList(KnowledgeUnitDto knowledgeUnitDto) {
        // 获取分页数据
        Long pageNum = knowledgeUnitDto.getPageNum();
        Long pageSize = knowledgeUnitDto.getPageSize();
        // 创建Page对象
        Page<KnowledgeUnit> knowledgeUnitPage = new Page<>(pageNum, pageSize);
        // 创建LambdaQueryWrapper对象
        LambdaQueryWrapper<KnowledgeUnit> knowledgeUnitLambdaQueryWrapper = new LambdaQueryWrapper<>();
        // 获取查询条件
        String knowledgeUnitName = knowledgeUnitDto.getKnowledgeUnitName();
        Long knowledgeGroupId = knowledgeUnitDto.getKnowledgeGroupId();
        // 设置查询条件
        knowledgeUnitLambdaQueryWrapper
                .like(StringUtils.isNotEmpty(knowledgeUnitName), KnowledgeUnit::getKnowledgeUnitName, knowledgeUnitName)
                .eq(null != knowledgeGroupId, KnowledgeUnit::getKnowledgeGroupId, knowledgeGroupId)
                .orderByDesc(KnowledgeUnit::getCreateTime);
        // 调用baseMapper中分页查询的方法
        baseMapper.selectPage(knowledgeUnitPage, knowledgeUnitLambdaQueryWrapper);
        // 获取当前页的数据
        List<KnowledgeUnit> records = knowledgeUnitPage.getRecords();
        // 根据知识单元中知识组的id查询知识组的名称
        // 判断当前页的数据是否为空
        if (!CollectionUtils.isEmpty(records)) {
            // 获取知识单元中所有的知识组id：List<KnowledgeUnit>转换为List<Long>
            List<Long> knowledgeGroupIdList = records.stream().map(KnowledgeUnit::getKnowledgeGroupId).toList();
            // 根据知识组的id获取所有的知识组
            List<KnowledgeGroup> knowledgeGroups = knowledgeGroupService.listByIds(knowledgeGroupIdList);
            // 将List<KnowledgeGroup>转换成Map<Long,String>
            Map<Long, String> knowledgeGroupMap = knowledgeGroups.stream().collect(Collectors.toMap(KnowledgeGroup::getId, KnowledgeGroup::getKnowledgeGroupName));
            // 给知识单元设置知识组的名字
            records.forEach(knowledgeUnit -> {
                // 从map中根据知识组的id获取知识组的名称
                String knowledgeGroupName = knowledgeGroupMap.get(knowledgeUnit.getKnowledgeGroupId());
                // 设置知识组的名称
                knowledgeUnit.setKnowledgeGroupName(knowledgeGroupName);
                // 拼接原始文件的下载地址
                String originalFileDownloadUrl = minioEndpoint + knowledgeUnit.getOriginalFileDownloadUrl();
                // 设置原始文件的下载地址
                knowledgeUnit.setOriginalFileDownloadUrl(originalFileDownloadUrl);
            });
        }
        // 创建TableDateInfo对象
        TableDataInfo tableDataInfo = new TableDataInfo();
        // 设置总记录数
        tableDataInfo.setTotal(knowledgeUnitPage.getTotal());
        // 设置当前页的数据
        tableDataInfo.setRows(records);
        return tableDataInfo;
    }

    @Override
    public KnowledgeUnit getKnowledgeUnitById(Long id) {
        // 调用baseMapper中根据id查询的方法
        KnowledgeUnit knowledgeUnit = baseMapper.selectById(id);
        // 查询知识单元的名称
        String knowledgeGroupName = knowledgeGroupService.getById(knowledgeUnit.getKnowledgeGroupId()).getKnowledgeGroupName();
        // 设置知识组的名称
        knowledgeUnit.setKnowledgeGroupName(knowledgeGroupName);
        // 拼接原始文件的下载地址
        String originalFileDownloadUrl = minioEndpoint + knowledgeUnit.getOriginalFileDownloadUrl();
        // 设置原始文件的下载地址
        knowledgeUnit.setOriginalFileDownloadUrl(originalFileDownloadUrl);
        // 设置创建人的名称
        knowledgeUnit.setCreateUserName(sysUserMapper.selectUserById(knowledgeUnit.getCreateUserId()).getUserName());
        // 获取更新人的id
        Long updateUserId = knowledgeUnit.getUpdateUserId();
        if (null != updateUserId) {
            String userName = sysUserMapper.selectUserById(updateUserId).getUserName();
            // 设置更新人的名字
            knowledgeUnit.setUpdateUserName(userName);
        }
        return knowledgeUnit;
    }

    @Override
    public void removeKnowledgeUnitById(Long id) {
        // 获取文档id
        String documentId = baseMapper.selectById(id).getDocumentId();
        // 远程调用掌柜智库根据文档id批量删除对应的切片
        DeleteDocumentChunksResponse deleteDocumentChunksResponse = restClient
                .delete()
                .uri("/knowledge-units/{document_id}/chunks", documentId)
                .retrieve()
                .body(DeleteDocumentChunksResponse.class);
        // 获取删除的切片的数量
        Long deletedCount = deleteDocumentChunksResponse.getDeletedCount();
        log.info("知识单元对应的切片删除成功，删除的切片数量：{}", deletedCount);
        // 调用baseMapper中根据id删除的方法
        baseMapper.deleteById(id);
    }

    @Override
    public KnowledgeChunkPageResponse getChunksByUnitId(Long id, Integer pageNum, Integer pageSize, Long userId) {
        // 调用baseMapper中根据id查询的方法获取知识单元对象
        KnowledgeUnit knowledgeUnit = baseMapper.selectById(id);
        // 获取文档id
        String documentId = knowledgeUnit.getDocumentId();
        // 使用RestClient远程调用掌柜智库获取切片信息
        KnowledgeChunkPageResponse knowledgeChunkPageResponse = restClient
                .get()
                .uri(uriBuilder ->
                        uriBuilder.path("/knowledge-units/{document_id}/chunks")
                                .queryParam("page_num", pageNum)
                                .queryParam("page_size", pageSize)
                                .build(documentId)
                )
                .retrieve()
                .body(KnowledgeChunkPageResponse.class);
        // 更新知识单元中切片的总数量和总长度
        updateKnowledgeUnitChunkCountAndTotalLength(documentId, userId, knowledgeChunkPageResponse.getChunkCount(), knowledgeChunkPageResponse.getTotalTextLength());
        return knowledgeChunkPageResponse;
    }

    @Override
    public KnowledgeChunk addChunk(Long id, KnowledgeChunk knowledgeChunk, Long userId) {
        // 调用baseMapper中根据id查询的方法
        KnowledgeUnit knowledgeUnit = baseMapper.selectById(id);
        // 获取文档id
        String documentId = knowledgeUnit.getDocumentId();
        // 远程调用掌柜智库的接口添加切片
        KnowledgeChunk returnKnowledgeChunk = restClient
                .post()
                .uri("/knowledge-units/{document_id}/chunks", documentId)
                // 设置请求数据的类型
                .contentType(MediaType.APPLICATION_JSON)
                // 设置请求体
                .body(knowledgeChunk)
                .retrieve()
                // 设置响应体
                .body(KnowledgeChunk.class);
        // 更新知识单元中切片的总数量和总长度
        updateKnowledgeUnitChunkCountAndTotalLength(documentId, userId, returnKnowledgeChunk.getChunkCount(), returnKnowledgeChunk.getTotalTextLength());
        return returnKnowledgeChunk;
    }

    @Override
    public KnowledgeChunk updateChunk(Long id, String chunkId, KnowledgeChunk knowledgeChunk, Long userId) {
        // 根据文档id
        String documentId = baseMapper.selectById(id).getDocumentId();
        // 远程调用掌柜智库更新切片的接口
        KnowledgeChunk returnKnowledgeChunk = restClient
                .put()
                .uri("/knowledge-units/{document_id}/chunks/{chunk_id}", documentId, chunkId)
                .contentType(MediaType.APPLICATION_JSON)
                .body(knowledgeChunk)
                .retrieve()
                .body(KnowledgeChunk.class);
        // 更新知识单元中切片的总数量和总长度
        updateKnowledgeUnitChunkCountAndTotalLength(documentId, userId, returnKnowledgeChunk.getChunkCount(), returnKnowledgeChunk.getTotalTextLength());
        return returnKnowledgeChunk;
    }

    @Override
    public void deleteChunk(Long id, String chunkId, Long userId) {
        // 获取文档id
        String documentId = baseMapper.selectById(id).getDocumentId();
        // 远程调用掌柜智库删除切片
        KnowledgeChunk knowledgeChunk = restClient
                .delete()
                .uri("/knowledge-units/{document_id}/chunks/{chunk_id}", documentId, chunkId)
                .retrieve()
                .body(KnowledgeChunk.class);
        // 更新知识单元中切片的总数量和总长度
        updateKnowledgeUnitChunkCountAndTotalLength(documentId, userId, knowledgeChunk.getChunkCount(), knowledgeChunk.getTotalTextLength());
    }

    // 调用掌柜智库之后更新知识单元中切片的总数量和总长度
    private void updateKnowledgeUnitChunkCountAndTotalLength(String documentId, Long userId, Long chunkCount, Long totalTextLength) {
        lambdaUpdate()
                .set(KnowledgeUnit::getChunkCount, chunkCount)
                .set(KnowledgeUnit::getTotalTextLength, totalTextLength)
                .set(KnowledgeUnit::getUpdateUserId, userId)
                .set(KnowledgeUnit::getUpdateTime, LocalDateTime.now())
                .eq(KnowledgeUnit::getDocumentId, documentId)
                .update();
    }
}