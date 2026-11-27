from functools import lru_cache

from atguigu.services.import_file_service import ImportFileService
from atguigu.services.knowledge_units_service import KnowledgeUnitsService
from atguigu.services.query_service import QueryService


@lru_cache
def get_knowledge_units_service() -> KnowledgeUnitsService:
    return KnowledgeUnitsService()


@lru_cache
def get_import_file_service() -> ImportFileService:
    return ImportFileService()


@lru_cache
def get_query_service() -> QueryService:
    return QueryService()
