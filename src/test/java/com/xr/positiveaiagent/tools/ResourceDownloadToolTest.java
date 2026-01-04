package com.xr.positiveaiagent.tools;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import static org.junit.jupiter.api.Assertions.assertNotNull;

@SpringBootTest
public class ResourceDownloadToolTest {

    @Test
    public void testDownloadResource() {
        ResourceDownloadTool tool = new ResourceDownloadTool();
        String url = "https://ts4.tc.mm.bing.net/th?id=ORMS.efa49d93007be450af6d8e663c0f4601&pid=Wdp&w=312&h=196&qlt=90&c=1&rs=1&dpr=1&p=0";
        String fileName = "logo.png";
        String result = tool.downloadResource(url, fileName);
        assertNotNull(result);
    }
}
