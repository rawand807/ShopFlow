package com.shopflow.backend.service;

import com.shopflow.backend.config.ShopFlowProperties;
import com.shopflow.backend.exception.BusinessException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class FileStorageService {

    private static final Set<String> EXTENSIONS = Set.of("jpg", "jpeg", "png", "webp", "gif");

    private final ShopFlowProperties props;

    /** Enregistre l'image sous un nom aleatoire et renvoie son URL publique (/uploads/...). */
    public String store(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException("Aucun fichier reçu");
        }
        String original = file.getOriginalFilename() == null ? "" : file.getOriginalFilename();
        int dot = original.lastIndexOf('.');
        String ext = dot >= 0 ? original.substring(dot + 1).toLowerCase(Locale.ROOT) : "";
        String contentType = file.getContentType() == null ? "" : file.getContentType();
        if (!EXTENSIONS.contains(ext) || !contentType.startsWith("image/")) {
            throw new BusinessException("Format non supporté : utilisez une image JPG, PNG, WEBP ou GIF");
        }
        try {
            Path dir = Path.of(props.getUploadDir()).toAbsolutePath();
            Files.createDirectories(dir);
            String name = UUID.randomUUID() + "." + ext;
            try (InputStream in = file.getInputStream()) {
                Files.copy(in, dir.resolve(name), StandardCopyOption.REPLACE_EXISTING);
            }
            return "/uploads/" + name;
        } catch (IOException e) {
            throw new BusinessException("Impossible d'enregistrer le fichier");
        }
    }
}
