package com.movie.cms.controller;

import com.movie.cms.service.StorageService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/files")
@CrossOrigin(origins = "*")
public class FileController {

    @Autowired
    private StorageService storageService;

    /**
     * 获取文件
     */
    @GetMapping("/{type}/{year}/{month}/{day}/{filename}")
    public ResponseEntity<byte[]> getFile(
            @PathVariable String type,
            @PathVariable String year,
            @PathVariable String month,
            @PathVariable String day,
            @PathVariable String filename) {
        
        String path = type + "/" + year + "/" + month + "/" + day + "/" + filename;
        byte[] data = storageService.getFile(path);
        
        MediaType mediaType = getMediaType(filename);
        return ResponseEntity.ok()
                .contentType(mediaType)
                .body(data);
    }

    private MediaType getMediaType(String filename) {
        String ext = filename.substring(filename.lastIndexOf('.') + 1).toLowerCase();
        return switch (ext) {
            case "jpg", "jpeg" -> MediaType.IMAGE_JPEG;
            case "png" -> MediaType.IMAGE_PNG;
            case "gif" -> MediaType.IMAGE_GIF;
            case "webp" -> MediaType.valueOf("image/webp");
            case "mp4" -> MediaType.valueOf("video/mp4");
            case "webm" -> MediaType.valueOf("video/webm");
            default -> MediaType.APPLICATION_OCTET_STREAM;
        };
    }
}
