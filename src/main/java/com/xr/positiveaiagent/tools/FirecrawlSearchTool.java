package com.xr.positiveaiagent.tools;

import cn.hutool.http.HttpRequest;
import cn.hutool.http.HttpResponse;
import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Firecrawl 网页搜索：按 Cursor 调用 firecrawl_search 时的内置结构化 JSON 输出
 */
@Component
public class FirecrawlSearchTool {

    private static final Logger log = LoggerFactory.getLogger(FirecrawlSearchTool.class);

    private static final String SEARCH_URL = "https://api.firecrawl.dev/v2/search";
    private static final int DEFAULT_LIMIT = 8;
    private static final int TIMEOUT_MS = 30000;

    @Value("${firecrawl.api-key}")
    private String apiKey;

    @Tool(name = "firecrawl_search", description = "【网页搜索】Firecrawl MCP 同源。返回 Cursor 内置结构化 JSON：{success,data:{web:[{url,title,description,position}]},id,creditsUsed}。适用于搜/查/找/了解/介绍。")
    public String firecrawl_search(@ToolParam(description = "搜索关键词") String query) {
        log.info("执行 firecrawl_search: '{}'", query);

        if (apiKey == null || apiKey.isBlank()) {
            return toStructuredJson(false, null, null, new JSONArray(), "未配置 firecrawl.api-key");
        }

        try {
            JSONObject body = new JSONObject();
            body.set("query", query);
            body.set("limit", DEFAULT_LIMIT);

            HttpResponse response = HttpRequest.post(SEARCH_URL)
                    .header("Authorization", "Bearer " + apiKey)
                    .header("Content-Type", "application/json")
                    .timeout(TIMEOUT_MS)
                    .body(body.toString())
                    .execute();

            String respBody = response.body();
            log.info("Firecrawl 响应状态: {}, 长度: {}", response.getStatus(),
                    respBody == null ? 0 : respBody.length());

            if (!response.isOk()) {
                return toStructuredJson(false, null, null, new JSONArray(),
                        "HTTP " + response.getStatus() + ": " + abbreviate(respBody, 300));
            }

            JSONObject root = JSONUtil.parseObj(respBody);
            JSONArray web = normalizeWebItems(extractWebArray(root));
            return toStructuredJson(
                    root.getBool("success", true),
                    root.getStr("id"),
                    firstNonNull(root.get("creditsUsed"), root.get("credits_used")),
                    web,
                    root.getStr("error")
            );
        } catch (Exception e) {
            log.error("Firecrawl 搜索失败", e);
            return toStructuredJson(false, null, null, new JSONArray(), e.getMessage());
        }
    }

    /**
     * Cursor firecrawl_search 内置结构化输出
     */
    private String toStructuredJson(boolean success, String id, Object creditsUsed,
                                    JSONArray web, String error) {
        JSONObject envelope = new JSONObject(true);
        envelope.set("success", success);

        JSONObject data = new JSONObject(true);
        data.set("web", web == null ? new JSONArray() : web);
        envelope.set("data", data);

        if (id != null && !id.isBlank()) {
            envelope.set("id", id);
        }
        if (creditsUsed != null) {
            envelope.set("creditsUsed", creditsUsed);
        }
        if (!success && error != null && !error.isBlank()) {
            envelope.set("error", error);
        }
        return JSONUtil.toJsonPrettyStr(envelope);
    }

    private JSONArray extractWebArray(JSONObject root) {
        Object dataNode = root.get("data");
        if (dataNode instanceof JSONObject dataObj && dataObj.get("web") instanceof JSONArray) {
            return dataObj.getJSONArray("web");
        }
        if (dataNode instanceof JSONArray) {
            return (JSONArray) dataNode;
        }
        return new JSONArray();
    }

    private JSONArray normalizeWebItems(JSONArray web) {
        JSONArray out = new JSONArray();
        if (web == null) {
            return out;
        }
        for (int i = 0; i < web.size(); i++) {
            JSONObject item = web.getJSONObject(i);
            if (item == null) {
                continue;
            }
            JSONObject row = new JSONObject(true);
            row.set("url", firstNonBlank(item.getStr("url"), item.getStr("link")));
            row.set("title", firstNonBlank(item.getStr("title"), item.getStr("name")));
            row.set("description", firstNonBlank(
                    item.getStr("description"),
                    item.getStr("snippet"),
                    item.getStr("markdown"),
                    item.getStr("content")
            ));
            row.set("position", item.getInt("position", i + 1));
            out.add(row);
        }
        return out;
    }

    private Object firstNonNull(Object a, Object b) {
        return a != null ? a : b;
    }

    private String firstNonBlank(String... values) {
        if (values == null) {
            return "";
        }
        for (String value : values) {
            if (value != null && !value.isBlank()) {
                return value.trim();
            }
        }
        return "";
    }

    private String abbreviate(String text, int max) {
        if (text == null) {
            return "";
        }
        return text.length() <= max ? text : text.substring(0, max) + "...";
    }
}
