package com.mivorashop.service;

import com.mivorashop.exception.ApiException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.*;
import java.util.*;

@Service
public class FileStorageService {

    private static final Set<String> IMAGE_EXTENSIONS = Set.of("jpg", "jpeg", "png", "webp", "gif");
    private static final Set<String> DOC_EXTENSIONS = Set.of("jpg", "jpeg", "png", "webp", "pdf");
    private static final long MAX_BYTES = 5L * 1024L * 1024L;

    @Value("${app.upload.dir:uploads/products}")
    private String uploadDir;

    @Value("${app.upload.docs-dir:uploads/documents}")
    private String docsDir;

    public String storeProductImage(MultipartFile file) {
        return store(file, uploadDir, "/uploads/products/", "prod_", IMAGE_EXTENSIONS, true);
    }

    public List<String> storeProductImages(MultipartFile[] files) {
        if (files == null || files.length == 0) {
            throw ApiException.badRequest("Please select at least one image file.");
        }
        List<String> urls = new ArrayList<>();
        for (MultipartFile f : files) {
            if (f != null && !f.isEmpty()) {
                urls.add(storeProductImage(f));
            }
        }
        if (urls.isEmpty()) {
            throw ApiException.badRequest("No valid image files were uploaded.");
        }
        return urls;
    }

    public String storeSellerDocument(MultipartFile file) {
        return store(file, docsDir, "/uploads/documents/", "doc_", DOC_EXTENSIONS, false);
    }

    private String store(MultipartFile file, String baseDir, String urlPrefix, String prefix,
                         Set<String> allowedExts, boolean imageOnly) {
        if (file == null || file.isEmpty()) {
            throw ApiException.badRequest("Please choose a file to upload.");
        }
        if (file.getSize() > MAX_BYTES) {
            throw ApiException.badRequest("File must be 5 MB or smaller.");
        }
        String original = file.getOriginalFilename() == null ? "" : file.getOriginalFilename();
        String ext = "";
        int dot = original.lastIndexOf('.');
        if (dot >= 0 && dot < original.length() - 1) {
            ext = original.substring(dot + 1).toLowerCase();
        }
        if (!allowedExts.contains(ext)) {
            throw ApiException.badRequest("Allowed file types: " + String.join(", ", allowedExts).toUpperCase());
        }
        if (imageOnly) {
            String ct = file.getContentType();
            if (ct == null || !ct.toLowerCase().startsWith("image/")) {
                throw ApiException.badRequest("Uploaded file must be a valid image.");
            }
        }

        try {
            Path dir = Paths.get(baseDir).toAbsolutePath().normalize();
            Files.createDirectories(dir);
            String filename = prefix + UUID.randomUUID().toString().replace("-", "").substring(0, 16) + "." + ext;
            Path target = dir.resolve(filename).normalize();
            if (!target.startsWith(dir)) {
                throw ApiException.badRequest("Invalid file path.");
            }
            try (InputStream in = file.getInputStream()) {
                Files.copy(in, target, StandardCopyOption.REPLACE_EXISTING);
            }
            return urlPrefix + filename;
        } catch (IOException e) {
            throw ApiException.badRequest("Failed to store uploaded file: " + e.getMessage());
        }
    }
}
