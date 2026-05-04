package com.zq.baoxiao.web.controller;

import com.zq.baoxiao.common.dto.*;
import com.zq.baoxiao.common.entity.ExpenseReport;
import com.zq.baoxiao.common.enums.ExpenseStatus;
import com.zq.baoxiao.service.service.ExpenseReportService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/expense")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class ExpenseReportController {
    
    private final ExpenseReportService reportService;
    
    @PostMapping("/reports")
    public ResponseEntity<Map<String, Object>> createReport(@Valid @RequestBody CreateReportRequest request) {
        ExpenseReport report = reportService.createReport(request);
        return successResponse(report);
    }
    
    @PutMapping("/reports/{id}")
    public ResponseEntity<Map<String, Object>> updateReport(
            @PathVariable Long id, 
            @Valid @RequestBody UpdateReportRequest request) {
        ExpenseReport report = reportService.updateReport(id, request);
        return successResponse(report);
    }
    
    @PostMapping("/reports/{id}/submit")
    public ResponseEntity<Map<String, Object>> submitReport(@PathVariable Long id) {
        ExpenseReport report = reportService.submitReport(id);
        return successResponse(report);
    }
    
    @PutMapping("/reports/{id}/approve")
    public ResponseEntity<Map<String, Object>> approveReport(
            @PathVariable Long id, 
            @Valid @RequestBody ApprovalRequest request) {
        ExpenseReport report = reportService.approveReport(id, request);
        return successResponse(report);
    }
    
    @PutMapping("/reports/{id}/reject")
    public ResponseEntity<Map<String, Object>> rejectReport(
            @PathVariable Long id, 
            @Valid @RequestBody ApprovalRequest request) {
        ExpenseReport report = reportService.rejectReport(id, request);
        return successResponse(report);
    }
    
    @PutMapping("/reports/{id}/return")
    public ResponseEntity<Map<String, Object>> returnReport(
            @PathVariable Long id, 
            @Valid @RequestBody ApprovalRequest request) {
        ExpenseReport report = reportService.returnReport(id, request);
        return successResponse(report);
    }
    
    @PostMapping("/reports/batch-approve")
    public ResponseEntity<Map<String, Object>> batchApprove(
            @RequestBody Map<String, Object> request) {
        @SuppressWarnings("unchecked")
        List<Long> reportIds = (List<Long>) request.get("reportIds");
        Long approverId = ((Number) request.get("approverId")).longValue();
        
        reportService.batchApprove(reportIds, approverId);
        
        Map<String, Object> result = new HashMap<>();
        result.put("success", true);
        result.put("message", "批量审核通过");
        return ResponseEntity.ok(result);
    }
    
    @GetMapping("/reports/mine")
    public ResponseEntity<Map<String, Object>> getMyReports(
            @RequestParam(required = false) Long applicantId,
            Pageable pageable) {
        if (applicantId == null) {
            applicantId = 1L;
        }
        Page<ExpenseReport> reports = reportService.getMyReports(applicantId, pageable);
        return successResponse(reports);
    }
    
    @GetMapping("/reports/mine/status/{status}")
    public ResponseEntity<Map<String, Object>> getMyReportsByStatus(
            @RequestParam(required = false) Long applicantId,
            @PathVariable ExpenseStatus status) {
        if (applicantId == null) {
            applicantId = 1L;
        }
        List<ExpenseReport> reports = reportService.getMyReportsByStatus(applicantId, status);
        return successResponse(reports);
    }
    
    @GetMapping("/reports/pending")
    public ResponseEntity<Map<String, Object>> getPendingReviews(Pageable pageable) {
        Page<ExpenseReport> reports = reportService.getPendingReviews(pageable);
        return successResponse(reports);
    }
    
    @GetMapping("/reports/{id}/detail")
    public ResponseEntity<Map<String, Object>> getReportDetail(@PathVariable Long id) {
        ExpenseReportService.ExpenseReviewResult detail = reportService.getReportDetail(id);
        return successResponse(detail);
    }
    
    private ResponseEntity<Map<String, Object>> successResponse(Object data) {
        Map<String, Object> body = new HashMap<>();
        body.put("success", true);
        body.put("data", data);
        return ResponseEntity.ok(body);
    }
}
