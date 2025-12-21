package com.xr.positiveaiagent.tools;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;

import java.io.IOException;

public class WebScrapingTool {

    @Tool(
            name = "webScraping", // 增加唯一名称，与baiduSearch形成明确区分
            description = "Use this tool to scrape and extract specific content from a **designated single website/URL** (e.g., fetch couple conflict resolution methods from codefather.cn, get details from a specific blog post). This tool is exclusively for tasks that require content from a **specific web address** provided by the user. DO NOT use this tool for general network-wide information search (use baiduSearch tool instead), nor for file operations, PDF generation, terminal execution, or resource download tasks."
    )
    public String scrapeWebPage(@ToolParam(description = "URL of the web page to scrape") String url) {
        try {
            Document doc = Jsoup.connect(url).get();
            return doc.html();
        } catch (IOException e) {
            return "Error scraping web page: " + e.getMessage();
        }
    }
}
