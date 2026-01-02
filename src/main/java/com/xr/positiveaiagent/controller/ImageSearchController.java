package com.xr.positiveaiagent.controller;

import cn.hutool.core.util.StrUtil;
import cn.hutool.http.HttpRequest;
import cn.hutool.http.HttpResponse;
import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.*;

/**
 * 图片搜索控制器 - 直接返回 Base64 图片
 */
@Slf4j
@RestController
@RequestMapping("/ai/image")
public class ImageSearchController {

    private static final String API_KEY = "ydP7HVilMaGuqPyQ7UqkgIZTpgai6P3XKg7Tz1gH20blVHYHf9JGaiNt";
    private static final String API_URL = "https://api.pexels.com/v1/search";

    /**
     * 搜索图片，直接返回 Base64 图片数组
     */
    @GetMapping("/search")
    public Map<String, Object> searchImages(
            @RequestParam String query,
            @RequestParam(defaultValue = "3") Integer count) {
        
        Map<String, Object> result = new HashMap<>();
        
        if (count < 1) count = 1;
        if (count > 5) count = 5;
        
        log.info("搜索图片: query={}, count={}", query, count);
        
        try {
            // 1. 调用 Pexels API 获取图片 URL
            List<String> imageUrls = fetchImageUrls(query, count);
            
            if (imageUrls.isEmpty()) {
                result.put("success", false);
                result.put("message", "未找到相关图片");
                result.put("images", Collections.emptyList());
                return result;
            }
            
            // 2. 下载图片并转为 Base64
            List<String> base64Images = new ArrayList<>();
            for (String url : imageUrls) {
                String base64 = downloadImageAsBase64(url);
                if (base64 != null) {
                    base64Images.add(base64);
                }
            }
            
            result.put("success", true);
            result.put("message", "找到 " + base64Images.size() + " 张图片");
            result.put("images", base64Images);
            
            log.info("图片搜索完成，返回 {} 张图片", base64Images.size());
            
        } catch (Exception e) {
            log.error("图片搜索失败", e);
            result.put("success", false);
            result.put("message", "搜索失败: " + e.getMessage());
            result.put("images", Collections.emptyList());
        }
        
        return result;
    }

    private List<String> fetchImageUrls(String query, int count) {
        List<String> urls = new ArrayList<>();
        
        try {
            String response = HttpRequest.get(API_URL)
                    .header("Authorization", API_KEY)
                    .form("query", query)
                    .form("per_page", count)
                    .timeout(30000)
                    .execute()
                    .body();

            if (StrUtil.isBlank(response)) {
                return urls;
            }
            
            JSONObject json = JSONUtil.parseObj(response);
            JSONArray photos = json.getJSONArray("photos");
            
            if (photos == null || photos.isEmpty()) {
                return urls;
            }
            
            for (Object photoObj : photos) {
                JSONObject photo = (JSONObject) photoObj;
                JSONObject src = photo.getJSONObject("src");
                if (src != null) {
                    String url = src.getStr("small");
                    if (StrUtil.isNotBlank(url)) {
                        urls.add(url);
                    }
                }
            }
        } catch (Exception e) {
            log.error("获取图片URL失败", e);
        }
        
        return urls;
    }

    private String downloadImageAsBase64(String imageUrl) {
        try {
            HttpResponse response = HttpRequest.get(imageUrl)
                    .timeout(30000)
                    .execute();
            
            if (!response.isOk()) {
                return null;
            }
            
            byte[] imageBytes = response.bodyBytes();
            String base64 = Base64.getEncoder().encodeToString(imageBytes);
            
            String mimeType = "image/jpeg";
            String contentType = response.header("Content-Type");
            if (StrUtil.isNotBlank(contentType)) {
                if (contentType.contains("png")) {
                    mimeType = "image/png";
                } else if (contentType.contains("webp")) {
                    mimeType = "image/webp";
                }
            }
            
            return "data:" + mimeType + ";base64," + base64;
            
        } catch (Exception e) {
            log.error("下载图片失败: {}", imageUrl);
            return null;
        }
    }
}
