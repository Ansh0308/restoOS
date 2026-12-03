package com.restoos.menu.web;

import com.restoos.menu.service.MediaStorage;
import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

/**
 * Serves validated menu item photography from local media storage (/images/menu/**).
 */
@Controller
public class MenuMediaController {

    private final MediaStorage mediaStorage;

    public MenuMediaController(MediaStorage mediaStorage) {
        this.mediaStorage = mediaStorage;
    }

    @GetMapping("/images/menu/{filename}")
    public ResponseEntity<Resource> serveMenuImage(@PathVariable String filename) {
        Resource resource = mediaStorage.loadMenuImage(filename);
        MediaType contentType = filename.endsWith(".png")
                ? MediaType.IMAGE_PNG
                : (filename.endsWith(".webp") ? MediaType.parseMediaType("image/webp") : MediaType.IMAGE_JPEG);
        return ResponseEntity.ok()
                .contentType(contentType)
                .body(resource);
    }
}
