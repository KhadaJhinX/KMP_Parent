from typing import Any, Dict, List, Optional

from pymilvus import AnnSearchRequest, MilvusClient, WeightedRanker

from atguigu.config.config import milvus_config
from atguigu.tool.logger import logger

# 1.定义全局单例对象
_milvus_client = None
# 管理端读写使用强一致：保证删除后立即查询能看到最新切片列表
_CHUNK_ADMIN_CONSISTENCY_LEVEL = "Strong"
_CHUNK_OUTPUT_FIELDS = [
    "chunk_id",
    "document_id",
    "chunk_order",
    "title",
    "parent_title",
    "content",
    "item_name",
    "file_title",
]


# 2.获取全局单例对象（延迟加载）
def get_milvus_client():
    """
    获取Milvus客户端对象
    """
    # 1>如果客户端对象已经被实例化，则获取当前实例化对象
    global _milvus_client
    if _milvus_client is not None:
        return _milvus_client
    if not milvus_config.milvus_url:
        raise ValueError("Milvus URL cannot be empty")
    # 2>如果客户端对象没有被实例化，则创建客户端对象
    _milvus_client = MilvusClient(uri=milvus_config.milvus_url)
    # 3>返回Milvus客户端对象
    return _milvus_client


def escape_milvus_string(value: str) -> str:
    """
    Milvus数据库过滤表达式中字符串的安全转义函数（防止解析失败）
    作用：转义特殊字符（反斜杠、双引号），避免Milvus解析filter时报错
    """
    value = value.replace("\\", "\\\\").replace('"', '\\"').replace("'", "\\'")
    return value


def create_hybrid_search_request(
    dense_vector,
    sparse_vector,
    dense_params=None,
    sparse_params=None,
    expr=None,
    limit=5,
):
    """
    组装混合向量搜索的搜索条件
    """
    if dense_params is None:
        dense_params = {"metric_type": "COSINE"}
    if sparse_params is None:
        sparse_params = {"metric_type": "IP"}
    # 首先构建搜索条件
    request_dense = AnnSearchRequest(
        data=[dense_vector],
        anns_field="dense_vector",
        param=dense_params,
        expr=expr,
        limit=limit,
    )
    request_sparse = AnnSearchRequest(
        data=[sparse_vector],
        anns_field="sparse_vector",
        param=sparse_params,
        expr=expr,
        limit=limit,
    )
    return [request_dense, request_sparse]


def hybrid_search(
    collection_name,
    reqs,
    ranker_weights=(0.5, 0.5),
    norm_score=False,
    limit=5,
    output_fields=None,
):
    try:
        # 1.初始化加权排名器
        rerank = WeightedRanker(
            ranker_weights[0], ranker_weights[1], norm_score=norm_score
        )
        # 2.获取Milvus客户端对象
        client = get_milvus_client()
        # 3.执行向量查询
        res = client.hybrid_search(
            collection_name=collection_name,  # 设置集合名字
            reqs=reqs,
            ranker=rerank,  # 设置排序规则
            limit=limit,
            output_fields=output_fields,
            # search_params=search_params
        )
        logger.info("混合向量搜索完毕")
        return res
    except:
        raise RuntimeError("混合向量搜索失败")


def _parse_chunk_id(chunk_id: str) -> int:
    """将对外使用的字符串切片ID转换为Milvus数字主键"""
    try:
        parsed_chunk_id = int(chunk_id)
    except (TypeError, ValueError) as exc:
        raise ValueError("chunk_id必须为正整数") from exc
    # Milvus主键只接受正整数
    if parsed_chunk_id <= 0:
        raise ValueError("chunk_id必须为正整数")
    return parsed_chunk_id


def list_chunks_by_document_id(document_id: str) -> List[Dict[str, Any]]:
    """查询指定文档的全部主切片"""
    client = get_milvus_client()
    collection_name = milvus_config.chunks_collection
    if not client.has_collection(collection_name):
        logger.warning("切片集合不存在，按空结果返回：collection=%s", collection_name)
        return []
    document_filter = f'document_id=="{escape_milvus_string(document_id)}"'
    return client.query(
        collection_name=collection_name,
        filter=document_filter,
        output_fields=_CHUNK_OUTPUT_FIELDS,
        limit=16384,
        # 等待QueryNode追平最新时间戳，避免读到删除前的旧快照
        consistency_level=_CHUNK_ADMIN_CONSISTENCY_LEVEL,
    )


