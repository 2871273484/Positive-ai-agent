package com.xr.positiveaiagent.tools;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

/**
 * 网络搜索工具测试 - 免费百度搜索
 */
@SpringBootTest
class WebSearchToolTest {

    @Test
    void searchWeb() {
        WebSearchTool webSearchTool = new WebSearchTool();
        String query = "人工智能";
        String result = webSearchTool.searchWeb(query);
        
        System.out.println("搜索结果:");
        System.out.println(result);
        
        Assertions.assertNotNull(result);
        Assertions.assertTrue(result.contains("搜索") || result.contains("结果"));
    }
    
    @Test
    void searchWebMultipleTimes() {
        WebSearchTool webSearchTool = new WebSearchTool();
        
        // 重置计数器
        WebSearchTool.resetSearchCallCount();
        
        // 第一次搜索
        String result1 = webSearchTool.searchWeb("Java");
        Assertions.assertNotNull(result1);
        
        // 第二次搜索
        String result2 = webSearchTool.searchWeb("Python");
        Assertions.assertNotNull(result2);
        
        // 第三次搜索
        String result3 = webSearchTool.searchWeb("JavaScript");
        Assertions.assertNotNull(result3);
        
        // 第四次搜索应该被限制
        String result4 = webSearchTool.searchWeb("C++");
        Assertions.assertTrue(result4.contains("搜索次数已达到限制"));
    }
}
