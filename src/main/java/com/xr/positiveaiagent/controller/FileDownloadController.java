package com.xr.positiveaiagent.controller;

import cn.hutool.core.io.FileUtil;
import com.xr.positiveaiagent.constant.FileConstant;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.io.File;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

/**
 * 文件下载控制器
 */
@Slf4j
@RestController
@RequestMapping("/ai/file")
public class FileDownloadController {

    /**
     * 下载 PDF 文件
     */
    @GetMapping("/download/pdf/{fileName}")
    public ResponseEntity<Resource> downloadPdf(@PathVariable String fileName) {
        String filePath = FileConstant.FILE_SAVE_DIR + "/pdf/" + fileName;
        File file = new File(filePath);
        
        if (!file.exists()) {
            log.warn("文件不存在: {}", filePath);
            return ResponseEntity.notFound().build();
        }
        
        try {
            Resource resource = new FileSystemResource(file);
            String encodedFileName = URLEncoder.encode(fileName, StandardCharsets.UTF_8)
                    .replace("+", "%20");
            
            return ResponseEntity.ok()
                    .contentType(MediaType.APPLICATION_PDF)
                    .header(HttpHeaders.CONTENT_DISPOSITION, 
                            "attachment; filename*=UTF-8''" + encodedFileName)
                    .body(resource);
        } catch (Exception e) {
            log.error("下载文件失败", e);
            return ResponseEntity.internalServerError().build();
        }
    }
    
    /**
     * 下载普通文件
     */
    @GetMapping("/download/{fileName}")
    public ResponseEntity<Resource> downloadFile(@PathVariable String fileName) {
        String filePath = FileConstant.FILE_SAVE_DIR + "/download/" + fileName;
        File file = new File(filePath);
        
        if (!file.exists()) {
            // 尝试 file 目录
            filePath = FileConstant.FILE_SAVE_DIR + "/file/" + fileName;
            file = new File(filePath);
        }
        
        if (!file.exists()) {
            return ResponseEntity.notFound().build();
        }
        
        try {
            Resource resource = new FileSystemResource(file);
            String encodedFileName = URLEncoder.encode(fileName, StandardCharsets.UTF_8)
                    .replace("+", "%20");
            
            return ResponseEntity.ok()
                    .contentType(MediaType.APPLICATION_OCTET_STREAM)
                    .header(HttpHeaders.CONTENT_DISPOSITION, 
                            "attachment; filename*=UTF-8''" + encodedFileName)
                    .body(resource);
        } catch (Exception e) {
            log.error("下载文件失败", e);
            return ResponseEntity.internalServerError().build();
        }
    }
}
