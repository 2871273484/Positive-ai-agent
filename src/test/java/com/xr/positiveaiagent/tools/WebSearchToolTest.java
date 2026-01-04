package com.xr.positiveaiagent.tools;


import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import static org.junit.jupiter.api.Assertions.*;


@SpringBootTest
@ImportAutoConfiguration(exclude = {
        org.springframework.ai.autoconfigure.mcp.server.MpcServerAutoConfiguration.class
})
public class WebSearchToolTest {


    @Test
    public void testSearchWeb() {
        WebSearchTool tool = new WebSearchTool();
        String query = "王者荣耀";
        String result = tool.searchWeb(query);
        assertNotNull(result);
    }
}
