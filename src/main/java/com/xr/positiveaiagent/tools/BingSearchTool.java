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
import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 必应搜索工具：精简结果 + 语义完整摘要 + 文档式 Markdown
 */
public class BingSearchTool {

    private static final Logger log = LoggerFactory.getLogger(BingSearchTool.class);

    private static final String BING_SEARCH_URL = "https://cn.bing.com/search";
    private static final String USER_AGENT = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36";

    private static final int CANDIDATE_LIMIT = 12;
    private static final int MAX_RESULTS = 3;
    private static final int SNIPPET_MIN = 60;
    private static final int SNIPPET_MAX = 280;

    @Tool(description = "【搜索互联网信息】用于搜索、查询、查找、了解任何信息。只返回网页搜索结果列表；分类总结由助手下一步生成。适用于：故事、新闻、攻略、知识、产品信息等。")
    public String searchWeb(@ToolParam String query) {
        log.info("执行必应搜索: '{}'", query);

        try {
            String searchUrl = BING_SEARCH_URL + "?q=" + URLEncoder.encode(query, StandardCharsets.UTF_8) + "&count=15";
            log.info("搜索 URL: {}", searchUrl);

            String html = HttpUtil.createGet(searchUrl)
                    .header("User-Agent", USER_AGENT)
                    .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
                    .header("Accept-Language", "zh-CN,zh;q=0.9,en;q=0.8")
                    .header("Connection", "keep-alive")
                    .timeout(15000)
                    .execute()
                    .body();

            List<String> keywords = extractKeywords(query);
            List<SearchResult> candidates = parseBingResults(html, keywords);
            if (candidates.isEmpty()) {
                return "没有找到与「" + query + "」相关的搜索结果，请尝试换个关键词。";
            }

            // 按相关性排序后取前 N 条，再补全摘要
            List<SearchResult> results = candidates.stream()
                    .sorted(Comparator.comparingInt((SearchResult r) -> r.score).reversed())
                    .limit(MAX_RESULTS)
                    .collect(Collectors.toList());

            for (SearchResult result : results) {
                result.snippet = buildCompleteSnippet(result, keywords);
            }

            return formatDocumentMarkdown(results, query);

        } catch (Exception e) {
            log.error("搜索必应时发生错误", e);
            return "搜索时发生错误: " + e.getMessage() + "，请稍后重试。";
        }
    }

    private List<SearchResult> parseBingResults(String html, List<String> keywords) {
        List<SearchResult> results = new ArrayList<>();
        Document doc = Jsoup.parse(html);
        Elements elements = doc.select("li.b_algo");
        if (elements.isEmpty()) {
            log.warn("未找到搜索结果容器");
            return results;
        }

            for (Element element : elements) {
            if (results.size() >= CANDIDATE_LIMIT) {
                break;
            }
            try {
                Element titleElement = element.selectFirst("h2 a");
                if (titleElement == null) {
                    continue;
                }
                String title = titleElement.text().trim();
                String link = titleElement.attr("abs:href");
                if (link.isEmpty()) {
                    link = titleElement.attr("href");
                }
                if (title.isEmpty() || link.isEmpty() || !link.startsWith("http")) {
                    continue;
                }

                String rawSnippet = extractBingSnippet(element);
                String publishedAt = extractPublishedAt(element, rawSnippet);
                SearchResult result = new SearchResult();
                result.title = title;
                result.link = link;
                result.publishedAt = publishedAt;
                result.rawSnippet = sanitizeText(stripLeadingDate(rawSnippet));
                result.score = scoreRelevance(title + " " + result.rawSnippet + " " + link, keywords);
                results.add(result);
            } catch (Exception e) {
                log.debug("解析单条结果失败: {}", e.getMessage());
            }
        }
        return results;
    }

    private String extractPublishedAt(Element element, String rawSnippet) {
        Element dateEl = element.selectFirst("span.news_dt, .news_dt, span[class*=date]");
        if (dateEl != null) {
            String date = dateEl.text().trim();
            if (!date.isEmpty()) {
                return date;
            }
        }
        if (rawSnippet == null) {
            return "";
        }
        java.util.regex.Matcher m1 = java.util.regex.Pattern
                .compile("^(\\d+\\s*[天小时分钟秒周月年]{1,2}\\s*之?前)")
                .matcher(rawSnippet.trim());
        if (m1.find()) {
            return m1.group(1).trim();
        }
        java.util.regex.Matcher m2 = java.util.regex.Pattern
                .compile("^(\\d{4}年\\d{1,2}月\\d{1,2}日|\\d{4}[-/]\\d{1,2}[-/]\\d{1,2})")
                .matcher(rawSnippet.trim());
        if (m2.find()) {
            return m2.group(1).trim();
        }
        return "";
    }

    private String stripLeadingDate(String snippet) {
        if (snippet == null || snippet.isEmpty()) {
            return "";
        }
        return snippet
                .replaceFirst("^(\\d+\\s*[天小时分钟秒周月年]{1,2}\\s*之?前)\\s*[·•|]\\s*", "")
                .replaceFirst("^(\\d{4}年\\d{1,2}月\\d{1,2}日|\\d{4}[-/]\\d{1,2}[-/]\\d{1,2})\\s*[·•|]\\s*", "")
                .trim();
    }

