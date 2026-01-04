package com.xr.positiveaiagent.tools;

import cn.hutool.core.io.FileUtil;
import cn.hutool.http.HttpUtil;
import com.xr.positiveaiagent.constant.FileConstant;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;

import java.io.File;

public class ResourceDownloadTool {

    /**
     * 下载网络资源到本地
     * 适用场景：用户需要下载网络上的资源（图片、文档、压缩包等）到本地存储时调用
     * 参数约束：
     * - filename：仅传文件名（含后缀，如image.jpg、data.zip），严禁传递完整URL或本地路径
     * 输出规则：返回资源在本地的完整保存路径（可直接用于前端访问/本地读取）
     * 禁用场景：不支持下载需要登录/权限验证的资源、不支持断点续传、不支持大于100MB的文件
     */
    @Tool(
            name = "downloadResource",
            description = "Download network resources (images, documents, compressed packages, etc.) to local storage. Use ONLY when user needs to save online resources to local. " +
                    "Parameter rules: " +
                    "- filename: Pass ONLY the file name with suffix (e.g. image.jpg, data.zip), NEVER pass full URL or local path; " +
                    "Return rule: Return the full local save path of the resource (directly usable for frontend access/local reading). " +
                    "Forbidden scenarios: Do NOT use for resources requiring login/permission verification, resumable download, or files larger than 100MB."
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
