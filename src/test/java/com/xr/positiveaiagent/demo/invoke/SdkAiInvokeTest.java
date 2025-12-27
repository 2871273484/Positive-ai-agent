package com.xr.positiveaiagent.demo.invoke;

import jakarta.annotation.Resource;
import org.junit.jupiter.api.Test;


//@SpringBootTest
class SdkAiInvokeTest {

    @Resource
    private SdkAiInvoke sdkAiInvoke;
    @Test
    void testSdkAiInvoke() {
        sdkAiInvoke.testSdkAiInvoke();
    }
}