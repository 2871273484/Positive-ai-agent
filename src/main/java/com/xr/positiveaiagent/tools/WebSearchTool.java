package com.xr.positiveaiagent.tools;

import cn.hutool.http.HttpRequest;
import cn.hutool.http.HttpResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * WebSearchTool - 网络搜索工具
 * 搜索并抓取网页详细内容（仅抓取1条完整结果，排除知乎网站，输出段落缩进2字符、无空行）
 */
@Slf4j
public class WebSearchTool {

    private static final String BING_SEARCH_URL = "https://cn.bing.com/search";
    // 仅抓取1条结果
    private static final int FETCH_TOTAL_COUNT = 1;
    // 兜底字符限制（防止极端大内容溢出，可按需调整）
    private static final int MAX_CONTENT_LENGTH = 10000;
    // 排除的域名（知乎）
    private static final String EXCLUDED_DOMAIN = "zhihu.com";
    // 段落缩进（2个空格）
    private static final String PARAGRAPH_INDENT = "  ";

    /**
     * 全网文本内容搜索（排除知乎）
     * 适用场景：用户需要获取互联网上的详细文本类资讯/文章时调用，仅用于文本搜索
     * 参数约束：传入清晰、具体的搜索关键词（如「2025年人工智能行业报告」），不支持模糊/无意义关键词
     * 输出规则：返回搜索结果中的完整文章内容（排除zhihu.com域名内容），每段首行缩进2个空格，段落间无空行，仅保留纯文本
     * 禁用场景：绝对禁止用于图片搜索（请改用searchImage工具）、禁止用于视频/音频搜索、禁止搜索违规/敏感内容
     */
    @Tool(
            name = "searchWeb",
            description = "Search the internet for detailed text content (exclude zhihu.com). Use ONLY when user needs to get full article content from search results (text-only). " +
                    "Parameter rules: Pass clear and specific search keywords (e.g. '2025 artificial intelligence industry report'), fuzzy/meaningless keywords are not supported; " +
                    "Return rule: Return complete article content from search results (exclude zhihu.com), each paragraph indented by 2 spaces, no blank lines between paragraphs (pure text only); " +
                    "Forbidden scenarios: NEVER use for image search (use searchImage instead), video/audio search, or searching for illegal/sensitive content."
    )
    public String searchWeb(@ToolParam(description = "Search keywords") String query) {
        try {
            log.info("开始搜索: {}", query);

            // 第一步：搜索获取结果列表
            String encodedQuery = URLEncoder.encode(query, StandardCharsets.UTF_8);
            // 增加count参数确保返回足够初始结果
            String searchUrl = BING_SEARCH_URL + "?q=" + encodedQuery + "&count=10"; // 扩大候选数量，避免排除知乎后无结果

            HttpResponse searchResponse = HttpRequest.get(searchUrl)
                    .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36")
                    .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
                    .header("Accept-Language", "zh-CN,zh;q=0.9,en;q=0.8")
                    .timeout(15000)
                    .execute();

            if (!searchResponse.isOk()) {
                return "搜索失败: HTTP " + searchResponse.getStatus();
            }

            List<Map<String, String>> results = parseBingResults(searchResponse.body());

            if (results.isEmpty()) {
                return "未找到相关结果";
            }

            log.info("找到 {} 条非知乎搜索结果，仅抓取第1条完整内容", results.size());

            // 第二步：仅抓取第1条有效结果的完整内容
            StringBuilder sb = new StringBuilder();
            int fetchCount = 0;
            for (int i = 0; i < results.size() && fetchCount < FETCH_TOTAL_COUNT; i++) {
                Map<String, String> item = results.get(i);
                String url = item.get("url");
                // 跳过广告链接和知乎域名
                if (url.contains("bing.com/aclick") || url.contains(EXCLUDED_DOMAIN)) {
                    continue;
                }
                // 抓取网页详细内容（无字符截断，返回带缩进的段落文本）
                String content = fetchPageContent(url);
                if (content != null && !content.isEmpty()) {
                    sb.append(content);
                }
                fetchCount++;
            }

            // 处理无有效非知乎结果的情况
            if (fetchCount == 0) {
                return "未找到非知乎网站的相关结果";
            }
            return sb.toString();

        } catch (Exception e) {
            log.error("搜索异常: {}", e.getMessage(), e);
            return "搜索失败: " + e.getMessage();
        }
    }

    /**
     * 抓取网页完整内容
     */
    private String fetchPageContent(String url) {
        // 二次校验：防止漏过滤知乎域名
        if (url.contains(EXCLUDED_DOMAIN)) {
            log.warn("跳过知乎链接抓取: {}", url);
            return null;
        }

        try {
            HttpResponse response = HttpRequest.get(url)
                    .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36")
                    .header("Accept", "text/html,application/xhtml+xml")
                    .header("Accept-Language", "zh-CN,zh;q=0.9")
                    .timeout(10000)
                    .execute();

            if (!response.isOk()) {
                log.warn("网页返回异常: {} - HTTP {}", url, response.getStatus());
                return null;
            }

            String html = response.body();
            return extractMainContent(html);

        } catch (Exception e) {
            log.warn("抓取网页失败: {} - {}", url, e.getMessage());
            return null;
        }
    }

