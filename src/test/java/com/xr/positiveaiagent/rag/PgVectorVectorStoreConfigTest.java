package com.xr.positiveaiagent.rag;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.List;

@SpringBootTest
public class PgVectorVectorStoreConfigTest {

    @Autowired(required = false)
    VectorStore pgVectorVectorStore;

    @Test
    void test() {
        // 检查 VectorStore 是否可用
        if (pgVectorVectorStore == null) {
            System.out.println("VectorStore 未配置，跳过测试");
            return;
        }

        List<Document> results = pgVectorVectorStore.similaritySearch(SearchRequest.builder().query("").topK(5).build());
        System.out.println(results);
        Assertions.assertNotNull(results);
    }

}
