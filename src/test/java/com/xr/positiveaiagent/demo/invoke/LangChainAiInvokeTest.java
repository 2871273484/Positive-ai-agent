package com.xr.positiveaiagent.demo.invoke;

import jakarta.annotation.Resource;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
class LangChainAiInvokeTest {
    @Resource
    private LangChainAiInvoke langChainAiInvoke;
    @Test
    void testLangChainInvoke() {
        langChainAiInvoke.langChainAiInvoke();
    }
}