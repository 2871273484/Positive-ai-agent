package com.xr.positiveaiagent.tools;

import cn.hutool.core.io.FileUtil;
import com.xr.positiveaiagent.constant.FileConstant;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;

public class FileOperationTool {

    private final String FILE_DIR = FileConstant.FILE_SAVE_DIR + "/file";

    @Tool(
            name = "readFile",
            description = "Read content from a local file. Only for reading existing local files. Parameter should be filename only (e.g. test.txt), do not pass full path."
    )
    public String readFile(@ToolParam(description = "Filename, e.g. test.txt") String fileName) {
        // 防止路径拼接错误
        fileName = fileName.replace("\\", "/");
        if (fileName.contains("/")) {
            fileName = fileName.substring(fileName.lastIndexOf("/") + 1);
        }
        String filePath = FILE_DIR + "/" + fileName;
        try {
            if (!FileUtil.exist(filePath)) {
                return "文件不存在: " + fileName;
            }
            return FileUtil.readUtf8String(filePath);
        } catch (Exception e) {
            return "读取文件失败: " + e.getMessage();
        }
    }

    @Tool(
            name = "writeFile",
            description = "Write content to a local file. Use to save text or markdown content. Returns download link for .md files."
    )
    public String writeFile(
        @ToolParam(description = "Filename, e.g. result.txt or report.md") String fileName,
        @ToolParam(description = "Text content to write") String content) {
        // 防止路径拼接错误
        fileName = fileName.replace("\\", "/");
        if (fileName.contains("/")) {
            fileName = fileName.substring(fileName.lastIndexOf("/") + 1);
        }
        String filePath = FILE_DIR + "/" + fileName;
        try {
            FileUtil.mkdir(FILE_DIR);
            FileUtil.writeUtf8String(content, filePath);
            
            // 如果是 .md 文件，返回下载链接
            if (fileName.toLowerCase().endsWith(".md")) {
                return "[MD]" + fileName + "[/MD]\nMarkdown 文件已生成，点击上方链接下载。";
            }
            return "文件保存成功: " + fileName;
        } catch (Exception e) {
            return "写入文件失败: " + e.getMessage();
        }
    }
}
