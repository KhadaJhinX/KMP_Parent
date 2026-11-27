import numpy as np
from pymilvus.model.hybrid import BGEM3EmbeddingFunction

from atguigu.config.config import embedding_config
from atguigu.tool.logger import logger

# 1.定义一个全局单例对象
_bge_m3_ef = None


# 2. 获取全局单例对象（延迟加载）
def get_bge_m3_ef():
    # 1>如果模型已经被实例化，则获取当前实例化对象
    global _bge_m3_ef
    if _bge_m3_ef is not None:
        return _bge_m3_ef
    # 2>如果模型没有被实例化，创建模型客户端对象
    # 如果本地bge_m3_path没有模型，则会自动下载
    _bge_m3_ef = BGEM3EmbeddingFunction(
        model_name=embedding_config.bge_m3_path,
        device=embedding_config.bge_device,  # 如果未开启cuda（没有GPU），则无法开启半精度推理
        use_fp16=embedding_config.bge_fp16,
    )
    # 3>返回模型客户端
    return _bge_m3_ef


# 3. 生成嵌入式向量
def generate_embeddings(texts):
    model = get_bge_m3_ef()
    docs_embeddings = model.encode_documents(texts)
    # scipy稀疏行必须先生成dict，才能按非零维度做L2归一化
    sparse_vectors = [
        {int(k): float(v) for k, v in zip(row.indices, row.data)}
        for row in docs_embeddings["sparse"]
    ]
    return {
        "dense": [emb.tolist() for emb in docs_embeddings["dense"]],
        # 稀疏向量在此统一归一化，保证写入和检索两侧的向量尺度一致
        "sparse": [normalize_sparse_vector(vector) for vector in sparse_vectors],
    }


def normalize_sparse_vector(sparse_vec):
    """
    对稀疏向量做L2归一化（仅处理非零维度，不影响零维度）
    """
    if not sparse_vec:  # 空向量直接返回
        return sparse_vec
    # 提取非零维度的数值
    values = np.array(list(sparse_vec.values()), dtype=np.float64)
    # 计算L2范数（避免除以0）
    l2_norm = np.linalg.norm(values)
    if l2_norm < 1e-9:  # 范数接近0时，直接返回原向量（避免除零错误）
        return sparse_vec
    # 归一化：每个数值除以L2范数
    normalized_values = values / l2_norm
    # 重建稀疏向量 dict
    return dict(zip(sparse_vec.keys(), normalized_values))


if __name__ == "__main__":
    docs = [
        "Artificial intelligence was founded as an academic discipline in 1956.",
        "Alan Turing was the first person to conduct substantial research in AI.",
        "Born in Maida Vale, London, Turing was raised in southern England.",
    ]
    result = generate_embeddings(docs)
    logger.info(result)
