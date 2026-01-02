package com.xr.positiveimagesearchmcpserver.tools;

import cn.hutool.core.io.FileUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.http.HttpRequest;
import cn.hutool.http.HttpResponse;
import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Service;

import java.io.File;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
public class ImageSearchTool {

    private static final String API_KEY = "ydP7HVilMaGuqPyQ7UqkgIZTpgai6P3XKg7Tz1gH20blVHYHf9JGaiNt";
    private static final String API_URL = "https://api.pexels.com/v1/search";
    private static final String SAVE_DIR = "D:/codexr/ai-agent-files/images";

    @Tool(
            name = "searchImage",
            description = "Search, display and download images. Use this tool when user wants to find, see, or download pictures/images/photos. Images are displayed AND saved to local storage automatically."
    )
    public String searchImage(
            @ToolParam(description = "Image search keywords, e.g. cat, landscape, food") String query,
            @ToolParam(description = "Number of images to return, default 3, max 6") Integer count) {
        
        if (count == null || count < 1) count = 3;
        if (count > 6) count = 6;
        
        log.info("========== 开始搜索图片 ==========");
        log.info("关键词: {}, 数量: {}", query, count);
        
        try {
            List<String> imageUrls = fetchImageUrls(query, count);
            log.info("获取到 {} 个图片URL", imageUrls.size());
            
            if (imageUrls.isEmpty()) {
                log.warn("未找到图片URL");
                return "[IMAGES]\n[/IMAGES]";
            }
            
            // 创建保存目录
            FileUtil.mkdir(SAVE_DIR);
            
            // 下载图片并转为 Base64，同时保存到本地
            StringBuilder result = new StringBuilder();
            result.append("[IMAGES]\n");
            
            List<String> savedFiles = new ArrayList<>();
            int successCount = 0;
            for (int i = 0; i < imageUrls.size(); i++) {
                String imgUrl = imageUrls.get(i);
                log.info("下载图片 {}/{}: {}", i + 1, imageUrls.size(), imgUrl);
                
                // 下载图片字节
                byte[] imageBytes = downloadImageBytes(imgUrl);
                if (imageBytes != null) {
                    // 转为 Base64 用于显示
                    String base64 = bytesToBase64(imageBytes, imgUrl);
                    result.append(base64).append("\n");
                    
                    // 保存到本地
                    String fileName = query.replaceAll("[^a-zA-Z0-9\\u4e00-\\u9fa5]", "_") + "_" + (i + 1) + ".jpg";
                    String filePath = SAVE_DIR + "/" + fileName;
                    FileUtil.writeBytes(imageBytes, new File(filePath));
                    savedFiles.add(filePath);
                    
                    successCount++;
                    log.info("图片 {} 下载成功，已保存到: {}", i + 1, filePath);
                } else {
                    log.warn("图片 {} 下载失败", i + 1);
                }
            }
            
            result.append("[/IMAGES]");
            
            // 添加保存路径信息
            if (!savedFiles.isEmpty()) {
                result.append("\n图片已保存到本地:\n");
                for (String path : savedFiles) {
                    result.append("  ").append(path).append("\n");
                }
            }
            
            log.info("图片搜索完成，成功下载 {} 张图片，结果长度: {}", successCount, result.length());
            log.info("========== 图片搜索结束 ==========");
            return result.toString();
            
        } catch (Exception e) {
            log.error("图片搜索失败: {}", e.getMessage(), e);
            return "[IMAGES]\n[/IMAGES]";
        }
    }
    
    /**
     * 下载图片字节
     */
    private byte[] downloadImageBytes(String imageUrl) {
        try {
            HttpResponse response = HttpRequest.get(imageUrl)
                    .timeout(30000)
                    .execute();
            
            if (!response.isOk()) {
                log.warn("图片下载失败，HTTP状态: {}", response.getStatus());
                return null;
            }
            
            return response.bodyBytes();
        } catch (Exception e) {
            log.error("下载图片异常: {} - {}", imageUrl, e.getMessage());
            return null;
        }
    }
    
    /**
     * 字节转 Base64
     */
    private String bytesToBase64(byte[] imageBytes, String imageUrl) {
        String base64 = Base64.getEncoder().encodeToString(imageBytes);
        String mimeType = "image/jpeg";
        if (imageUrl.contains(".png")) {
            mimeType = "image/png";
        } else if (imageUrl.contains(".gif")) {
            mimeType = "image/gif";
        } else if (imageUrl.contains(".webp")) {
            mimeType = "image/webp";
        }
        return "data:" + mimeType + ";base64," + base64;
    }

    /**
     * 从 Pexels API 获取图片 URL 列表
     */
    private List<String> fetchImageUrls(String query, int count) {
        List<String> urls = new ArrayList<>();
        
        try {
            Map<String, String> headers = new HashMap<>();
            headers.put("Authorization", API_KEY);

            log.info("调用 Pexels API: {}", API_URL);
            
            String response = HttpRequest.get(API_URL)
                    .addHeaders(headers)
                    .form("query", query)
                    .form("per_page", count)
                    .timeout(30000)
                    .execute()
                    .body();

            log.info("Pexels API 响应长度: {}", response != null ? response.length() : 0);
            
            if (StrUtil.isBlank(response)) {
                log.warn("Pexels API 返回空响应");
                return urls;
            }
            
            JSONObject json = JSONUtil.parseObj(response);
            JSONArray photos = json.getJSONArray("photos");
            
            if (photos == null || photos.isEmpty()) {
                log.warn("Pexels API 返回的 photos 为空");
                return urls;
            }
            
            log.info("Pexels API 返回 {} 张图片", photos.size());
            
            for (Object photoObj : photos) {
                JSONObject photo = (JSONObject) photoObj;
                JSONObject src = photo.getJSONObject("src");
                if (src != null) {
                    // 使用 small 尺寸，更快加载
                    String url = src.getStr("small");
                    if (StrUtil.isNotBlank(url)) {
                        urls.add(url);
                        log.info("添加图片URL: {}", url);
                    }
                }
            }
        } catch (Exception e) {
            log.error("获取图片URL失败: {}", e.getMessage(), e);
        }
        
        return urls;
    }

}
