package com.zq.baoxiao.service.service;

import com.zq.baoxiao.common.dto.VerifyAttachmentRequest;
import com.zq.baoxiao.common.entity.ExpenseAttachment;
import com.zq.baoxiao.common.enums.AttachmentStatus;
import com.zq.baoxiao.common.enums.FileType;
import com.zq.baoxiao.common.exception.BusinessException;
import com.zq.baoxiao.service.repository.ExpenseAttachmentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.math.BigDecimal;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Random;

@Service
@RequiredArgsConstructor
public class AttachmentService {
    
    private final ExpenseAttachmentRepository attachmentRepository;
    private final Random random = new Random();
    
    @Transactional
    public ExpenseAttachment uploadAttachment(Long reportId, Long segmentId, MultipartFile file, FileType fileType) {
        String fileHash = calculateFileHash(file);
        
        if (fileHash != null) {
            boolean exists = attachmentRepository.existsByFileHashExcludingReport(fileHash, reportId);
            if (exists) {
                throw new BusinessException("该票据已在其他报销单中上传");
            }
        }
        
        ExpenseAttachment attachment = ExpenseAttachment.builder()
                .reportId(reportId)
                .segmentId(segmentId)
                .fileType(fileType)
                .fileName(file.getOriginalFilename())
                .filePath("/uploads/" + reportId + "/" + System.currentTimeMillis() + "_" + file.getOriginalFilename())
                .fileHash(fileHash)
                .status(AttachmentStatus.PENDING)
                .build();
        
        return attachmentRepository.save(attachment);
    }
    
    @Transactional
    public ExpenseAttachment performOcr(Long attachmentId) {
        ExpenseAttachment attachment = attachmentRepository.findById(attachmentId)
                .orElseThrow(() -> new BusinessException("附件不存在"));
        
        BigDecimal ocrAmount = simulateOcrRecognition(attachment.getFileName());
        attachment.setOcrAmount(ocrAmount);
        
        return attachmentRepository.save(attachment);
    }
    
    @Transactional
    public ExpenseAttachment verifyAttachment(Long attachmentId, VerifyAttachmentRequest request) {
        ExpenseAttachment attachment = attachmentRepository.findById(attachmentId)
                .orElseThrow(() -> new BusinessException("附件不存在"));
        
        attachment.setVerifiedAmount(request.getVerifiedAmount());
        attachment.setStatus(AttachmentStatus.VERIFIED);
        attachment.setVerifiedAt(LocalDateTime.now());
        
        return attachmentRepository.save(attachment);
    }
    
    public List<ExpenseAttachment> getAttachmentsByReport(Long reportId) {
        return attachmentRepository.findByReportIdOrderById(reportId);
    }
    
    public List<ExpenseAttachment> getAttachmentsBySegment(Long segmentId) {
        return attachmentRepository.findBySegmentId(segmentId);
    }
    
    private String calculateFileHash(MultipartFile file) {
        try {
            byte[] bytes = file.getBytes();
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] digest = md.digest(bytes);
            StringBuilder sb = new StringBuilder();
            for (byte b : digest) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (IOException | NoSuchAlgorithmException e) {
            return null;
        }
    }
    
    private BigDecimal simulateOcrRecognition(String fileName) {
        if (fileName == null || fileName.isBlank()) {
            return BigDecimal.ZERO;
        }
        
        int baseAmount = 100 + random.nextInt(1000);
        
        if (fileName.toLowerCase().contains("flight") || fileName.toLowerCase().contains("机票")) {
            baseAmount = 500 + random.nextInt(3000);
        } else if (fileName.toLowerCase().contains("hotel") || fileName.toLowerCase().contains("住宿")) {
            baseAmount = 200 + random.nextInt(1000);
        } else if (fileName.toLowerCase().contains("train") || fileName.toLowerCase().contains("火车")) {
            baseAmount = 100 + random.nextInt(800);
        } else if (fileName.toLowerCase().contains("taxi") || fileName.toLowerCase().contains("打车")) {
            baseAmount = 20 + random.nextInt(200);
        } else if (fileName.toLowerCase().contains("meal") || fileName.toLowerCase().contains("餐饮")) {
            baseAmount = 50 + random.nextInt(500);
        }
        
        return BigDecimal.valueOf(baseAmount).setScale(2, java.math.RoundingMode.HALF_UP);
    }
}
