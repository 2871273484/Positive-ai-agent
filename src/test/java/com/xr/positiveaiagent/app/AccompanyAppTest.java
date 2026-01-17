package com.xr.positiveaiagent.app;

import com.xr.positiveaiagent.advisor.ProhibitedWordAdvisor;
import jakarta.annotation.Resource;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.UUID;

@SpringBootTest
class AccompanyAppTest {

    @Resource
    private AccompanyApp accompanyAPP;

    @Test
    void testChat() {
        String chatId = UUID.randomUUID().toString();
        // 第一轮
        String message = "";
        String answer = accompanyAPP.doChat(message, chatId);
        // 第二轮
        message = "";
        answer = accompanyAPP.doChat(message, chatId);
        Assertions.assertNotNull(answer);
        // 第三轮
        message = "";
        answer = accompanyAPP.doChat(message, chatId);
        Assertions.assertNotNull(answer);
    }

    @Test
    void doChatWithReport() {
        String chatId = UUID.randomUUID().toString();
        String message = "";
        AccompanyApp.LoveReport loveReport = accompanyAPP.doChatWithReport(message, chatId);
        Assertions.assertNotNull(loveReport);
    }

    @Test
    void testProhibitedWordAdvisor() {
        String chatId = UUID.randomUUID().toString();

        String normalMessage = "";
        String answer = accompanyAPP.doChat(normalMessage, chatId);
        Assertions.assertNotNull(answer);

        String prohibitedMessage = "";

        ProhibitedWordAdvisor.ProhibitedWordException exception = Assertions.assertThrows(
                ProhibitedWordAdvisor.ProhibitedWordException.class,
                () -> accompanyAPP.doChat(prohibitedMessage, chatId));

        Assertions.assertTrue(exception.getMessage().contains(""));
        String prohibitedMessage2 = "";
        exception = Assertions.assertThrows(
                ProhibitedWordAdvisor.ProhibitedWordException.class,
                () -> accompanyAPP.doChat(prohibitedMessage2, chatId));
        Assertions.assertTrue(exception.getMessage().contains(""));
    }

    @Test
    void doChatWithRag() {
        String chatId = UUID.randomUUID().toString();
        String message = "";
        String answer =  accompanyAPP.doChatWithRag(message, chatId);
        Assertions.assertNotNull(answer);
    }

    @Test
    void doChatWithRagcloud() {
        String chatId = UUID.randomUUID().toString();
        String message = "";
        String answer =  accompanyAPP.doChatWithRag(message, chatId);
        Assertions.assertNotNull(answer);
    }

    @Test
    void doChatWithTools() {
        testMessage("帮我搜索一下 computer 相关图片");

        //测试html生成
        testMessage("生成一个HTML文件，内容是'七夕appointment'");

        //测试内嵌网页html生成
        testMessage("生成一个内嵌网页的 HTML文件，内容是'七夕appointment' 内嵌的页面为https://blog.csdn.net/jgk666666 https://mbd.baidu.com/newspage/data/dtlandingsuper?nid=dt_5035641807220252494");

        // 测试联网搜索问题的答案
        testMessage("");

        // 测试网页抓取：恋爱案例分析
        testMessage("");

        // 测试资源下载：图片下载
        testMessage("");

        // 测试终端操作：执行代码
        testMessage("");

        // 测试文件操作：保存用户档案
        testMessage("");

        // 测试 PDF 生成
        testMessage("");

        //注：以下可能调用失败
        // 测试数据库操作工具
        testMessage("");
        testMessage("");
        
        // 测试邮件发送工具
        testMessage("");
        testMessage("");
        
        // 测试日期时间工具
        testMessage("");
        testMessage("");
    }

    private void testMessage(String message) {
        String chatId = UUID.randomUUID().toString();
        String answer = accompanyAPP.doChatWithTools(message, chatId);
        System.out.println(message + "\n\n"+answer);
        Assertions.assertNotNull(answer);
    }

    @Test
    void doChatWithMcp() {
        String chatId = UUID.randomUUID().toString();
        String message = "";
        String answer =  accompanyAPP.doChatWithMcp(message, chatId);
        System.out.println(answer);
        Assertions.assertNotNull(answer);
    }

}