    private String extractMainContent(String html) {
        // 首行缩进2个中文字符宽度
        final String INDENT = "　　";
        final int MAX_LEN = 10000;

        // 移除无关标签
        html = html.replaceAll("(?s)<script[^>]*>.*?</script>", "");
        html = html.replaceAll("(?s)<style[^>]*>.*?</style>", "");
        html = html.replaceAll("(?s)<nav[^>]*>.*?</nav>", "");
        html = html.replaceAll("(?s)<header[^>]*>.*?</header>", "");
        html = html.replaceAll("(?s)<footer[^>]*>.*?</footer>", "");
        html = html.replaceAll("(?s)<!--.*?-->", "");

        // 提取核心内容
        String content = "";
        Pattern[] patterns = {
                Pattern.compile("(?s)<article[^>]*>(.*?)</article>"),
                Pattern.compile("(?s)<div[^>]*class=\"[^\"]*content[^\"]*\"[^>]*>(.*?)</div>"),
                Pattern.compile("(?s)<main[^>]*>(.*?)</main>")
        };

        for (Pattern pattern : patterns) {
            Matcher matcher = pattern.matcher(html);
            if (matcher.find()) {
                content = matcher.group(1);
                break;
            }
        }

        if (content.isEmpty()) {
            Pattern bodyPattern = Pattern.compile("(?s)<body[^>]*>(.*?)</body>");
            Matcher bodyMatcher = bodyPattern.matcher(html);
            if (bodyMatcher.find()) {
                content = bodyMatcher.group(1);
            }
        }

        // 提取段落，首行缩进2字符，左对齐
        StringBuilder text = new StringBuilder();
        Pattern pPattern = Pattern.compile("(?s)<p[^>]*>(.*?)</p>");
        Matcher pMatcher = pPattern.matcher(content);

        while (pMatcher.find()) {
            String para = pMatcher.group(1)
                    .replaceAll("<[^>]+>", "")
                    .replaceAll("&nbsp;", " ")
                    .replaceAll("&[a-z]+;", " ")
                    .replaceAll("&#\\d+;", " ")
                    .replaceAll("\\s+", " ")
                    .trim();

            if (!para.isEmpty() && para.length() > 10) {
                text.append(INDENT).append(para).append("\n");
            }
        }

        // 无段落时处理纯文本
        if (text.length() == 0) {
            String plainText = content
                    .replaceAll("<[^>]+>", " ")
                    .replaceAll("&nbsp;", " ")
                    .replaceAll("&[a-z]+;", " ")
                    .replaceAll("&#\\d+;", " ")
                    .replaceAll("\\s+", " ")
                    .trim();

            if (!plainText.isEmpty()) {
                // 按句号分段
                String[] sentences = plainText.split("。");
                StringBuilder para = new StringBuilder();
                for (String s : sentences) {
                    s = s.trim();
                    if (!s.isEmpty()) {
                        para.append(s).append("。");
                        // 每3-5句为一段
                        if (para.length() > 150) {
                            text.append(INDENT).append(para.toString().trim()).append("\n");
                            para = new StringBuilder();
                        }
                    }
                }
                if (para.length() > 0) {
                    text.append(INDENT).append(para.toString().trim()).append("\n");
                }
            }
        }

        String result = text.toString().trim();
        if (result.length() > MAX_LEN) {
            result = result.substring(0, MAX_LEN) + "\n" + INDENT + "（内容过长，已截取核心部分）";
        }
        return result;
    }

    /**
     * 解析必应搜索结果（过滤知乎域名）
     */
    private List<Map<String, String>> parseBingResults(String html) {
        List<Map<String, String>> results = new ArrayList<>();

        // 匹配必应搜索结果块
        Pattern blockPattern = Pattern.compile("(?s)<li class=\"b_algo\"[^>]*>(.*?)</li>");
        Matcher blockMatcher = blockPattern.matcher(html);

        // 备用匹配规则（兼容必应新版布局）
        if (!blockMatcher.find()) {
            blockPattern = Pattern.compile("(?s)<div class=\"b_title\"[^>]*>.*?</div>.*?<div class=\"b_snippet\"[^>]*>.*?</div>");
            blockMatcher = blockPattern.matcher(html);
            blockMatcher.reset();
        }

        // 解析前10条初始结果（扩大候选，排除知乎后仍有足够结果）
        while (blockMatcher.find() && results.size() < 10) {
            String block = blockMatcher.group(1);

            // 提取标题和链接
            Pattern linkPattern = Pattern.compile("<a[^>]*href=\"(https?://[^\"]+)\"[^>]*>(.*?)</a>");
            Matcher linkMatcher = linkPattern.matcher(block);
            if (linkMatcher.find()) {
                String url = linkMatcher.group(1);
                String title = linkMatcher.group(2)
                        .replaceAll("<[^>]+>", "")
                        .replaceAll("\\s+", " ")
                        .trim();

                // 跳过广告、空标题和知乎域名
                if (url.contains("bing.com/aclick") || title.isEmpty() || url.contains(EXCLUDED_DOMAIN)) {
                    continue;
                }

                // 提取摘要
                String snippet = "";
                Pattern snippetPattern = Pattern.compile("(?s)<p[^>]*>(.*?)</p>");
                Matcher snippetMatcher = snippetPattern.matcher(block);
                if (snippetMatcher.find()) {
                    snippet = snippetMatcher.group(1)
                            .replaceAll("<[^>]+>", "")
                            .replaceAll("&[a-z]+;", " ")
                            .replaceAll("&#\\d+;", " ")
                            .replaceAll("\\s+", " ")
                            .trim();
                }
                Map<String, String> item = new HashMap<>();
                item.put("title", title);
                item.put("url", url);
                item.put("snippet", snippet);
                results.add(item);
                log.debug("解析到非知乎结果: {} - {}", title, url);
            }
        }

        return results;
    }
}