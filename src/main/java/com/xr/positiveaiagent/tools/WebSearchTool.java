package com.xr.positiveaiagent.tools;

import cn.hutool.http.HttpUtil;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 网页搜索工具类 - 免费百度搜索
 * 通过爬取百度搜索结果页面实现，无需 API KEY
 */
public class WebSearchTool {

    private static final Logger log = LoggerFactory.getLogger(WebSearchTool.class);

    // 百度搜索地址
    private static final String BAIDU_SEARCH_URL = "https://www.baidu.com/s";

    // 搜索调用次数限制
    private static final int MAX_SEARCH_CALLS = 3;
    
    // 当前会话中的搜索调用次数
    private static int searchCallCount = 0;

    // User-Agent，模拟浏览器访问
    private static final String USER_AGENT = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36";
    
    /**
     * 获取剩余的搜索调用次数
     */
    public static int getRemainingSearchCalls() {
        return Math.max(0, MAX_SEARCH_CALLS - searchCallCount);
    }
    
    /**
     * 重置搜索调用次数计数器
     */
    public static void resetSearchCallCount() {
        searchCallCount = 0;
        log.info("搜索调用次数计数器已重置");
    }

    /**
     * 通过百度搜索查询信息（免费，无需 API KEY）
     * 自动获取每个搜索结果的网页内容
     */
    @Tool(description = "搜索互联网信息，获取网页内容。适用于：旅游攻略、新闻资讯、产品信息、知识查询等。会自动获取搜索结果的完整网页内容。每次会话限制3次调用。")
    public String searchWeb(@ToolParam(description = "搜索关键词，例如：'开封旅游攻略'、'南京景点推荐'") String query) {
        // 检查调用次数限制
        if (searchCallCount >= MAX_SEARCH_CALLS) {
            return "搜索次数已达到限制（" + MAX_SEARCH_CALLS + "次），无法继续使用搜索工具";
        }
        
        log.info("执行百度搜索: '{}' (当前调用 {}/{})", query, searchCallCount + 1, MAX_SEARCH_CALLS);
        
        try {
            // URL 编码查询关键词
            String encodedQuery = URLEncoder.encode(query, StandardCharsets.UTF_8);
            
            // 构建搜索 URL
            String searchUrl = BAIDU_SEARCH_URL + "?wd=" + encodedQuery + "&rn=10";
            
            log.debug("搜索 URL: {}", searchUrl);
            
            // 发送 HTTP 请求获取搜索结果页面，添加更多请求头模拟真实浏览器
            String html = HttpUtil.createGet(searchUrl)
                    .header("User-Agent", USER_AGENT)
                    .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,image/webp,*/*;q=0.8")
                    .header("Accept-Language", "zh-CN,zh;q=0.9,en;q=0.8")
                    .header("Accept-Encoding", "gzip, deflate")
                    .header("Connection", "keep-alive")
                    .header("Referer", "https://www.baidu.com/")
                    .header("Upgrade-Insecure-Requests", "1")
                    .timeout(15000)  // 增加超时时间到15秒
                    .execute()
                    .body();
            
            log.debug("获取到页面内容，长度: {} 字符", html.length());
            
            // 解析 HTML
            List<SearchResult> results = parseBaiduResults(html);
            
            if (results.isEmpty()) {
                log.info("未找到搜索结果，不消耗搜索次数");
                return "没有找到与 '" + query + "' 相关的搜索结果，请尝试使用不同的关键词";
            }
            
            // 只有搜索成功时才增加调用计数
            searchCallCount++;
            log.info("搜索成功，已使用 {}/{} 次搜索", searchCallCount, MAX_SEARCH_CALLS);
            
            // 获取每个搜索结果的网页内容
            log.info("开始获取 {} 个搜索结果的网页内容", results.size());
            
            for (int i = 0; i < results.size(); i++) {
                SearchResult result = results.get(i);
                log.info("处理第 {} 个结果: {}", i + 1, result.title);
                
                if (result.link == null || result.link.isEmpty()) {
                    log.warn("第 {} 个结果没有链接", i + 1);
                    result.fullContent = "（无链接）";
                    continue;
                }
                
                try {
                    String realUrl = result.link;
                    
                    // 对于百度跳转链接，尝试获取真实URL
                    if (result.link.contains("baidu.com/link")) {
                        log.info("检测到百度跳转链接，尝试解析真实URL");
                        String extractedUrl = extractRealUrl(result.link);
                        if (extractedUrl != null && !extractedUrl.isEmpty()) {
                            realUrl = extractedUrl;
                            result.realUrl = realUrl;  // 保存真实URL
                            log.info("成功解析真实URL: {}", realUrl);
                        } else {
                            log.warn("无法解析真实URL，使用原链接");
                        }
                    }
                    
                    log.info("开始获取网页内容: {}", realUrl);
                    String content = fetchPageContent(realUrl);
                    
                    if (content != null && !content.isEmpty()) {
                        result.fullContent = content;
                        log.info("✓ 成功获取第 {} 个结果的内容，长度: {} 字符", i + 1, content.length());
                    } else {
                        result.fullContent = "（无法获取网页内容）";
                        log.warn("✗ 第 {} 个结果内容为空", i + 1);
                    }
                    
                    // 添加延迟，避免请求过快
                    if (i < results.size() - 1) {
                        Thread.sleep(800);  // 增加延迟到800ms
                    }
                    
                } catch (Exception e) {
                    log.error("✗ 获取第 {} 个结果的内容失败: {}", i + 1, e.getMessage(), e);
                    result.fullContent = "（获取失败: " + e.getMessage() + "）";
                }
            }
            
            log.info("完成获取网页内容，成功: {}/{}", 
                results.stream().filter(r -> r.fullContent != null && !r.fullContent.startsWith("（")).count(),
                results.size());
            
            // 格式化搜索结果，包含完整内容
            return formatSearchResultsWithFullContent(results, query);
            
        } catch (Exception e) {
            log.error("搜索百度时发生错误，不消耗搜索次数", e);
            return "搜索百度时发生错误: " + e.getMessage() + "，请稍后重试";
        }
    }
    
    /**
     * 从百度跳转链接中提取真实URL
     */
    private String extractRealUrl(String baiduLink) {
        try {
            log.info("尝试解析百度跳转链接: {}", baiduLink);
            
            // 方法1: 尝试访问百度跳转链接，获取重定向后的真实URL
            try {
                cn.hutool.http.HttpResponse response = HttpUtil.createGet(baiduLink)
                        .header("User-Agent", USER_AGENT)
                        .setFollowRedirects(false)  // 不自动跟随重定向
                        .timeout(5000)
                        .execute();
                
                String location = response.header("Location");
                if (location != null && !location.isEmpty() && !location.contains("baidu.com")) {
                    log.info("方法1成功: 从Location头获取到真实URL: {}", location);
                    return location;
                }
            } catch (Exception e) {
                log.debug("方法1失败: {}", e.getMessage());
            }
            
            // 方法2: 访问链接并从HTML中提取真实URL
            try {
                String html = HttpUtil.createGet(baiduLink)
                        .header("User-Agent", USER_AGENT)
                        .timeout(5000)
                        .execute()
                        .body();
                
                // 尝试从meta refresh标签中提取
                Document doc = Jsoup.parse(html);
                Element metaRefresh = doc.selectFirst("meta[http-equiv=refresh]");
                if (metaRefresh != null) {
                    String content = metaRefresh.attr("content");
                    int urlIndex = content.toLowerCase().indexOf("url=");
                    if (urlIndex != -1) {
                        String url = content.substring(urlIndex + 4).trim();
                        if (!url.contains("baidu.com")) {
                            log.info("方法2成功: 从meta refresh获取到真实URL: {}", url);
                            return url;
                        }
                    }
                }
                
                // 尝试从JavaScript中提取URL
                Elements scripts = doc.select("script");
                for (Element script : scripts) {
                    String scriptText = script.html();
                    if (scriptText.contains("window.location")) {
                        // 尝试匹配 window.location = "url" 或 window.location.href = "url"
                        java.util.regex.Pattern pattern = java.util.regex.Pattern.compile(
                            "window\\.location(?:\\.href)?\\s*=\\s*['\"]([^'\"]+)['\"]"
                        );
                        java.util.regex.Matcher matcher = pattern.matcher(scriptText);
                        if (matcher.find()) {
                            String url = matcher.group(1);
                            if (!url.contains("baidu.com")) {
                                log.info("方法3成功: 从JavaScript获取到真实URL: {}", url);
                                return url;
                            }
                        }
                    }
                }
            } catch (Exception e) {
                log.debug("方法2/3失败: {}", e.getMessage());
            }
            
            log.warn("所有方法都失败，无法提取真实URL");
            return null;
            
        } catch (Exception e) {
            log.error("提取真实URL时发生异常: {}", e.getMessage());
            return null;
        }
    }
    
    /**
     * 获取网页的文字内容（内部方法）
     */
    private String fetchPageContent(String url) {
        try {
            log.info("开始获取网页内容: {}", url);
            
            // 发送 HTTP 请求获取网页内容
            String html = HttpUtil.createGet(url)
                    .header("User-Agent", USER_AGENT)
                    .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
                    .header("Accept-Language", "zh-CN,zh;q=0.9,en;q=0.8")
                    .timeout(10000)  // 增加超时时间
                    .execute()
                    .body();
            
            log.debug("获取到HTML，长度: {} 字符", html.length());
            
            // 解析 HTML 并提取文字内容
            Document doc = Jsoup.parse(html);
            
            // 移除脚本和样式标签
            doc.select("script, style, nav, footer, header, aside, iframe, noscript").remove();
            
            // 提取网页标题
            String title = doc.title();
            
            // 提取正文内容
            Element body = doc.body();
            String text = body.text();
            
            // 清理多余的空白字符
            text = text.replaceAll("\\s+", " ").trim();
            
            log.info("成功提取网页内容，标题: {}, 内容长度: {} 字符", title, text.length());
            
            // 增加内容长度限制到5000字符，显示更多内容
            int maxLength = 5000;
            if (text.length() > maxLength) {
                text = text.substring(0, maxLength) + "\n\n...（内容过长，已截取前" + maxLength + "字符）";
            }
            
            // 返回标题和内容
            StringBuilder result = new StringBuilder();
            if (title != null && !title.isEmpty()) {
                result.append("[").append(title).append("]\n");
            }
            result.append(text);
            
            return result.toString();
            
        } catch (Exception e) {
            log.error("获取网页内容失败: {} - {}", url, e.getMessage());
            return null;
        }
    }
    
    /**
     * 格式化搜索结果，包含完整网页内容
     */
    private String formatSearchResultsWithFullContent(List<SearchResult> results, String query) {
        StringBuilder sb = new StringBuilder();
        sb.append("\n");
        sb.append("╔════════════════════════════════════════════════════════════╗\n");
        sb.append("║  百度搜索结果: ").append(query).append("\n");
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
            
            // 链接 - 优先显示真实URL
            if (result.realUrl != null && !result.realUrl.isEmpty()) {
                sb.append("【网页链接】\n");
                sb.append(result.realUrl).append("\n\n");
            } else if (result.link != null && !result.link.isEmpty()) {
                sb.append("【链接】\n");
                sb.append(result.link);
                if (result.link.contains("baidu.com/link")) {
                    sb.append(" (百度跳转链接)");
                }
                sb.append("\n\n");
            }
            
            // 内容
            if (result.fullContent != null && !result.fullContent.isEmpty()) {
                sb.append("【网页内容】\n");
                sb.append(result.fullContent).append("\n");
            } else if (result.snippet != null && !result.snippet.isEmpty()) {
                sb.append("【摘要】\n");
                sb.append(result.snippet).append("\n");
            } else {
                sb.append("【提示】无法获取内容\n");
            }
            
            sb.append("\n");
            sb.append("────────────────────────────────────────────────────────────\n");
        }
        
        sb.append("\n");
        sb.append("搜索完成！\n");
        
        return sb.toString();
    }
    
    /**
     * 获取网页的文字内容
     */
    @Tool(description = "Fetch and extract text content from a webpage URL")
    public String fetchWebPageContent(@ToolParam(description = "The URL of the webpage to fetch") String url) {
        log.info("获取网页内容: {}", url);
        
        try {
            // 发送 HTTP 请求获取网页内容
            String html = HttpUtil.createGet(url)
                    .header("User-Agent", USER_AGENT)
                    .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
                    .header("Accept-Language", "zh-CN,zh;q=0.9,en;q=0.8")
                    .timeout(10000)
                    .execute()
                    .body();
            
            // 解析 HTML 并提取文字内容
            Document doc = Jsoup.parse(html);
            
            // 移除脚本和样式标签
            doc.select("script, style, nav, footer, header, aside").remove();
            
            // 提取标题
            String title = doc.title();
            
            // 提取正文内容
            Element body = doc.body();
            String text = body.text();
            
            // 清理多余的空白字符
            text = text.replaceAll("\\s+", " ").trim();
            
            // 限制内容长度，避免过长
            int maxLength = 2000;
            if (text.length() > maxLength) {
                text = text.substring(0, maxLength) + "...（内容过长已截断）";
            }
            
            StringBuilder result = new StringBuilder();
            result.append("网页标题: ").append(title).append("\n\n");
            result.append("网页内容:\n").append(text);
            
            log.info("成功获取网页内容，长度: {} 字符", text.length());
            return result.toString();
            
        } catch (Exception e) {
            log.error("获取网页内容时出错: {}", url, e);
            return "获取网页内容失败: " + e.getMessage();
        }
    }
    
    /**
     * 解析百度搜索结果页面
     */
    private List<SearchResult> parseBaiduResults(String html) {
        List<SearchResult> results = new ArrayList<>();
        
        try {
            Document doc = Jsoup.parse(html);
            
            // 尝试多种可能的选择器，因为百度的页面结构经常变化
            String[] containerSelectors = {
                "div.result",           // 旧版结构
                "div.c-container",      // 新版结构
                "div[id^='content_']",  // ID 以 content_ 开头的 div
                "div[tpl]"              // 带 tpl 属性的 div
            };
            
            Elements resultElements = null;
            for (String selector : containerSelectors) {
                resultElements = doc.select(selector);
                if (!resultElements.isEmpty()) {
                    log.debug("使用选择器 '{}' 找到 {} 个结果", selector, resultElements.size());
                    break;
                }
            }
            
            if (resultElements == null || resultElements.isEmpty()) {
                log.warn("未找到搜索结果容器，可能是百度页面结构已更改");
                // 尝试记录页面内容以便调试
                log.debug("页面前500字符: {}", html.substring(0, Math.min(500, html.length())));
                return results;
            }
            
            for (Element element : resultElements) {
                try {
                    SearchResult result = new SearchResult();
                    
                    // 提取标题和链接 - 尝试多种选择器
                    Element titleElement = element.selectFirst("h3 a");
                    if (titleElement == null) {
                        titleElement = element.selectFirst("a[class*='title']");
                    }
                    if (titleElement == null) {
                        titleElement = element.selectFirst("h3");
                    }
                    
                    if (titleElement != null) {
                        result.title = titleElement.text().trim();
                        
                        // 提取链接
                        Element linkElement = titleElement.tagName().equals("a") ? titleElement : titleElement.selectFirst("a");
                        if (linkElement != null) {
                            result.link = linkElement.attr("href");
                        }
                    }
                    
                    // 提取摘要 - 尝试多种选择器
                    Element snippetElement = element.selectFirst("div.c-abstract");
                    if (snippetElement == null) {
                        snippetElement = element.selectFirst("span.content-right_8Zs40");
                    }
                    if (snippetElement == null) {
                        snippetElement = element.selectFirst("div[class*='abstract']");
                    }
                    if (snippetElement == null) {
                        snippetElement = element.selectFirst("div.c-span18");
                    }
                    if (snippetElement == null) {
                        // 尝试查找包含文本的 div
                        Elements divs = element.select("div");
                        for (Element div : divs) {
                            String text = div.ownText();
                            if (text.length() > 20) {
                                snippetElement = div;
                                break;
                            }
                        }
                    }
                    
                    if (snippetElement != null) {
                        result.snippet = snippetElement.text().trim();
                        log.debug("提取到摘要: {}", result.snippet.substring(0, Math.min(50, result.snippet.length())));
                    } else {
                        log.debug("未找到摘要元素");
                    }
                    
                    // 提取来源
                    Element sourceElement = element.selectFirst("span.c-color-gray");
                    if (sourceElement == null) {
                        sourceElement = element.selectFirst("a.c-showurl");
                    }
                    if (sourceElement == null) {
                        sourceElement = element.selectFirst("cite");
                    }
                    
                    if (sourceElement != null) {
                        result.source = sourceElement.text().trim();
                    }
                    
                    // 只添加有标题的结果
                    if (result.title != null && !result.title.isEmpty()) {
                        results.add(result);
                        log.info("成功解析结果 {}: 标题={}, 链接={}, 摘要长度={}", 
                            results.size(), result.title, result.link, 
                            result.snippet != null ? result.snippet.length() : 0);
                        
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
            log.error("解析百度搜索结果时出错", e);
        }
        
        return results;
    }
    
    /**
     * 格式化搜索结果为更友好的输出格式
     */
    private String formatSearchResults(List<SearchResult> results, String query) {
        StringBuilder sb = new StringBuilder();
        sb.append("百度搜索 '").append(query).append("):\n\n");
        
        for (int i = 0; i < results.size(); i++) {
            SearchResult result = results.get(i);
            
            sb.append(i + 1).append(". ");
            
            // 标题
            if (result.title != null && !result.title.isEmpty()) {
                sb.append(result.title).append("\n");
            }
            
            // 链接
            if (result.link != null && !result.link.isEmpty()) {
                sb.append("链接: ").append(result.link).append("\n");
            }
            
            // 摘要
            if (result.snippet != null && !result.snippet.isEmpty()) {
                sb.append(result.snippet).append("\n");
            }
            
            // 来源
            if (result.source != null && !result.source.isEmpty()) {
                sb.append("来源: ").append(result.source).append("\n");
            }
            
            sb.append("\n");
        }
        
        return sb.toString();
    }
    
    /**
     * 格式化搜索结果，包含更详细的内容
     */
    private String formatSearchResultsWithContent(List<SearchResult> results, String query) {
        StringBuilder sb = new StringBuilder();
        sb.append("百度搜索 '").append(query).append("':\n\n");
        
        for (int i = 0; i < results.size(); i++) {
            SearchResult result = results.get(i);
            
            sb.append(i + 1).append(". ");
            
            // 标题
            if (result.title != null && !result.title.isEmpty()) {
                sb.append(result.title).append("\n");
            }
            
            // 摘要（更详细的内容）
            if (result.snippet != null && !result.snippet.isEmpty()) {
                sb.append("内容: ").append(result.snippet).append("\n");
            }
            
            // 链接
            if (result.link != null && !result.link.isEmpty()) {
                sb.append("链接: ").append(result.link).append("\n");
            }
            
            sb.append("\n");
        }
        
        sb.append("提示: 如需查看完整网页内容，可以使用 fetchWebPageContent 工具获取链接的详细文字内容");
        
        return sb.toString();
    }
    
    /**
     * 搜索结果数据类
     */
    private static class SearchResult {
        String title;
        String link;
        String realUrl;      // 真实URL（解析后的）
        String snippet;
        String source;
        String fullContent;  // 完整网页内容
    }
}
