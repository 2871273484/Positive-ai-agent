package com.xr.positiveaiagent.tools;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;

import java.io.IOException;

public class WebScrapingTool {

    /**
     * 网页内容爬取与渲染
     * 适用场景：用户需要查看网页的可展示内容（文本为主）时调用，仅返回前端可渲染的内容
     * 参数约束：需传入完整且有效的网页URL（如https://example.com/page），仅支持HTTP/HTTPS协议
     * 输出规则：返回格式化后的网页文本内容（过滤广告/无效代码），可直接在前端展示
     * 禁用场景：不支持爬取需要登录的网页、不支持动态渲染的JS页面、不支持爬取视频/音频类网页
     */
    @Tool(
            name = "webScraping",
            description = "Scrape and render webpage content (text-focused) for frontend display. Use ONLY when user needs to view readable content of a webpage. " +
                    "Parameter rules: Pass a complete and valid webpage URL (e.g. https://example.com/page), only HTTP/HTTPS protocols are supported; " +
                    "Return rule: Return formatted webpage text content (ads/invalid code filtered) that can be directly displayed in frontend. " +
                    "Forbidden scenarios: Do NOT use for webpages requiring login, JS dynamically rendered pages, or video/audio webpages."
    )
    public String scrapeWebPage(@ToolParam(description = "The URL of the webpage to scrape") String url) {
        try {
            Document doc = Jsoup.connect(url)
                    .userAgent("Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36")
                    .timeout(15000)
                    .get();
            
            // 提取标题
            String title = doc.title();
            
            // 提取正文内容
            String content = extractMainContent(doc);
            
            // 构建简洁的 HTML 用于渲染
            StringBuilder html = new StringBuilder();
            html.append("<!DOCTYPE html><html><head><meta charset='UTF-8'>");
            html.append("<style>");
            html.append("body{font-family:-apple-system,BlinkMacSystemFont,sans-serif;padding:20px;line-height:1.8;color:#333;max-width:800px;margin:0 auto;}");
            html.append("h1{font-size:20px;color:#1a1a1a;border-bottom:2px solid #1890ff;padding-bottom:10px;}");
            html.append("p{margin:12px 0;text-align:justify;}");
            html.append("img{max-width:100%;height:auto;border-radius:8px;margin:10px 0;}");
            html.append("</style></head><body>");
            html.append("<h1>").append(escapeHtml(title)).append("</h1>");
            html.append("<div>").append(content).append("</div>");
            html.append("</body></html>");
            
            return "[WEBPAGE]" + html.toString() + "[/WEBPAGE]**网页标题**: " + title;
            
        } catch (IOException e) {
            return "抓取网页失败: " + e.getMessage();
        }
    }
    
    private String extractMainContent(Document doc) {
        // 尝试常见的正文容器
        String[] selectors = {
            "article", ".article-content", ".post-content", 
            ".entry-content", ".content", "#content", "main",
            "#detailContent", ".detail-content"
        };
        
        for (String selector : selectors) {
            Elements elements = doc.select(selector);
            if (!elements.isEmpty()) {
                return cleanHtml(elements.first());
            }
        }
        
        // 回退：提取所有段落
        Elements paragraphs = doc.select("p");
        StringBuilder sb = new StringBuilder();
        for (Element p : paragraphs) {
            String text = p.text().trim();
            if (text.length() > 30) {
                sb.append("<p>").append(escapeHtml(text)).append("</p>");
            }
        }
        return sb.toString();
    }
    
    private String cleanHtml(Element element) {
        // 移除脚本和样式
        element.select("script, style, nav, footer, header, aside, .ad, .advertisement").remove();
        
        StringBuilder sb = new StringBuilder();
        for (Element child : element.children()) {
            if (child.tagName().equals("p")) {
                String text = child.text().trim();
                if (text.length() > 10) {
                    sb.append("<p>").append(escapeHtml(text)).append("</p>");
                }
            } else if (child.tagName().equals("img")) {
                String src = child.absUrl("src");
                if (!src.isEmpty() && !src.contains("logo") && !src.contains("icon")) {
                    sb.append("<img src='").append(src).append("' />");
                }
            } else if (child.tagName().matches("h[1-6]")) {
                sb.append("<p><strong>").append(escapeHtml(child.text())).append("</strong></p>");
            }
        }
        
        if (sb.length() == 0) {
            return "<p>" + escapeHtml(element.text()) + "</p>";
        }
        return sb.toString();
    }
    
    private String escapeHtml(String text) {
        return text.replace("&", "&amp;")
                   .replace("<", "&lt;")
                   .replace(">", "&gt;")
                   .replace("\"", "&quot;")
                   .replace("'", "&#39;");
    }
}
