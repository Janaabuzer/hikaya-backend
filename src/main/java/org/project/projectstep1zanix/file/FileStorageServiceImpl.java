package org.project.projectstep1zanix.file;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

@Service
public class FileStorageServiceImpl implements FileStorageService {

    private static final Logger log = LoggerFactory.getLogger(FileStorageServiceImpl.class);

    private final Path uploadRoot;
    private final long maxFileSize;
    private final List<String> allowedExtensions = Arrays.asList("jpg", "jpeg", "png", "webp");

    public FileStorageServiceImpl(
            @Value("${file.upload-dir:uploads}") String uploadDir,
            @Value("${file.max-size-bytes:2097152}") long maxFileSize
    ) {
        this.uploadRoot = Paths.get(uploadDir).toAbsolutePath().normalize();
        this.maxFileSize = maxFileSize;
    }

    @Override
    public String saveFile(MultipartFile file, String subDirectory) {
        log.info(
                "Preparing to store upload subDirectory={} originalFilename={} contentType={} sizeBytes={}",
                subDirectory,
                file.getOriginalFilename(),
                file.getContentType(),
                file.getSize()
        );

        if (file.isEmpty()) {
            log.warn("Upload rejected because file is empty subDirectory={} originalFilename={}",
                    subDirectory, file.getOriginalFilename());
            throw new IllegalArgumentException("File is empty.");
        }

        if (file.getSize() > maxFileSize) {
            log.warn("Upload rejected because file is too large subDirectory={} originalFilename={} sizeBytes={} maxSizeBytes={}",
                    subDirectory, file.getOriginalFilename(), file.getSize(), maxFileSize);
            throw new IllegalArgumentException("File size exceeds configured limit of " + maxFileSize + " bytes.");
        }

        String originalFilename = StringUtils.cleanPath(file.getOriginalFilename());
        if (originalFilename.contains("..")) {
            log.warn("Upload rejected because file name is invalid subDirectory={} originalFilename={}",
                    subDirectory, originalFilename);
            throw new IllegalArgumentException("Invalid file name.");
        }

        String extension = getFileExtension(originalFilename);

        if (!allowedExtensions.contains(extension.toLowerCase())) {
            log.warn("Upload rejected because extension is not allowed subDirectory={} originalFilename={} extension={}",
                    subDirectory, originalFilename, extension);
            throw new IllegalArgumentException("Invalid file format. Only jpg, jpeg, png, and webp are allowed.");
        }

        String newFilename = UUID.randomUUID() + "." + extension.toLowerCase();
        String cleanSubDirectory = normalizeSubDirectory(subDirectory);
        Path targetLocation = uploadRoot.resolve(cleanSubDirectory).normalize();

        if (!targetLocation.startsWith(uploadRoot)) {
            throw new IllegalArgumentException("Invalid upload directory.");
        }

        try {
            if (!Files.exists(targetLocation)) {
                Files.createDirectories(targetLocation);
            }
            Path filePath = targetLocation.resolve(newFilename);
            Files.copy(file.getInputStream(), filePath, StandardCopyOption.REPLACE_EXISTING);
            String storedPath = "/uploads/" + cleanSubDirectory.replace("\\", "/") + "/" + newFilename;
            log.info("Stored upload originalFilename={} storedPath={} sizeBytes={}",
                    originalFilename, storedPath, file.getSize());
            return storedPath;
        } catch (IOException ex) {
            log.error("Could not store upload originalFilename={} subDirectory={}",
                    originalFilename, cleanSubDirectory, ex);
            throw new RuntimeException("Could not store file " + newFilename + ". Please try again!", ex);
        }
    }

    @Override
    public void deleteFile(String filePath) {
        if (filePath != null && !filePath.trim().isEmpty()) {
            Path fileToDeletePath = resolveStoredPath(filePath);
            try {
                if (Files.exists(fileToDeletePath) && Files.isRegularFile(fileToDeletePath)) {
                    Files.delete(fileToDeletePath);
                    log.info("Deleted stored upload filePath={}", filePath);
                } else {
                    log.info("Stored upload file did not exist for delete filePath={}", filePath);
                }
            } catch (IOException ex) {
                log.warn("Could not delete file {}", filePath, ex);
            }
        }
    }

    private String normalizeSubDirectory(String subDirectory) {
        String cleanSubDirectory = StringUtils.cleanPath(subDirectory == null ? "" : subDirectory).replace("\\", "/");
        Path subDirectoryPath = Paths.get(cleanSubDirectory).normalize();

        if (cleanSubDirectory.isBlank()
                || subDirectoryPath.isAbsolute()
                || cleanSubDirectory.startsWith("../")
                || cleanSubDirectory.equals("..")
                || cleanSubDirectory.contains("/../")) {
            throw new IllegalArgumentException("Invalid upload directory.");
        }

        return cleanSubDirectory;
    }

    private Path resolveStoredPath(String filePath) {
        String cleanPath = StringUtils.cleanPath(filePath.trim()).replace("\\", "/");

        if (cleanPath.startsWith("/")) {
            cleanPath = cleanPath.substring(1);
        }

        if (cleanPath.startsWith("uploads/")) {
            cleanPath = cleanPath.substring("uploads/".length());
        }

        Path relativePath = Paths.get(cleanPath).normalize();
        Path resolvedPath = uploadRoot.resolve(relativePath).normalize();

        if (relativePath.isAbsolute() || !resolvedPath.startsWith(uploadRoot)) {
            throw new IllegalArgumentException("Invalid stored file path.");
        }

        return resolvedPath;
    }

    private String getFileExtension(String filename) {
        if (filename == null || filename.lastIndexOf(".") == -1) {
            return "";
        }
        return filename.substring(filename.lastIndexOf(".") + 1);
    }
}

