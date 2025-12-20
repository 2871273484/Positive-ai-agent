package com.xr.positiveaiagent.rag;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.annotation.Rollback;

import java.util.List;

/**
 * PGVector简单测试类（匹配词：婚后关系不好）
 * 解决了DashScope batch size限制问题后，测试相似度查询
 */
@SpringBootTest
public class PgVectorSimpleTest {

    private static final Logger log = LoggerFactory.getLogger(PgVectorSimpleTest.class);

    @Autowired
    private VectorStore pgVectorVectorStore;

    @Test
    @Rollback(false)
    void testSimilaritySearchWithMarriageIssue() {
        // 1. 定义查询关键词
        String query = "婚后关系不好";
        log.info("开始执行相似度查询，关键词：{}", query);

        // 2. 执行相似度查询（topK=5：返回最相关的5条文档）
        List<Document> results = pgVectorVectorStore.similaritySearch(
                SearchRequest.builder()
                        .query(query)
                        .topK(5)
                        .build()
        );

        // 3. 断言验证：查询结果不能为空
        Assertions.assertFalse(results.isEmpty(), "关键词「" + query + "」未查询到任何相关文档！");
        log.info("✅ 关键词「{}」共查询到{}条相关文档", query, results.size());

        // 4. 遍历打印查询结果
        for (int i = 0; i < results.size(); i++) {
            Document doc = results.get(i);
            log.info("\n第{}条结果：", i + 1);
            log.info("文档内容：{}", doc.getText());
            log.info("文档元数据：{}", doc.getMetadata());
            log.info("------------------------");
        }
    }
}