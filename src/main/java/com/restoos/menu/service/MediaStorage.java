package com.restoos.menu.service;

import org.springframework.core.io.Resource;
import org.springframework.web.multipart.MultipartFile;

/**
 * Storage abstraction for menu item images (ADR-010, FR-023).
 */
public interface MediaStorage {

    String storeMenuImage(MultipartFile file);

    Resource loadMenuImage(String filename);
}
