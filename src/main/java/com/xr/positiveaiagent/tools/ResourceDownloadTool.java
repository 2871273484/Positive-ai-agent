package com.xr.positiveaiagent.tools;

import cn.hutool.core.io.FileUtil;
import cn.hutool.http.HttpUtil;
import com.xr.positiveaiagent.constant.FileConstant;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;

import java.io.File;

public class ResourceDownloadTool {

    @Tool(
            name = "downloadResource",
            description = "Download a network resource (image, file, etc.) to local storage. Parameter should be filename only (e.g. image.jpg), do not pass full path. Returns the local save path after download."
    )
    public String downloadResource(
            @ToolParam(description = "URL of the resource") String url, 
            @ToolParam(description = "Filename to save as, e.g. image.jpg") String fileName) {
        String fileDir = FileConstant.FILE_SAVE_DIR + "/download";
        // 防止路径拼接错误
        fileName = fileName.replace("\\", "/");
        if (fileName.contains("/")) {
            fileName = fileName.substring(fileName.lastIndexOf("/") + 1);
        }
        String filePath = fileDir + "/" + fileName;
        try {
            FileUtil.mkdir(fileDir);
            HttpUtil.downloadFile(url, new File(filePath));
            return "下载成功，保存路径: " + filePath;
        } catch (Exception e) {
            return "下载失败: " + e.getMessage();
        }
    }
}