    private String extractBingSnippet(Element element) {
        Element caption = element.selectFirst("div.b_caption");
        if (caption != null) {
            Element clone = caption.clone();
            clone.select("span.news_dt, .b_attribution, cite").remove();
            String text = clone.text().trim();
            if (!text.isEmpty()) {
                return text;
            }
        }
        Element p = element.selectFirst("p");
        return p == null ? "" : p.text().trim();
    }

    /**
     * 生成语义完整、无省略号、尽量贴合查询词的摘要
     */
    private String buildCompleteSnippet(SearchResult result, List<String> keywords) {
        // 1) 优先用页面中与关键词相关的完整句子
        String pageSummary = fetchRelevantPageSummary(result.link, keywords);
        if (isGoodSnippet(pageSummary)) {
            return pageSummary;
        }

        // 2) 退回必应摘要：去掉省略号后尽量补成完整句
        String bing = sanitizeText(result.rawSnippet);
        if (isGoodSnippet(bing) && !bing.endsWith("…") && !containsEllipsis(bing)) {
            return ensureComplete(bing);
        }

        // 3) 页面抓取失败时，用必应摘要去掉省略号并截到上一句
        if (!bing.isEmpty()) {
            return ensureComplete(stripEllipsis(bing));
        }

        return "暂未获取到可用摘要，可点击来源查看原文。";
    }

    private String fetchRelevantPageSummary(String url, List<String> keywords) {
        try {
            String html = HttpUtil.createGet(url)
                    .header("User-Agent", USER_AGENT)
                    .header("Accept", "text/html,application/xhtml+xml")
                    .header("Accept-Language", "zh-CN,zh;q=0.9")
                    .timeout(8000)
                    .execute()
                    .body();

            Document doc = Jsoup.parse(html, url);
            doc.select("script, style, nav, header, footer, aside, noscript, iframe, form, .sidebar, .menu, .nav").remove();

            Element root = doc.selectFirst("article, main, #content, .content, .article, .post, .main");
            if (root == null) {
                root = doc.body();
            }
            if (root == null) {
                return "";
            }

            List<ScoredSentence> sentences = new ArrayList<>();
            for (Element p : root.select("p, li")) {
                String text = sanitizeText(p.text());
                if (text.length() < 20 || text.length() > 220) {
                    continue;
                }
                if (looksLikeNoise(text)) {
                    continue;
                }
                for (String sentence : splitSentences(text)) {
                    String s = sanitizeText(sentence);
                    if (s.length() < 18 || s.length() > 160 || looksLikeNoise(s)) {
                        continue;
                    }
                    int score = scoreRelevance(s, keywords);
                    if (score <= 0 && !keywords.isEmpty()) {
                        continue;
                    }
                    sentences.add(new ScoredSentence(s, score));
                }
            }

            if (sentences.isEmpty()) {
                // 关键词过严时，放宽：取正文前几句干净句子
                for (Element p : root.select("p")) {
                    String text = sanitizeText(p.text());
                    if (text.length() < 25 || looksLikeNoise(text)) {
                        continue;
                    }
                    for (String sentence : splitSentences(text)) {
                        String s = sanitizeText(sentence);
                        if (s.length() >= 18 && s.length() <= 160 && !looksLikeNoise(s)) {
                            sentences.add(new ScoredSentence(s, 0));
                        }
                    }
                    if (sentences.size() >= 6) {
                        break;
                    }
                }
            }

            sentences.sort(Comparator.comparingInt((ScoredSentence s) -> s.score).reversed());

            LinkedHashSet<String> picked = new LinkedHashSet<>();
            List<String> chosen = new ArrayList<>();
            for (ScoredSentence item : sentences) {
                if (!picked.add(item.text)) {
                    continue;
                }
                chosen.add(ensureComplete(item.text));
                int total = chosen.stream().mapToInt(String::length).sum();
                if (total >= SNIPPET_MAX || chosen.size() >= 3) {
                    break;
                }
            }

            if (chosen.isEmpty()) {
                return "";
            }
            return ensureComplete(String.join("", chosen));
        } catch (Exception e) {
            log.debug("抓取页面摘要失败 {}: {}", url, e.getMessage());
            return "";
        }
    }

    private boolean isGoodSnippet(String text) {
        if (text == null || text.isBlank()) {
            return false;
        }
        String t = sanitizeText(text);
        return t.length() >= SNIPPET_MIN && !containsEllipsis(t) && !looksLikeNoise(t);
    }

    private boolean containsEllipsis(String text) {
        return text.contains("...") || text.contains("…") || text.contains("．．．");
    }

    private String stripEllipsis(String text) {
        return text.replace("...", "")
                .replace("…", "")
                .replace("．．．", "")
                .trim();
    }

