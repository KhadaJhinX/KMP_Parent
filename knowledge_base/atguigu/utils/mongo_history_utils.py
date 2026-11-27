import json
from datetime import datetime
from typing import Any, Dict, List

from bson import ObjectId
from pymongo import DESCENDING, MongoClient

from atguigu.config.config import mongo_config
from atguigu.tool.logger import logger


class HistoryMongoTool:
    def __init__(self):
        try:
            # 从环境变量中读取基本配置
            # 数据库连接
            self.mongo_url = mongo_config.mongo_url
            # 数据库名称
            self.db_name = mongo_config.mongo_db_name
            # 远程连接对象
            self.client = MongoClient(self.mongo_url)
            # 数据库对象
            self.db = self.client[self.db_name]
            # 集合对象
            self.chat_message = self.db["chat_message"]
            # 创建chat_message的索引结构：基于session_id正序，且基于ts倒序
            # create_index自带幂等性
            self.chat_message.create_index([("session_id", 1), ("ts", -1)])
            logger.info("MongoDB连接成功")
        except Exception as e:
            logger.exception(f"MongoDB连接失败：{e}")
            raise


# 延迟加载
_history_mongo_tool = None


# 预加载
def get_history_mongo_tool() -> HistoryMongoTool:
    global _history_mongo_tool
    if _history_mongo_tool is None:
        _history_mongo_tool = HistoryMongoTool()
    return _history_mongo_tool


def clear_history(session_id: str) -> int:
    """
    清空会话历史记录
    """
    try:
        mongo_tool = get_history_mongo_tool()
        result = mongo_tool.chat_message.delete_many({"session_id": session_id})
        return result.deleted_count
    except Exception as e:
        logger.error(f"删除历史记录失败：{session_id}")
        return 0


def save_chat_message(
    session_id: str,
    role: str,
    text: str,
    rewritten_query: str = "",
    item_names: List[str] = None,
    image_urls: List[str] = None,
    message_id: str = None,
) -> str:
    """
    新增或者更新会话消息
    """
    try:
        mongo_tool = get_history_mongo_tool()
        if message_id:
            document = {
                "session_id": session_id,
                "role": role,
                "text": text,
                "rewritten_query": rewritten_query,
                "item_names": item_names,
                "image_urls": image_urls,
            }
            mongo_tool.chat_message.update_one(
                {"_id": ObjectId(message_id)}, {"$set": document}
            )
            return message_id
        else:
            document = {
                "session_id": session_id,
                "role": role,
                "text": text,
                "rewritten_query": rewritten_query,
                "item_names": item_names,
                "image_urls": image_urls,
                "ts": datetime.now().timestamp(),
            }
            result = mongo_tool.chat_message.insert_one(document)
            return str(result.inserted_id)
    except Exception as e:
        raise RuntimeError(f"保存或更新失败：{session_id}")


def update_message_item_names(ids: List[str], item_names: List[str]) -> int:
    """
    更新当前聊天记录中的商品名字段（通过意图判断获取的）
    """
    try:
        mongo_tool = get_history_mongo_tool()
        # 将str类型的id床换成ObjectId类型
        object_ids = [ObjectId(id) for id in ids]
        result = mongo_tool.chat_message.update_many(
            {"_id": {"$in": object_ids}}, {"$set": {"item_names": item_names}}
        )
        return result.modified_count
    except Exception as e:
        logger.error("更新主体名称失败")
        return 0


def get_recent_messages(session_id: str, limit: int = 10) -> List[Dict[str, Any]]:
    """
    获取聊天历史记录
    """
    try:
        mongo_tool = get_history_mongo_tool()
        cursor = (
            mongo_tool.chat_message.find({"session_id": session_id})
            .sort("ts", DESCENDING)
            .limit(limit)
        )
        return list(cursor)
    except Exception as e:
        logger.error("获取最近历史消息失败")
        return 0


# 定义自定义JSON Encoder，解决原生JSON工具无法序列化ObjectId的问题
class MongoJSONEncoder(json.JSONEncoder):
    def default(self, obj):
        if isinstance(obj, ObjectId):
            return str(obj)
        if isinstance(obj, datetime):
            return obj.isoformat()
        return super().default(obj)


def format_json(data: Any, indent: int = 4, ensure_ascii: bool = False) -> str:
    return json.dumps(
        data, indent=indent, ensure_ascii=ensure_ascii, cls=MongoJSONEncoder
    )


if __name__ == "__main__":
    # 测试保存聊天记录
    inserted_id = save_chat_message(
        "test_001",
        "user222",
        "你好，有烫金机吗？2222",
        message_id="6a588a55faff625ef5c9eccc",
    )
    logger.info(inserted_id)
