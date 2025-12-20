package com.xr.positiveaiagent.rag;

import jakarta.annotation.Resource;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.annotation.Rollback;

import java.util.List;
import java.util.Map;

@SpringBootTest
public class PgVectorVectorStoreConfigTest {

    @Resource
    VectorStore pgVectorVectorStore;

    @Test
    void test() {
        List<Document> documents = List.of(
                new Document("Spring AI rocks!! Spring AI rocks!! Spring AI rocks!! Spring AI rocks!! Spring AI rocks!!", Map.of("meta1", "meta1")),
                new Document("The World is Big and Salvation Lurks Around the Corner"),
                new Document("You walk forward facing the past and you turn back toward the future.", Map.of("meta2", "meta2")));
        // 添加文档
        pgVectorVectorStore.add(documents);
        // 相似度查询
        List<Document> results = pgVectorVectorStore.similaritySearch(SearchRequest.builder().query("Spring").topK(5).build());
        Assertions.assertNotNull(results);
    }
    // 日志对象，用于打印查询结果
    private static final Logger log = LoggerFactory.getLogger(PgVectorVectorStoreConfigTest.class);

    // 注入PGVector的VectorStore Bean（通过Qualifier解决Bean冲突）


    /**
     * 测试场景：使用“婚后关系不好”作为关键词进行相似度查询
     * @Rollback(false)：关闭事务回滚，确保数据持久化（若需临时测试可移除，默认回滚）
     */
    @Test
    @Rollback(false)
    void testSimilaritySearchWithMarriageIssue() {
        // 1. 定义查询关键词
        String query = "匹配一个活泼开朗的对象";
        log.info("开始执行相似度查询，关键词：{}", query);

        // 2. 执行相似度查询（topK=5：返回最相关的5条文档，可根据需求调整）
        List<Document> results = pgVectorVectorStore.similaritySearch(
                SearchRequest.builder()
                        .query(query)
                        .topK(5) // 返回前5条相关文档
                        .build()
        );

        // 3. 断言验证：查询结果不能为空
        Assertions.assertFalse(results.isEmpty(), "关键词「" + query + "」未查询到任何相关文档！");
        log.info("✅ 关键词「{}」共查询到{}条相关文档", query, results.size());

        // 4. 遍历打印查询结果（便于查看具体匹配的文档内容）
        for (int i = 0; i < results.size(); i++) {
            Document doc = results.get(i);
            log.info("\n第{}条结果：", i + 1);
            log.info("文档内容：{}", doc.getText()); // 打印文档完整内容
            log.info("文档元数据：{}", doc.getMetadata()); // 打印文档元数据
            log.info("------------------------");
        }
    }
}