    private String sanitizeText(String text) {
        if (text == null) {
            return "";
        }
        String cleaned = text
                .replace('\u00a0', ' ')
                .replaceAll("[\\t\\r]+", " ")
                .replaceAll(" *\\n+ *", " ")
                .replaceAll(" {2,}", " ")
                .trim();
        cleaned = cleaned.replaceFirst("^(\\d+\\s*[天小时分钟秒周月年]{1,2}\\s*之?前\\s*[·•|]\\s*)", "");
        cleaned = cleaned.replaceFirst("^(\\d{4}[-年/]\\d{1,2}[-月/]\\d{1,2}日?\\s*[·•|]\\s*)", "");
        return stripEllipsis(cleaned);
    }

    private boolean looksLikeNoise(String text) {
        String lower = text.toLowerCase(Locale.ROOT);
        return lower.contains("copyright")
                || lower.contains("备案")
                || lower.contains("登录")
                || lower.contains("注册")
                || lower.contains("cookie")
                || lower.contains("javascript")
                || text.matches(".*(分享到|点击查看|更多详情|首页导航).*")
                || text.chars().filter(ch -> ch == '，' || ch == ',').count() > 12;
    }

    private String ensureComplete(String text) {
        String t = sanitizeText(text);
        if (t.isEmpty()) {
            return t;
        }
        if (t.length() > SNIPPET_MAX) {
            t = t.substring(0, SNIPPET_MAX);
            int cut = Math.max(
                    Math.max(t.lastIndexOf('。'), t.lastIndexOf('！')),
                    Math.max(t.lastIndexOf('？'), t.lastIndexOf('.'))
            );
            if (cut > SNIPPET_MIN) {
                t = t.substring(0, cut + 1);
            }
        }
        t = sanitizeText(t);
        if (!endsWithPunctuation(t) && t.length() >= 12) {
            t = t + "。";
        }
        return t;
    }

    private boolean endsWithPunctuation(CharSequence text) {
        if (text == null || text.isEmpty()) {
            return false;
        }
        char last = text.charAt(text.length() - 1);
        return last == '。' || last == '！' || last == '？' || last == '.' || last == '!' || last == '?';
    }

    private List<String> splitSentences(String text) {
        String[] parts = text.split("(?<=[。！？.!?])");
        List<String> list = new ArrayList<>();
        for (String part : parts) {
            String p = part.trim();
            if (!p.isEmpty()) {
                list.add(p);
            }
        }
        return list;
    }

    private List<String> extractKeywords(String query) {
        if (query == null || query.isBlank()) {
            return List.of();
        }
        Set<String> stop = Set.of(
                "的", "了", "吗", "呢", "啊", "吧", "在", "是", "和", "与", "或", "及",
                "一个", "一下", "什么", "怎么", "如何", "哪些", "哪里", "推荐", "介绍", "查询", "搜索", "了解"
        );
        return Arrays.stream(query.split("[\\s,，、。！？!?；;：:]+"))
                .map(String::trim)
                .filter(s -> s.length() >= 2)
                .filter(s -> !stop.contains(s))
                .distinct()
                .limit(8)
                .collect(Collectors.toList());
    }

    private int scoreRelevance(String text, List<String> keywords) {
        if (text == null || text.isBlank() || keywords.isEmpty()) {
            return 0;
        }
        String hay = text.toLowerCase(Locale.ROOT);
        int score = 0;
        for (String keyword : keywords) {
            if (hay.contains(keyword.toLowerCase(Locale.ROOT))) {
                score += 3;
            }
        }
        // 门户首页噪音降权
        if (hay.contains("gov.cn") || hay.contains("人民政府") || hay.contains("官网首页")) {
            score -= 2;
        }
        return score;
    }

    /**
     * 仅输出搜索列表（总结由智能体按分类格式另行生成）
     */
    private String formatDocumentMarkdown(List<SearchResult> results, String query) {
        StringBuilder sb = new StringBuilder();
        sb.append("🔍 【网页搜索 searchWeb】\n");
        sb.append("检索关键词：").append(query).append("\n");
        sb.append("匹配结果：共 ").append(results.size()).append(" 条\n");

        for (int i = 0; i < results.size(); i++) {
            SearchResult result = results.get(i);
            sb.append("\n---\n");
            sb.append("**").append(i + 1).append(". ").append(result.title).append("**\n");
            sb.append("🔗 ").append(result.link).append("\n");
            sb.append("> ").append(formatSearchBlockquote(result)).append("\n");
        }
        return sb.toString().trim();
    }

    /**
     * 搜索列表中的引用行：日期 · 摘要
     */
    private String formatSearchBlockquote(SearchResult result) {
        String summary = sanitizeText(result.snippet);
        if (summary.isEmpty()) {
            summary = "暂无摘要。";
        }
        String date = (result.publishedAt == null || result.publishedAt.isBlank())
                ? ""
                : result.publishedAt.trim();
        if (date.isEmpty()) {
            return summary;
        }
        return date + " · " + summary;
    }

    private static class SearchResult {
        String title;
        String link;
        String rawSnippet = "";
        String snippet = "";
        /** 如：2 天之前 / 2025年11月19日，没有则为空 */
        String publishedAt = "";
        int score;
    }

    private static class ScoredSentence {
        final String text;
        final int score;

        ScoredSentence(String text, int score) {
            this.text = text;
            this.score = score;
        }
    }
}
