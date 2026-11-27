import asyncio
import json

import httpx2
from mcp import Client
from mcp.client.streamable_http import streamable_http_client

from atguigu.config.config import mcp_config
from atguigu.query_process.base import NodeBase
from atguigu.query_process.state import QueryGraphState
from atguigu.tool.logger import logger
from atguigu.utils.mongo_history_utils import format_json


class NodeWebSearchMcp(NodeBase):
    """
    节点功能，调用外部搜索引擎补充信息
    """

    # 覆盖基类的name属性，标识节点名称
    name: str = "node_web_search_mcp"

    def process(self, state: QueryGraphState):
        try:
            query = state.get("rewritten_query")
            result = asyncio.run(self._mcp_call(query))
            result_dict = json.loads(result.content[0].text)
            pages = result_dict.get("pages") or []
            docs = []
            for item in pages:
                snippet = item.get("snippet") or ""
                title = item.get("title") or ""
                url = item.get("url") or ""
                docs.append({"title": title, "snippet": snippet, "url": url})
            return {"web_search_docs": docs}
        except Exception as e:
            logger.exception(f"MCP调用失败：{e}")
            return {"web_search_docs": []}

    async def _mcp_call(self, query: str):
        headers = {"Authorization": f"Bearer {mcp_config.api_key}"}
        async with httpx2.AsyncClient(headers=headers, timeout=30.0) as http_client:
            transport = streamable_http_client(
                mcp_config.mcp_base_url,
                http_client=http_client,
                terminate_on_close=False,
            )
            async with Client(
                transport,
                mode="legacy",
                read_timeout_seconds=30,
                cache=None,
            ) as client:
                return await client.call_tool(
                    name="bailian_web_search",
                    arguments={"query": query, "count": 5},
                )


if __name__ == "__main__":
    init_state = {"rewritten_query": "BrotherHAK180烫金机D01WD7001-00如何使用？"}
    node_web_search_mcp = NodeWebSearchMcp()
    result = node_web_search_mcp(init_state)
    logger.info(format_json(result))
