package com.xr.positiveaiagent.demo.rag;

import jakarta.annotation.Resource;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.ai.rag.Query;

import java.util.List;

//@SpringBootTest
class MutiQueryExpanderDemoTest {

    @Resource
    private MutiQueryExpanderDemo mutiQueryExpanderDemo;
    @Test
    void expand(){
        List<Query> queries = mutiQueryExpanderDemo.expand("谁是positive啊？");
        Assertions.assertNotNull(queries);
    }
}