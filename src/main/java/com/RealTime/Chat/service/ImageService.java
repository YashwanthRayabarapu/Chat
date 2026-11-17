package com.RealTime.Chat.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.unit.DataSize;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.UUID;

@Service
public class ImageService {

    @Value("${app.images.path}")
    private String directory;

    @Value("${app.media.max-size:20MB}")
    private DataSize maxSize;

    public String saveProfile(final Long roomId, final MultipartFile file) throws IOException {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("An image file is required");
        }
        if (file.getSize() > maxSize.toBytes()) {
            throw new IllegalArgumentException("Image exceeds the configured upload size limit");
        }

        final String contentType = file.getContentType();
        final String extension;
        if ("image/jpeg".equalsIgnoreCase(contentType)) {
            extension = ".jpg";
        } else if ("image/png".equalsIgnoreCase(contentType)) {
            extension = ".png";
        } else {
            throw new IllegalArgumentException("Only JPEG and PNG images are supported");
        }

        // Validate the file contents as well as the client-provided MIME type.
        if (ImageIO.read(file.getInputStream()) == null) {
            throw new IllegalArgumentException("The uploaded file is not a valid image");
        }

        final Path uploadPath = Paths.get(directory).toAbsolutePath().normalize();
        Files.createDirectories(uploadPath);

        final String uniqueFilename = "group_" + roomId + "_" + UUID.randomUUID() + extension;
        final Path filePath = uploadPath.resolve(uniqueFilename).normalize();
        if (!filePath.startsWith(uploadPath)) {
            throw new IllegalArgumentException("Invalid upload path");
        }

        Files.copy(file.getInputStream(), filePath);
        return "/images/groups/" + uniqueFilename;
    }
}
