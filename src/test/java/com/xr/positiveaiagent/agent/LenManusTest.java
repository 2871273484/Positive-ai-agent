package com.xr.positiveaiagent.agent;

import jakarta.annotation.Resource;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
class PositiveManusTest {

    @Resource
    private PositiveManus positiveManus;

    @Test
    public void run() {
        String userPrompt = """
                AAA
                """ ;
        String answer = positiveManus.run(userPrompt);
        System.out.println(answer);
        Assertions.assertNotNull(answer);
    }
}