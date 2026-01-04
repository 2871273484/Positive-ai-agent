package com.xr.positiveimagesearchmcpserver.tools;

import jakarta.annotation.Resource;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class ImageSearchToolTest {

    @Resource
    private ImageSearchTool imageSearchTool;
    @Test
void searchImage() {
    try {
        String result = imageSearchTool.searchImage("电脑", 3);
        // 验证返回值不为null
        Assertions.assertNotNull(result, "搜索结果不应为null");
        // 验证返回值不为空字符串
        Assertions.assertFalse(result.trim().isEmpty(), "搜索结果不应为空字符串");
        // 验证返回值长度在合理范围内（假设最大长度为10000）
        Assertions.assertTrue(result.length() <= 10000, "搜索结果长度应在合理范围内");
    } catch (Exception e) {
        // 捕获并重新抛出异常，提供更清晰的错误信息
        throw new RuntimeException("搜索图片时发生异常: " + e.getMessage(), e);
    }
}


    @Test
    void searchMediumImages() {
    }
}