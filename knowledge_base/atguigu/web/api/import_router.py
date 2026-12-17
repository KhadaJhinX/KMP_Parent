from pathlib import Path

import uvicorn
from fastapi import BackgroundTasks, Depends, FastAPI, File, UploadFile, status
from starlette.middleware.cors import CORSMiddleware
from starlette.responses import FileResponse

from atguigu.core.deps import get_import_file_service, get_knowledge_units_service
from atguigu.schema.task_schema import (
    ChunkWriteRequest,
    DeleteChunkResponse,
    DeleteDocumentChunksResponse,
    KnowledgeChunkMutationResponse,
    KnowledgeChunkPageResponse,
    UploadResponse,
)
from atguigu.services.import_file_service import ImportFileService
from atguigu.services.knowledge_units_service import KnowledgeUnitsService

# 1.定义应用
app = FastAPI(
    title="掌柜智库：文档导入", description="当前文档是掌柜智库文档导入相关接口的定义"
)
# 2.跨域
app.add_middleware(
    CORSMiddleware,
    allow_origins=["*"],  # 允许的源
    allow_credentials=True,  # 允许携带Cookie
    allow_methods=["*"],  # 允许的请求方法
    allow_headers=["*"],  # 允许的请求头
)


# 3.静态页面的加载
@app.get("/import.html")
async def get_import_page():
    html_path = Path(__file__).absolute().parent.parent / "page" / "import.html"
    return FileResponse(html_path)


# 4.文件上传
@app.post(
    "/upload",
    summary="上传文件接口",
    description="自动触发知识库导入的工作流",
    response_model=UploadResponse,
)
async def upload_file(
    background_tasks: BackgroundTasks,
    file: UploadFile = File(..., description="需要上传的文件（pdf、md）"),
    service: ImportFileService = Depends(get_import_file_service),
):
    """
    上传文件接口
    """
    upload_context = service.process_upload_file(file)
    # 启动后台任务，调用工作流
    background_tasks.add_task(service.run_graph_task, upload_context)
    return UploadResponse(message="文件上传成功", task_id=upload_context["task_id"])


@app.get(
    "/status/{task_id}",
    summary="任务状态查询接口",
    description="前端根据task_id对此接口进行定时轮询",
    response_model_exclude_none=True,
)
async def get_task_progress(
    task_id: str, service: ImportFileService = Depends(get_import_file_service)
):
    task_info = service.get_task_info_result(task_id)
    return task_info


@app.get(
    "/knowledge-units/{document_id}/chunks", response_model=KnowledgeChunkPageResponse
)
async def page_chunks_endpoint(
    document_id: str,
    page_num: int = 1,
    page_size: int = 10,
    service: KnowledgeUnitsService = Depends(get_knowledge_units_service),
):
    """分页查询知识单元的主切片"""
    return service.page_chunks(document_id, page_num, page_size)


@app.post(
    "/knowledge-units/{document_id}/chunks",
    response_model=KnowledgeChunkMutationResponse,
    status_code=status.HTTP_201_CREATED,
)
async def add_chunk_endpoint(
    document_id: str,
    request: ChunkWriteRequest,
    service: KnowledgeUnitsService = Depends(get_knowledge_units_service),
):
    """在知识单元末尾新增主切片"""
    return service.add_chunk(document_id, request)


@app.delete(
    "/knowledge-units/{document_id}/chunks",
    response_model=DeleteDocumentChunksResponse,
)
async def delete_document_chunks_endpoint(
    document_id: str,
    service: KnowledgeUnitsService = Depends(get_knowledge_units_service),
):
    """按文档ID物理删除知识单元的全部主切片"""
    return service.delete_document_chunks(document_id)


@app.put(
    "/knowledge-units/{document_id}/chunks/{chunk_id}",
    response_model=KnowledgeChunkMutationResponse,
)
async def update_chunk_endpoint(
    document_id: str,
    chunk_id: str,
    request: ChunkWriteRequest,
    service: KnowledgeUnitsService = Depends(get_knowledge_units_service),
):
    """修改指定主切片"""
    return service.update_chunk(document_id, chunk_id, request)


@app.delete(
    "/knowledge-units/{document_id}/chunks/{chunk_id}",
    response_model=DeleteChunkResponse,
)
async def delete_chunk_endpoint(
    document_id: str,
    chunk_id: str,
    service: KnowledgeUnitsService = Depends(get_knowledge_units_service),
):
    """删除指定主切片"""
    return service.delete_chunk(document_id, chunk_id)


# 启动项目
if __name__ == "__main__":
    uvicorn.run(app, host="0.0.0.0", port=8000)
