package com.xr.positiveaiagent.demo.invoke;

import jakarta.annotation.Resource;
import org.junit.jupiter.api.Test;

//@SpringBootTest
class HutoolAiInvokeTest {

    @Resource
    private HutoolAiInvoke hutoolAiInvoke;
    @Test
    void hutoolAiInvokeTest() {
        hutoolAiInvoke.HutoolAiInvokeTest();
    }
}