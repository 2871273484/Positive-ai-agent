package com.xr.positiveaiagent.tools;

import cn.hutool.http.HttpUtil;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * 必应搜索工具类 - 免费搜索
 */
public class BingSearchTool {

    private static final Logger log = LoggerFactory.getLogger(BingSearchTool.class);

    // 必应搜索地址
    private static final String BING_SEARCH_URL = "https://cn.bing.com/search";

    // User-Agent
    private static final String USER_AGENT = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36";

    /**
     * 通过必应搜索查询信息
     */
    @Tool(description = "【搜索互联网信息】用于搜索、查询、查找、了解任何信息。适用于：故事、新闻、攻略、知识、产品信息等。只要用户说'搜'、'查'、'找'、'了解'、'介绍'，就用这个工具！")
    public String searchWeb(@ToolParam String query) {
        log.info("执行必应搜索: '{}'", query);
        
        try {
            // URL 编码查询关键词
            String encodedQuery = URLEncoder.encode(query, StandardCharsets.UTF_8);
            
            // 构建搜索 URL
            String searchUrl = BING_SEARCH_URL + "?q=" + encodedQuery;
            
            log.info("搜索 URL: {}", searchUrl);
            
            // 发送 HTTP 请求获取搜索结果页面
            String html = HttpUtil.createGet(searchUrl)
                    .header("User-Agent", USER_AGENT)
                    .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,image/webp,*/*;q=0.8")
                    .header("Accept-Language", "zh-CN,zh;q=0.9,en;q=0.8")
                    .header("Accept-Encoding", "gzip, deflate")
                    .header("Connection", "keep-alive")
                    .timeout(15000)
                    .execute()
                    .body();
            
            log.info("获取到页面内容，长度: {} 字符", html.length());
            
            // 解析 HTML
            List<SearchResult> results = parseBingResults(html);
            
            if (results.isEmpty()) {
                log.warn("未找到搜索结果");
                return "没有找到与 '" + query + "' 相关的搜索结果，请尝试使用不同的关键词";
            }
            
            log.info("搜索成功，找到 {} 个结果", results.size());
            
            // 格式化搜索结果
            return formatSearchResults(results, query);
            
        } catch (Exception e) {
            log.error("搜索必应时发生错误", e);
            return "搜索时发生错误: " + e.getMessage() + "，请稍后重试";
        }
    }
    
    /**
     * 解析必应搜索结果页面
     */
    private List<SearchResult> parseBingResults(String html) {
        List<SearchResult> results = new ArrayList<>();
        
        try {
            Document doc = Jsoup.parse(html);
            
            // 必应搜索结果的选择器
            Elements resultElements = doc.select("li.b_algo");
            
            if (resultElements.isEmpty()) {
                log.warn("未找到搜索结果容器");
                log.debug("页面前1000字符: {}", html.substring(0, Math.min(1000, html.length())));
                return results;
            }
            
            log.info("找到 {} 个搜索结果", resultElements.size());
            
            for (Element element : resultElements) {
                try {
                    SearchResult result = new SearchResult();
                    
                    // 提取标题和链接
                    Element titleElement = element.selectFirst("h2 a");
                    if (titleElement != null) {
                        result.title = titleElement.text().trim();
                        result.link = titleElement.attr("href");
                    }
                    
                    // 提取摘要
                    Element snippetElement = element.selectFirst("p, div.b_caption p");
                    if (snippetElement != null) {
                        result.snippet = snippetElement.text().trim();
                    }
                    
                    // 只添加有标题的结果
                    if (result.title != null && !result.title.isEmpty()) {
                        results.add(result);
                        log.info("✓ 解析结果 {}: {}", results.size(), result.title);
                        
                        // 最多返回 5 条结果
                        if (results.size() >= 5) {
                            break;
                        }
                    }
                } catch (Exception e) {
                    log.debug("解析单个搜索结果时出错: {}", e.getMessage());
                }
            }
            
            log.info("成功解析 {} 条搜索结果", results.size());
            
        } catch (Exception e) {
            log.error("解析必应搜索结果时出错", e);
        }
        
        return results;
    }
    
    /**
     * 格式化搜索结果
     */
    private String formatSearchResults(List<SearchResult> results, String query) {
        StringBuilder sb = new StringBuilder();
        sb.append("\n");
        sb.append("╔════════════════════════════════════════════════════════════╗\n");
        sb.append("║  必应搜索结果: ").append(query).append("\n");
        sb.append("║  共找到 ").append(results.size()).append(" 个结果\n");
        sb.append("╚════════════════════════════════════════════════════════════╝\n");
        sb.append("\n");
        
        for (int i = 0; i < results.size(); i++) {
            SearchResult result = results.get(i);
            
            sb.append("\n");
            sb.append("┌────────────────────────────────────────────────────────────┐\n");
            sb.append("│ 结果 ").append(i + 1).append("\n");
            sb.append("└────────────────────────────────────────────────────────────┘\n");
            sb.append("\n");
            
            // 标题
            if (result.title != null && !result.title.isEmpty()) {
                sb.append("【标题】\n");
                sb.append(result.title).append("\n\n");
            }
            
            // 链接
            if (result.link != null && !result.link.isEmpty()) {
                sb.append("【网页链接】\n");
                sb.append(result.link).append("\n\n");
            }
            
            // 摘要
            if (result.snippet != null && !result.snippet.isEmpty()) {
                sb.append("【摘要】\n");
                sb.append(result.snippet).append("\n");
            }
            
            sb.append("\n");
            sb.append("────────────────────────────────────────────────────────────\n");
        }
        
        sb.append("\n");
        sb.append("搜索完成！\n");
        
        return sb.toString();
    }
    
    /**
     * 搜索结果数据类
     */
    private static class SearchResult {
        String title;
        String link;
        String snippet;
    }
}
