package com.example.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.net.MalformedURLException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/files")
public class FileUploadController {

    private final ClamAVScannerService scannerService;
    private final UploadedFileRepository fileRepository;

    @Value("${file.upload-dir:uploads}")
    private String uploadDir;

    // UPDATE 2: Add fileRepository to the constructor
    public FileUploadController(ClamAVScannerService scannerService, UploadedFileRepository fileRepository) {
        this.scannerService = scannerService;
        this.fileRepository = fileRepository;
    }

    @PostMapping("/upload")
    public ResponseEntity<?> uploadFile(@RequestParam("file") MultipartFile file) {
        if (file.isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of("message", "File មិនអាចទទេបានទេ។"));
        }

        // ១. ស្កែន File រកវីរុសជាមុនសិន
        ClamAVScannerService.ScanResult result = scannerService.scanFile(file);

        if (!result.isClean()) {
            // បើឃើញវីរុស Reject ចោលភ្លាមៗ
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of(
                "status", "REJECTED",
                "reason", result.message()
            ));
        }

        try {
            // ២. រក្សាទុក (Save File) ចូលក្នុង Folder
            Path uploadPath = Paths.get(uploadDir).toAbsolutePath().normalize();
            Files.createDirectories(uploadPath);

            String fileName = System.currentTimeMillis() + "_" + file.getOriginalFilename();
            Path target = uploadPath.resolve(fileName).normalize();
            Files.copy(file.getInputStream(), target, StandardCopyOption.REPLACE_EXISTING);

            // <-- UPDATE 3: Save metadata to PostgreSQL Database
            UploadedFile dbRecord = new UploadedFile(
                file.getOriginalFilename(),
                fileName,
                target.toAbsolutePath().toString(),
                file.getSize(),
                LocalDateTime.now()
            );
            UploadedFile savedFile = fileRepository.save(dbRecord);

            return ResponseEntity.ok(Map.of(
                "status", "SUCCESS",
                "id", savedFile.getId(),
                "fileName", fileName,
                "downloadUrl", "/api/files/download/" + fileName,
                "savedPath", target.toAbsolutePath().toString(),
                "message", "File គ្មានវីរុសទេ និងត្រូវបាន Saved ចូល DB ដោយជោគជ័យ។",
                "result", "true"
            ));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(Map.of(
                "status", "ERROR",
                "message", "មិនអាចរក្សាទុក File បានទេ៖ " + e.getMessage()
            ));
        }
    }

    // <-- UPDATE 4: Add endpoint to retrieve all records from DB
    @GetMapping("/list")
    public ResponseEntity<List<UploadedFile>> getAllFiles() {
        return ResponseEntity.ok(fileRepository.findAll());
    }

    // ចូលប្រើ URL នេះដើម្បី Download File រក្សាទុកចូលក្នុង PC
    @GetMapping("/download/{fileName}")
    public ResponseEntity<?> downloadFile(@PathVariable String fileName) {
        try {
            Path uploadPath = Paths.get(uploadDir).toAbsolutePath().normalize();
            Path file = uploadPath.resolve(fileName).normalize();

            // ការពារមិនឱ្យ Access File ក្រៅ Folder
            if (!file.startsWith(uploadPath) || !Files.exists(file)) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of(
                    "message", "រកមិនឃើញ File ទេ។"
                ));
            }

            Resource resource = new UrlResource(file.toUri());
            if (!resource.exists() || !resource.isReadable()) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of(
                    "message", "រកមិនឃើញ File ទេ។"
                ));
            }

            // ប្រាប់ Browser ឱ្យ Download File ចូល PC
            return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + fileName + "\"")
                .body(resource);

        } catch (MalformedURLException e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(Map.of(
                "message", "មានបញ្ហាក្នុងការ Download File។"
            ));
        }
    }
}