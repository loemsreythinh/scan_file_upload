package com.example.security;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "uploaded_files")
public class UploadedFile {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String originalName;
    private String savedName;
    private String savedPath;
    private Long fileSize;
    private LocalDateTime uploadTime;

    public UploadedFile() {}

    public UploadedFile(String originalName, String savedName, String savedPath, Long fileSize, LocalDateTime uploadTime) {
        this.originalName = originalName;
        this.savedName = savedName;
        this.savedPath = savedPath;
        this.fileSize = fileSize;
        this.uploadTime = uploadTime;
    }

    public Long getId() { return id; }
    public String getOriginalName() { return originalName; }
    public String getSavedName() { return savedName; }
    public String getSavedPath() { return savedPath; }
    public Long getFileSize() { return fileSize; }
    public LocalDateTime getUploadTime() { return uploadTime; }
}