package com.xr.positiveaiagent.tools;


import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
@ImportAutoConfiguration(exclude = {
        org.springframework.ai.autoconfigure.mcp.server.MpcServerAutoConfiguration.class
})
public class WebSearchToolTest {

    @Value("${search-api.api-key}")
    private String searchApiKey;

//    @Test
//    public void testSearchWeb() {
//        WebSearchTool tool = new WebSearchTool(searchApiKey);
//        String query = "王者荣耀故氏";
//        String result = tool.searchWeb(query);
//        assertNotNull(result);
//    }
}
