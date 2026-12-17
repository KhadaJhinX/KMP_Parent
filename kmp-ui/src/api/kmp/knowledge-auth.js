import request from "@/utils/request";
/**
 * 分页查询知识组权限配置概览
 */
export function listKnowledgeAuth(query) {
  return request({
    url: "/kmp/knowledgeAuth/list",
    method: "get",
    params: query,
  });
}
/**
 * 查询指定知识组的完整权限配置
 */
export function getKnowledgeAuth(knowledgeGroupId) {
  return request({
    url: "/kmp/knowledgeAuth/" + knowledgeGroupId,
    method: "get",
  });
}
/**
 * 全量替换指定知识组的权限配置
 */
export function saveKnowledgeAuth(knowledgeGroupId, submitForm) {
  return request({
    url: "/kmp/knowledgeAuth/" + knowledgeGroupId,
    method: "put",
    data: submitForm,
  });
}
