import axios from "axios";
const importApiBase = (
  import.meta.env.VITE_APP_KNOWLEDGE_IMPORT_API_BASE || ""
).replace(/\/$/, "");
/** 判断部署环境是否已配置外部知识库服务地址 */
export function isKnowledgeImportApiConfigured() {
  return Boolean(importApiBase);
}
/**
 * 将单个文件直传外部知识库，不携带若依令牌或者Cookie
 */
export async function uploadKnowledgeFile(file, requestOptions = {}) {
  if (!isKnowledgeImportApiConfigured()) {
    throw new Error("外部知识库服务未配置");
  }
  const formData = new FormData();
  formData.append("file", file, file.name);
  const response = await axios.post(`${importApiBase}/upload`, formData, {
    // 覆盖request.js设置的全局JSON请求头，避免Axios将FormData序列化成JSON
    headers: { "Content-Type": "multipart/form-data" },
    signal: requestOptions.signal,
    onUploadProgress: requestOptions.onUploadProgress,
    timeout: 120000,
    withCredentials: false,
  });
  return response.data;
}
