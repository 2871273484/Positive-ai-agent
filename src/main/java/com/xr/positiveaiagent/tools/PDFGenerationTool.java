package com.xr.positiveaiagent.tools;

import cn.hutool.core.io.FileUtil;
import com.itextpdf.io.font.PdfEncodings;
import com.itextpdf.kernel.font.PdfFont;
import com.itextpdf.kernel.font.PdfFontFactory;
import com.itextpdf.kernel.pdf.PdfDocument;
import com.itextpdf.kernel.pdf.PdfWriter;
import com.itextpdf.layout.Document;
import com.itextpdf.layout.element.Paragraph;
import com.itextpdf.layout.properties.TextAlignment;
import com.xr.positiveaiagent.constant.FileConstant;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;

import java.io.File;

@Slf4j
public class PDFGenerationTool {

    @Tool(description = "Generate a PDF document with the provided text content. Use this when user wants to create/save a PDF file. The content parameter must contain the actual text to put in the PDF.")
    public String generatePDF(
            @ToolParam(description = "PDF file name without path, e.g. report.pdf") String fileName,
            @ToolParam(description = "The actual text content to write into the PDF document") String content) {
        
        log.info("========== PDF生成工具被调用 ==========");
        log.info("文件名: {}", fileName);
        log.info("内容参数: {}", content);
        log.info("内容长度: {}", content != null ? content.length() : "null");
        
        // 确保文件名以 .pdf 结尾
        if (fileName == null || fileName.trim().isEmpty()) {
            fileName = "document.pdf";
        }
        if (!fileName.toLowerCase().endsWith(".pdf")) {
            fileName = fileName + ".pdf";
        }
        
        // 检查内容
        if (content == null || content.trim().isEmpty()) {
            log.error("PDF内容为空！");
            return "PDF 生成失败: 内容不能为空，请提供要写入PDF的文本内容";
        }
        
        String fileDir = FileConstant.FILE_SAVE_DIR + "/pdf";
        String filePath = fileDir + "/" + fileName;
        
        try {
            // 创建目录
            FileUtil.mkdir(fileDir);
            
            // 查找可用的中文字体
            PdfFont font = findChineseFont();
            
            // 创建PDF
            PdfWriter writer = new PdfWriter(filePath);
            PdfDocument pdf = new PdfDocument(writer);
            Document document = new Document(pdf);
            
            if (font != null) {
                document.setFont(font);
            }
            document.setFontSize(12);
            
            // 写入内容
            String[] lines = content.split("\n");
            int lineCount = 0;
            for (String line : lines) {
                if (line != null && !line.trim().isEmpty()) {
                    Paragraph p = new Paragraph(line.trim());
                    p.setTextAlignment(TextAlignment.LEFT);
                    p.setMarginBottom(6);
                    document.add(p);
                    lineCount++;
                }
            }
            
            document.close();
            
            // 验证文件
            File file = new File(filePath);
            log.info("PDF生成完成: {}, 大小: {} bytes, 写入 {} 行", filePath, file.length(), lineCount);
            
            if (file.length() < 100) {
                log.warn("PDF文件过小，可能生成失败");
            }
            
            return "[PDF]" + fileName + "[/PDF]";
            
        } catch (Exception e) {
            log.error("PDF生成异常: {}", e.getMessage(), e);
            return "PDF 生成失败: " + e.getMessage();
        }
    }
    
    private PdfFont findChineseFont() {
        // Windows 字体路径
        String[] fontPaths = {
                "C:/Windows/Fonts/simsun.ttc,0",
                "C:/Windows/Fonts/simhei.ttf",
                "C:/Windows/Fonts/msyh.ttc,0",
                "C:/Windows/Fonts/msyhl.ttc,0",
                "C:/Windows/Fonts/simkai.ttf",
                "C:/Windows/Fonts/simfang.ttf"
        };
        
        for (String fontPath : fontPaths) {
            try {
                String path = fontPath.contains(",") ? fontPath.split(",")[0] : fontPath;
                if (new File(path).exists()) {
                    log.info("找到字体: {}", fontPath);
                    return PdfFontFactory.createFont(fontPath, PdfEncodings.IDENTITY_H,
                            PdfFontFactory.EmbeddingStrategy.PREFER_EMBEDDED);
                }
            } catch (Exception e) {
                log.debug("字体加载失败: {}", fontPath);
            }
        }
        
        log.warn("未找到中文字体，PDF可能无法显示中文");
        return null;
    }
}
