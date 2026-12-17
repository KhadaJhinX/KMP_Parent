package com.atguigu.kmp.client;

import io.milvus.client.MilvusServiceClient;
import io.milvus.grpc.DataType;
import io.milvus.param.ConnectParam;
import io.milvus.param.IndexType;
import io.milvus.param.MetricType;
import io.milvus.param.R;
import io.milvus.param.collection.CreateCollectionParam;
import io.milvus.param.collection.FieldType;
import io.milvus.param.collection.HasCollectionParam;
import io.milvus.param.collection.LoadCollectionParam;
import io.milvus.param.index.CreateIndexParam;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.stereotype.Component;

import java.util.concurrent.TimeUnit;

/**
 * Milvus向量库的接入配置类：创建全局复用的客户端，并保证问题簇Collection可用
 */
@Data
@Slf4j
@Component
public class KnowledgeMilvusClient {
    // 向量维度，必须与百炼Embedding返回的维度一致
    @Value("${kmp.milvus.embedding-dimension:1024}")
    private int embeddingDimension;
    // Milvus服务地址
    @Value("${kmp.milvus.host:127.0.0.1}")
    private String milvusHost;
    // Milvus gRPC端口
    @Value("${kmp.milvus.port:19530}")
    private int milvusPort;
    // 目标数据库名
    @Value("${kmp.milvus.database-name:default}")
    private String milvusDatabaseName;
    // 问题簇向量表名
    @Value("${kmp.milvus.collection-name:kmp_question_cluster}")
    private String collectionName;

    /**
     * 创建Milvus客户端，并在建表完成后交给业务层复用
     */
    @Bean(destroyMethod = "close")
    public MilvusServiceClient milvusServiceClient() {
        // 按匿名方式连接（服务端未开启认证）；本机环境偶发较慢，放宽连接与RPC超时
        MilvusServiceClient client = new MilvusServiceClient(ConnectParam.newBuilder()
                .withHost(milvusHost).withPort(milvusPort)
                .withDatabaseName(milvusDatabaseName)
                .withConnectTimeout(30, TimeUnit.SECONDS)
                .withRpcDeadline(30, TimeUnit.SECONDS)
                .build());
        // 启动阶段兜底建表
        initializeCollection(client);
        return client;
    }

    /**
     * 创建固定四字段Collection、IVF_FLAT索引并加载到内存（幂等）
     */
    private void initializeCollection(MilvusServiceClient client) {
        // 表已存在则直接返回
        R<Boolean> exists = client.hasCollection(HasCollectionParam.newBuilder()
                .withCollectionName(collectionName).build());
        if (Boolean.TRUE.equals(exists.getData())) {
            return;
        }
        // 字段一：问题簇主键，使用MySQL自增ID（AutoID关闭）
        FieldType clusterId = FieldType
                .newBuilder()
                .withName("question_cluster_id")
                .withDataType(DataType.Int64)
                .withPrimaryKey(true)
                .withAutoID(false)
                .build();
        // 字段二：知识单元ID，作为标量过滤字段
        FieldType unitId = FieldType
                .newBuilder()
                .withName("knowledge_unit_id")
                .withDataType(DataType.Int64)
                .build();
        // 字段三：知识单元名称
        FieldType itemName = FieldType
                .newBuilder()
                .withName("item_name")
                .withDataType(DataType.VarChar)
                .withMaxLength(200)
                .build();
        // 字段四：稠密向量
        FieldType embedding = FieldType
                .newBuilder()
                .withName("embedding")
                .withDataType(DataType.FloatVector)
                .withDimension(embeddingDimension)
                .build();
        // 建表
        client.createCollection(
                CreateCollectionParam
                        .newBuilder()
                        .withCollectionName(collectionName)
                        .withFieldTypes(java.util.List.of(clusterId, unitId, itemName, embedding))
                        .build()
        );
        // 建向量索引：IVF_FLAT+余弦相似度，同步等待索引构建完成
        client.createIndex(
                CreateIndexParam
                        .newBuilder()
                        .withCollectionName(collectionName)
                        .withFieldName("embedding")
                        .withIndexName("question_cluster_embedding_idx")
                        .withIndexType(IndexType.IVF_FLAT)
                        .withMetricType(MetricType.COSINE)
                        .withSyncMode(true)
                        .build()
        );
        // 加载到内存，SyncLoad保证返回时表已可检索
        client.loadCollection(
                LoadCollectionParam
                        .newBuilder()
                        .withCollectionName(collectionName)
                        .withSyncLoad(true)
                        .build()
        );
    }
}