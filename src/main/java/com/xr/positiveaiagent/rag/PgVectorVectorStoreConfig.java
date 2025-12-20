package com.xr.positiveaiagent.rag;

import jakarta.annotation.Resource;
import org.springframework.ai.document.Document;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.ai.vectorstore.pgvector.PgVectorStore;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.ArrayList;
import java.util.List;

import static org.springframework.ai.vectorstore.pgvector.PgVectorStore.PgDistanceType.COSINE_DISTANCE;
import static org.springframework.ai.vectorstore.pgvector.PgVectorStore.PgIndexType.HNSW;

@Configuration
public class PgVectorVectorStoreConfig {

    @Resource
    private LoveAppDocumentLoader loveAppDocumentLoader;

    // DashScope嵌入模型的单次最大batch size（官方限制为10）
    private static final int BATCH_SIZE = 10;

    @Bean
    public VectorStore pgVectorVectorStore(JdbcTemplate jdbcTemplate, EmbeddingModel dashscopeEmbeddingModel) {
        // 1. 初始化PGVector
        VectorStore vectorStore = PgVectorStore.builder(jdbcTemplate, dashscopeEmbeddingModel)
                .dimensions(1536)                    // 需与嵌入模型维度匹配
                .distanceType(COSINE_DISTANCE)
                .indexType(HNSW)
                .initializeSchema(true)
                .schemaName("public")
                .vectorTableName("vector_store")
                .maxDocumentBatchSize(10000)         // 这个是PGVector的数据库批量插入上限，与DashScope无关
                .build();

        // 2. 加载文档并分批次添加
        List<Document> documents = loveAppDocumentLoader.loadMarkdowns();
        if (!documents.isEmpty()) {
            // 分批次处理文档（每批次10条）
            batchAddDocuments(vectorStore, documents, BATCH_SIZE);
        }

        return vectorStore;
    }

    /**
     * 分批次添加文档到向量库
     * @param vectorStore 向量库
     * @param documents 所有文档
     * @param batchSize 每批次大小（不超过10）
     */
    private void batchAddDocuments(VectorStore vectorStore, List<Document> documents, int batchSize) {
        List<Document> batch = new ArrayList<>();
        for (int i = 0; i < documents.size(); i++) {
            batch.add(documents.get(i));
            // 达到批次大小或遍历到最后一条，执行添加
            if ((i + 1) % batchSize == 0 || i == documents.size() - 1) {
                vectorStore.add(batch);
                batch.clear(); // 清空批次，准备下一批
            }
        }
    }
}