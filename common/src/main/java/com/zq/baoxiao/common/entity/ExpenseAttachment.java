package com.zq.baoxiao.common.entity;

import com.zq.baoxiao.common.enums.AttachmentStatus;
import com.zq.baoxiao.common.enums.FileType;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "expense_attachments")
public class ExpenseAttachment {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @Column(name = "report_id", nullable = false)
    private Long reportId;
    
    @Column(name = "segment_id")
    private Long segmentId;
    
    @Enumerated(EnumType.STRING)
    @Column(name = "file_type", length = 20)
    private FileType fileType;
    
    @Column(name = "file_name", length = 255)
    private String fileName;
    
    @Column(name = "file_path", length = 500)
    private String filePath;
    
    @Column(name = "file_hash", length = 64)
    private String fileHash;
    
    @Column(name = "ocr_amount", precision = 12, scale = 2)
    private BigDecimal ocrAmount;
    
    @Column(name = "verified_amount", precision = 12, scale = 2)
    private BigDecimal verifiedAmount;
    
    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private AttachmentStatus status;
    
    @Column(name = "created_at")
    private LocalDateTime createdAt;
    
    @Column(name = "verified_at")
    private LocalDateTime verifiedAt;
    
    @PrePersist
    public void prePersist() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
        if (status == null) {
            status = AttachmentStatus.PENDING;
        }
    }
}
