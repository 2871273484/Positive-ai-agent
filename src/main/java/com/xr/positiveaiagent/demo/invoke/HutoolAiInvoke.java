package com.xr.positiveaiagent.demo.invoke;

import cn.hutool.http.HttpRequest;
import cn.hutool.http.HttpResponse;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Http方式调用AI大模型
 * 使用 Hutool 工具类调用阿里云百炼 Chat Completions API
 */
@Component
public class HutoolAiInvoke {
    // 百炼 API 地址（兼容 OpenAI 格式）
    private static final String API_URL = "https://dashscope.aliyuncs.com/compatible-mode/v1/chat/completions";

    // 2. 实例变量，通过@Value注入配置值
    @Value("${spring.ai.dashscope.api-key}")
    private String dashScopeApiKey;

    // 3. 静态变量，用于在静态方法中访问注入的api-key
    private static String STATIC_API_KEY;

    // 4. Spring Bean初始化后，将实例变量赋值给静态变量（@PostConstruct保证注入完成后执行）
    @PostConstruct
    public void initApiKey() {
        STATIC_API_KEY = this.dashScopeApiKey;
    }

    public void HutoolAiInvokeTest() {
        // 1. 构建请求参数（与 curl 中的 -d 数据一致）
        Map<String, Object> requestBody = new HashMap<>();
        // 模型名称（保持与 curl 一致：qwen-plus）
        requestBody.put("model", "qwen-plus");
        // 消息列表（system + user）
        List<Map<String, String>> messages = List.of(
                Map.of("role", "system", "content", "You are a helpful assistant."),
                Map.of("role", "user", "content", "你是谁？")
        );
        requestBody.put("messages", messages);

        // 2. 发送 POST 请求（Hutool 链式调用简化）
        try (HttpResponse response = HttpRequest.post(API_URL)
                // 设置请求头（Authorization + Content-Type）
                .header("Authorization", "Bearer " + STATIC_API_KEY)
                .header("Content-Type", "application/json")
                // 将 Map 转为 JSON 字符串（Hutool JSONUtil 自动处理）
                .body(JSONUtil.toJsonStr(requestBody))
                // 执行请求（超时时间设置为 30 秒，可按需调整）
                .timeout(30000)
                .execute()) {

            // 3. 解析响应结果
            int statusCode = response.getStatus();
            String responseBody = response.body();

            if (statusCode == 200) {
                // 响应成功：解析 JSON 并提取模型回复
                JSONObject jsonObject = JSONUtil.parseObj(responseBody);
                // 从 choices 中获取第一个回复的 content
                String reply = jsonObject.getJSONArray("choices")
                        .getJSONObject(0)
                        .getJSONObject("message")
                        .getStr("content");
                
                System.out.println("模型回复：");
                System.out.println(reply);
            } else {
                // 响应失败：打印状态码和错误信息
                System.err.println("请求失败，状态码：" + statusCode);
                System.err.println("错误信息：" + responseBody);
            }
        } catch (Exception e) {
            // 捕获网络异常等
            System.err.println("调用 API 时发生异常：" + e.getMessage());
            e.printStackTrace();
        }
    }
}