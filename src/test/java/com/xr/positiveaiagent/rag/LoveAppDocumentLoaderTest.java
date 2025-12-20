package com.xr.positiveaiagent.rag;

import jakarta.annotation.Resource;
import org.junit.jupiter.api.Test;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
class LoveAppDocumentLoaderTest {

    @Resource
    private LoveAppDocumentLoader loveAppDocumentLoader;

    @Resource
    VectorStore pgVectorVectorStore;

    @Test
    void loadMarkdowns() {
    loveAppDocumentLoader.loadMarkdowns();
    }

}