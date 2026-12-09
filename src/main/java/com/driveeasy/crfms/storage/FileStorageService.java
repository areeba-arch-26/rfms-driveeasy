package com.driveeasy.crfms.storage;

import com.driveeasy.crfms.common.ApiException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

/**
 * Single responsibility: save uploaded images to disk and return a relative path
 * that the browser can open as /files/{path}. Only image types are accepted.
 */
@Service
public class FileStorageService {
    private static final Set<String> ALLOWED = Set.of("jpg", "jpeg", "png", "webp", "gif");
    private final Path root;

    public FileStorageService(@Value("${crfms.upload-dir:uploads}") String dir) {
        this.root = Paths.get(dir).toAbsolutePath().normalize();
    }

    public Path getRoot() { return root; }

    public String store(MultipartFile file, String folder) {
        if (file == null || file.isEmpty()) {
            throw ApiException.badRequest("An uploaded file is empty");
        }
        String original = file.getOriginalFilename() == null ? "" : file.getOriginalFilename();
        int dot = original.lastIndexOf('.');
        String ext = dot >= 0 ? original.substring(dot + 1).toLowerCase(Locale.ROOT) : "";
        if (!ALLOWED.contains(ext)) {
            throw ApiException.badRequest("Only image files (jpg, png, webp, gif) are allowed");
        }
        try {
            Path dir = root.resolve(folder);
            Files.createDirectories(dir);
            String name = UUID.randomUUID() + "." + ext;
            Files.copy(file.getInputStream(), dir.resolve(name));
            return folder + "/" + name;
        } catch (IOException e) {
            throw new ApiException(org.springframework.http.HttpStatus.INTERNAL_SERVER_ERROR, "Could not save the file");
        }
    }

    public List<String> storeAll(List<MultipartFile> files, String folder) {
        List<String> paths = new ArrayList<>();
        if (files == null) return paths;
        for (MultipartFile f : files) {
            if (f != null && !f.isEmpty()) paths.add(store(f, folder));
        }
        return paths;
    }
}
