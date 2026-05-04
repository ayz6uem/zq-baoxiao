package com.zq.baoxiao.web.controller;

import com.zq.baoxiao.common.dto.VerifyAttachmentRequest;
import com.zq.baoxiao.common.entity.ExpenseAttachment;
import com.zq.baoxiao.common.enums.FileType;
import com.zq.baoxiao.service.service.AttachmentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/expense")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class AttachmentController {
    
    private final AttachmentService attachmentService;
    
    @PostMapping("/reports/{reportId}/attachments")
    public ResponseEntity<Map<String, Object>> uploadAttachment(
            @PathVariable Long reportId,
            @RequestParam(required = false) Long segmentId,
            @RequestParam(required = false) FileType fileType,
            @RequestParam("file") MultipartFile file) {
        
        if (fileType == null) {
            fileType = FileType.OTHER;
        }
        
        ExpenseAttachment attachment = attachmentService.uploadAttachment(reportId, segmentId, file, fileType);
        return successResponse(attachment);
    }
    
    @PostMapping("/attachments/{id}/ocr")
    public ResponseEntity<Map<String, Object>> performOcr(@PathVariable Long id) {
        ExpenseAttachment attachment = attachmentService.performOcr(id);
        return successResponse(attachment);
    }
    
    @PutMapping("/attachments/{id}/verify")
    public ResponseEntity<Map<String, Object>> verifyAttachment(
            @PathVariable Long id,
            @Valid @RequestBody VerifyAttachmentRequest request) {
        ExpenseAttachment attachment = attachmentService.verifyAttachment(id, request);
        return successResponse(attachment);
    }
    
    @GetMapping("/reports/{reportId}/attachments")
    public ResponseEntity<Map<String, Object>> getAttachmentsByReport(@PathVariable Long reportId) {
        List<ExpenseAttachment> attachments = attachmentService.getAttachmentsByReport(reportId);
        return successResponse(attachments);
    }
    
    private ResponseEntity<Map<String, Object>> successResponse(Object data) {
        Map<String, Object> body = new HashMap<>();
        body.put("success", true);
        body.put("data", data);
        return ResponseEntity.ok(body);
    }
}
