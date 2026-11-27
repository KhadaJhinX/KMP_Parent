import copy
import hashlib
import json
import os
import shutil
import uuid
from datetime import datetime
from typing import Dict
from urllib.parse import quote

from atguigu.config.config import file_upload_config, minio_config
from atguigu.import_process.main_graph2 import KBImportWorkflow
from atguigu.tool.logger import logger
from atguigu.utils.minio_utils import get_minio_client
from atguigu.utils.task_utils import (
    TASK_STATUS_COMPLETED,
    TASK_STATUS_FAILED,
    TASK_STATUS_PROCESSING,
    add_done_task,
    add_running_task,
    get_task_info,
    set_task_result,
    update_task_status,
)


class ImportFileService:
    def get_task_info_result(self, task_id: str):
        task_info: Dict = get_task_info(task_id)
        return task_info

    # 4.后台任务
    def run_graph_task(self, upload_context: Dict[str, str]):
        task_id = upload_context["task_id"]
        try:
            # 1.更新任务的全局状态为处理中
            update_task_status(task_id, TASK_STATUS_PROCESSING)
            # 2.定义初始化状态
            init_state = {
                "task_id": task_id,
                "local_file_path": upload_context["local_file_path"],
                "local_dir": upload_context["local_dir"],
                "document_id": upload_context["document_id"],
                "file_sha256": upload_context["file_sha256"],
                "original_file_download_url": upload_context[
                    "original_file_download_url"
                ],
            }

            # 3.启动工作流
            # 保留Milvus节点回填了chunk_id的状态
            final_milvus_state = None
            for chunk in KBImportWorkflow.create_and_run(init_state, stream=True):
                for node_name, node_result in chunk.items():
                    logger.info(f"[{task_id}]完成节点{node_name}")
                    # 只保存已回填主键的主切片状态作为平台统计依据
                    if node_name == "node_import_milvus":
                        final_milvus_state = copy.deepcopy(node_result)
            # 没有Milvus结果说明核心入库节点未成功执行，任务不得进入完成态
            if final_milvus_state is None:
                raise RuntimeError("导入流程未返回Milvus主切片结果")
            final_chunks = final_milvus_state.get("chunks", [])
            item_name = str(final_milvus_state.get("item_name", "")).strip()
            # 平台使用该名称建立知识单元并关联后续问答
            if not item_name or len(item_name) > 128:
                raise RuntimeError("导入流程识别出的item_name为空或者超过128个字符")
            result = {
                "document_id": upload_context["document_id"],
                "item_name": item_name,
                "original_file_download_url": upload_context[
                    "original_file_download_url"
                ],
                "file_sha256": upload_context["file_sha256"],
                "chunk_count": len(final_chunks),
                "total_text_length": sum(
                    len(chunk.get("content", "")) for chunk in final_chunks
                ),
            }
            set_task_result(task_id, "result", json.dumps(result, ensure_ascii=False))
            update_task_status(task_id, TASK_STATUS_COMPLETED)
        except Exception as e:
            update_task_status(task_id, TASK_STATUS_FAILED)
            logger.error(f"{task_id}任务执行失败：{e}", exc_info=True)

    def _calculate_file_sha256(self, import_file_path: str) -> str:
        """分块计算本地原文件的SHA-256，避免大文件一次性读入内存"""
        sha256 = hashlib.sha256()
        with open(import_file_path, "rb") as import_file:
            # 分块读取直到文件结束，兼顾摘要准确性与内存占用
            while True:
                file_block = import_file.read(1024 * 1024)
                # 读取到空字节表示文件处理完成
                if not file_block:
                    break
                sha256.update(file_block)
        return sha256.hexdigest()

    def process_upload_file(self, file):
        # 1.构建服务器本地的文件存储目录
        data_based_root_dir = file_upload_config.data_based_root_dir
        data_dir = os.path.join(data_based_root_dir, datetime.now().strftime("%Y%m%d"))
        # 2.生成唯一任务标识
        task_id = str(uuid.uuid4())
        # document_id是文档主切片的稳定边界，不复用任务ID
        document_id = str(uuid.uuid4())
        # 3.对文件上传的任务进行追踪（正在执行）
        add_running_task(task_id, "upload_file")
        # 4.构建一个本地任务目录
        local_dir = os.path.join(data_dir, task_id)
        os.makedirs(local_dir, exist_ok=True)
        local_file_path = os.path.join(local_dir, file.filename)
        # 5.将上传的文件保存到服务器的本地目录中
        with open(local_file_path, "wb") as file_buffer:
            shutil.copyfileobj(file.file, file_buffer, length=1024 * 1024)
        # 6.将文件上传到MinIO
        try:
            minio_client = get_minio_client()
            minio_bucket_name = minio_config.bucket_name
            minio_object_name = (
                f"pdf_files/{datetime.now().strftime('%Y%m%d')}/{file.filename}"
            )
            minio_client.fput_object(
                minio_bucket_name, minio_object_name, local_file_path
            )
        except Exception as e:
            logger.warning(f"文件上传到MinIO失败：{e}")
        encoded_object_name = quote(minio_object_name, safe="/")
        original_file_download_url = f"/{minio_bucket_name}/{encoded_object_name}"
        file_sha256 = self._calculate_file_sha256(local_file_path)
        upload_context = {
            "task_id": task_id,
            "document_id": document_id,
            "local_dir": local_dir,
            "local_file_path": local_file_path,
            "original_file_download_url": original_file_download_url,
            "file_sha256": file_sha256,
        }
        # 7.对文件上传任务进行追踪（已完成）
        add_done_task(task_id, "upload_file")
        return upload_context
