package com.xr.positiveaiagent.rag;

// 已禁用：此配置使用阿里云 DashScope 的云端 RAG 服务，需要 API KEY
// 本地版本使用 LoveAppRagCustomAdvisorFactory 提供的本地 RAG 功能

/*
import com.alibaba.cloud.ai.dashscope.api.DashScopeApi;
import com.alibaba.cloud.ai.dashscope.rag.DashScopeDocumentRetriever;
import com.alibaba.cloud.ai.dashscope.rag.DashScopeDocumentRetrieverOptions;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.advisor.RetrievalAugmentationAdvisor;
import org.springframework.ai.chat.client.advisor.api.Advisor;
import org.springframework.ai.rag.retrieval.search.DocumentRetriever;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@Slf4j
class LoveAppRagCloudAdvisorConfig {

    @Value("${spring.ai.dashscope.api-key}")
    private String dashScopeApiKey;

    @Bean
    public Advisor loveAppRagCloudAdvisor() {
        DashScopeApi dashScopeApi = new DashScopeApi(dashScopeApiKey);
        final String KNOWLEDGE_INDEX = "AI超级智能体";
        DocumentRetriever documentRetriever = new DashScopeDocumentRetriever(dashScopeApi,
                DashScopeDocumentRetrieverOptions.builder()
                        .withIndexName(KNOWLEDGE_INDEX)
                        .build());
        return RetrievalAugmentationAdvisor.builder()
                .documentRetriever(documentRetriever)
                .build();
    }
}
*/

/**
 * 云端 RAG 配置（已禁用）
 * 
 * 本配置类已被禁用，因为它依赖阿里云 DashScope 的 API KEY。
 * 本地版本使用 LoveAppRagCustomAdvisorFactory 提供的本地 RAG 功能。
 * 
 * 如需使用云端 RAG，请：
 * 1. 取消注释上面的代码
 * 2. 在 pom.xml 中启用 spring-ai-alibaba-starter 依赖
 * 3. 在 application-local.yml 中配置 spring.ai.dashscope.api-key
 */
public class LoveAppRagCloudAdvisorConfig {
    // 已禁用
}