def get_chunk(document_id: str, chunk_id: str) -> Optional[Dict[str, Any]]:
    """按文档ID和切片ID查询唯一主切片"""
    client = get_milvus_client()
    collection_name = milvus_config.chunks_collection
    if not client.has_collection(collection_name):
        logger.warning("切片集合不存在，按空结果返回：collection=%s", collection_name)
        return None
    parsed_chunk_id = _parse_chunk_id(chunk_id)
    document_filter = f'document_id=="{escape_milvus_string(document_id)}"'
    chunk_filter = f"{document_filter} and chunk_id == {parsed_chunk_id}"
    chunk_list = client.query(
        collection_name=collection_name,
        filter=chunk_filter,
        output_fields=_CHUNK_OUTPUT_FIELDS,
        limit=1,
        # 等待QueryNode追平最新时间戳，避免读到删除前的旧快照
        consistency_level=_CHUNK_ADMIN_CONSISTENCY_LEVEL,
    )
    return chunk_list[0] if chunk_list else None


def insert_chunk(chunk: Dict[str, Any]) -> str:
    """新增主切片并以字符串返回Milvus自增主键"""
    client = get_milvus_client()
    collection_name = milvus_config.chunks_collection
    inserted_result = client.insert(
        collection_name=collection_name,
        data=[chunk],
        # 写请求同步使用强一致，保证写成功后立即可查，与读端形成写后读闭环
        consistency_level=_CHUNK_ADMIN_CONSISTENCY_LEVEL,
    )
    inserted_ids = inserted_result.get("ids", [])
    # 未返回主键时平台无法建立切片引用，应将本次写入视为失败
    if not inserted_ids:
        raise RuntimeError("Milvus新增切片未返回主键")
    return str(inserted_ids[0])


def update_chunk(chunk: Dict[str, Any]) -> None:
    """覆盖更新主切片的正文、标题和向量，同时保留原主键与次序"""
    client = get_milvus_client()
    collection_name = milvus_config.chunks_collection
    updated_chunk = dict(chunk)
    updated_chunk["chunk_id"] = _parse_chunk_id(str(chunk.get("chunk_id", "")))
    # 主切片集合启用了AutoID；显式允许写入已有主键，才能在upsert时保留原chunk_id
    client.alter_collection_properties(
        collection_name=collection_name,
        properties={"allow_insert_auto_id": "true"},
    )
    client.upsert(
        collection_name=collection_name,
        data=[updated_chunk],
        # upsert在Milvus内部是delete+insert，同样需要强一致才能立即覆盖旧内容
        consistency_level=_CHUNK_ADMIN_CONSISTENCY_LEVEL,
    )


def delete_chunk(document_id: str, chunk_id: str) -> None:
    """按文档ID和切片ID删除主切片，不影响其他文档"""
    client = get_milvus_client()
    collection_name = milvus_config.chunks_collection
    parsed_chunk_id = _parse_chunk_id(chunk_id)
    document_filter = f'document_id=="{escape_milvus_string(document_id)}"'
    chunk_filter = f"{document_filter} and chunk_id == {parsed_chunk_id}"
    client.delete(
        collection_name=collection_name,
        filter=chunk_filter,
        # 等待QueryNode追平最新时间戳，避免读到删除前的旧快照
        consistency_level=_CHUNK_ADMIN_CONSISTENCY_LEVEL,
    )


def delete_chunks_by_document_id(document_id: str) -> None:
    """按文档ID物理删除全部主切片，不影响其他文档"""
    client = get_milvus_client()
    collection_name = milvus_config.chunks_collection
    document_filter = f'document_id=="{escape_milvus_string(document_id)}"'
    client.delete(
        collection_name=collection_name,
        filter=document_filter,
        # 等待QueryNode追平最新时间戳，避免读到删除前的旧快照
        consistency_level=_CHUNK_ADMIN_CONSISTENCY_LEVEL,
    )


def fetch_chunks_by_chunk_ids(
    collection_name: str,
    chunk_ids,
    *,
    output_fields=None,
    batch_size: int = 100,
):
    """
    通过chunk_id（主键）批量查询切片字段
    """
    client = get_milvus_client()
    if not collection_name:
        return []
    if output_fields is None:
        # 默认返回字段需与collection schema保持一致
        output_fields = ["chunk_id", "content", "title", "file_title", "item_name"]
    results = []
    # 分批，避免一次性过大
    for i in range(0, len(chunk_ids), batch_size):
        batch = chunk_ids[i : i + batch_size]
        #  get（主键直取）
        try:
            got = client.get(
                collection_name=collection_name, ids=batch, output_fields=output_fields
            )
            if got:
                results.extend(got)
            continue
        except Exception as e:
            logger.error(f"Milvus get()查询失败：{e}")
    return results
