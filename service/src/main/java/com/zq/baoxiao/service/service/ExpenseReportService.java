package com.zq.baoxiao.service.service;

import com.zq.baoxiao.common.dto.*;
import com.zq.baoxiao.common.entity.*;
import com.zq.baoxiao.common.enums.*;
import com.zq.baoxiao.common.exception.BusinessException;
import com.zq.baoxiao.common.util.AmountUtils;
import com.zq.baoxiao.service.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class ExpenseReportService {
    
    private final ExpenseReportRepository reportRepository;
    private final TripSegmentRepository segmentRepository;
    private final ExpenseAttachmentRepository attachmentRepository;
    private final ApprovalRecordRepository approvalRepository;
    private final PaymentRecordRepository paymentRepository;
    private final ValidationService validationService;
    
    @Transactional
    public ExpenseReport createReport(CreateReportRequest request) {
        ExpenseReport report = ExpenseReport.builder()
                .title(request.getTitle())
                .applicantId(request.getApplicantId())
                .departmentId(request.getDepartmentId())
                .tripPurpose(request.getTripPurpose())
                .status(ExpenseStatus.DRAFT)
                .totalAmount(BigDecimal.ZERO)
                .currency("CNY")
                .build();
        
        report = reportRepository.save(report);
        
        if (request.getSegments() != null && !request.getSegments().isEmpty()) {
            List<TripSegment> segments = saveSegments(report.getId(), request.getSegments());
            updateReportTotalAmount(report, segments);
        }
        
        return report;
    }
    
    @Transactional
    public ExpenseReport updateReport(Long reportId, UpdateReportRequest request) {
        ExpenseReport report = reportRepository.findById(reportId)
                .orElseThrow(() -> new BusinessException("报销单不存在"));
        
        if (report.getStatus() != ExpenseStatus.DRAFT) {
            throw new BusinessException("只能修改草稿状态的报销单");
        }
        
        report.setTitle(request.getTitle());
        report.setTripPurpose(request.getTripPurpose());
        
        if (request.getSegments() != null) {
            segmentRepository.deleteByReportId(reportId);
            List<TripSegment> segments = saveSegments(reportId, request.getSegments());
            updateReportTotalAmount(report, segments);
        }
        
        return reportRepository.save(report);
    }
    
    @Transactional
    public ExpenseReport submitReport(Long reportId) {
        ExpenseReport report = reportRepository.findById(reportId)
                .orElseThrow(() -> new BusinessException("报销单不存在"));
        
        if (report.getStatus() != ExpenseStatus.DRAFT) {
            throw new BusinessException("只能提交草稿状态的报销单");
        }
        
        List<TripSegment> segments = segmentRepository.findByReportIdOrderById(reportId);
        
        EmployeeLevel employeeLevel = getApplicantLevel(report.getApplicantId());
        validationService.validateReportForSubmit(report, segments, employeeLevel);
        
        checkDuplicateAttachments(reportId);
        
        report.setStatus(ExpenseStatus.SUBMITTED);
        report.setSubmittedAt(LocalDateTime.now());
        
        return reportRepository.save(report);
    }
    
    @Transactional
    public ExpenseReviewResult startReview(Long reportId) {
        ExpenseReport report = reportRepository.findById(reportId)
                .orElseThrow(() -> new BusinessException("报销单不存在"));
        
        if (report.getStatus() != ExpenseStatus.SUBMITTED) {
            throw new BusinessException("报销单状态错误");
        }
        
        report.setStatus(ExpenseStatus.UNDER_REVIEW);
        report = reportRepository.save(report);
        
        return getReportDetail(reportId);
    }
    
    @Transactional
    public ExpenseReport approveReport(Long reportId, ApprovalRequest request) {
        ExpenseReport report = reportRepository.findById(reportId)
                .orElseThrow(() -> new BusinessException("报销单不存在"));
        
        validationService.validateStatusTransition(report, ExpenseStatus.APPROVED);
        
        ApprovalRecord approval = ApprovalRecord.builder()
                .reportId(reportId)
                .approverId(request.getApproverId())
                .action(ApprovalAction.APPROVE)
                .comment(request.getComment())
                .build();
        approvalRepository.save(approval);
        
        report.setStatus(ExpenseStatus.APPROVED);
        return reportRepository.save(report);
    }
    
    @Transactional
    public ExpenseReport rejectReport(Long reportId, ApprovalRequest request) {
        ExpenseReport report = reportRepository.findById(reportId)
                .orElseThrow(() -> new BusinessException("报销单不存在"));
        
        validationService.validateStatusTransition(report, ExpenseStatus.REJECTED);
        
        ApprovalRecord approval = ApprovalRecord.builder()
                .reportId(reportId)
                .approverId(request.getApproverId())
                .action(ApprovalAction.REJECT)
                .comment(request.getComment())
                .build();
        approvalRepository.save(approval);
        
        report.setStatus(ExpenseStatus.REJECTED);
        return reportRepository.save(report);
    }
    
    @Transactional
    public ExpenseReport returnReport(Long reportId, ApprovalRequest request) {
        ExpenseReport report = reportRepository.findById(reportId)
                .orElseThrow(() -> new BusinessException("报销单不存在"));
        
        validationService.validateStatusTransition(report, ExpenseStatus.DRAFT);
        
        ApprovalRecord approval = ApprovalRecord.builder()
                .reportId(reportId)
                .approverId(request.getApproverId())
                .action(ApprovalAction.RETURN)
                .comment(request.getComment())
                .build();
        approvalRepository.save(approval);
        
        report.setStatus(ExpenseStatus.DRAFT);
        return reportRepository.save(report);
    }
    
    @Transactional
    public void batchApprove(List<Long> reportIds, Long approverId) {
        for (Long reportId : reportIds) {
            ApprovalRequest request = ApprovalRequest.builder()
                    .approverId(approverId)
                    .comment("批量审核通过")
                    .build();
            approveReport(reportId, request);
        }
    }
    
    public List<ExpenseReport> getMyReports(Long applicantId) {
        return reportRepository.findByApplicantIdOrderByCreatedAtDesc(applicantId);
    }
    
    public Page<ExpenseReport> getMyReports(Long applicantId, Pageable pageable) {
        return reportRepository.findByApplicantIdOrderByCreatedAtDesc(applicantId, pageable);
    }
    
    public List<ExpenseReport> getMyReportsByStatus(Long applicantId, ExpenseStatus status) {
        return reportRepository.findByApplicantIdAndStatusOrderByCreatedAtDesc(applicantId, status);
    }
    
    public Page<ExpenseReport> getPendingReviews(Pageable pageable) {
        List<ExpenseStatus> pendingStatuses = List.of(ExpenseStatus.SUBMITTED, ExpenseStatus.UNDER_REVIEW);
        return reportRepository.findPendingForReview(pendingStatuses, pageable);
    }
    
    public ExpenseReviewResult getReportDetail(Long reportId) {
        ExpenseReport report = reportRepository.findById(reportId)
                .orElseThrow(() -> new BusinessException("报销单不存在"));
        
        List<TripSegment> segments = segmentRepository.findByReportIdOrderById(reportId);
        List<ExpenseAttachment> attachments = attachmentRepository.findByReportIdOrderById(reportId);
        List<ApprovalRecord> approvals = approvalRepository.findByReportIdOrderByActedAtAsc(reportId);
        Optional<PaymentRecord> payment = paymentRepository.findByReportId(reportId);
        
        return ExpenseReviewResult.builder()
                .report(report)
                .segments(segments)
                .attachments(attachments)
                .approvalRecords(approvals)
                .paymentRecord(payment.orElse(null))
                .build();
    }
    
    private List<TripSegment> saveSegments(Long reportId, List<TripSegmentRequest> segmentRequests) {
        List<TripSegment> segments = new ArrayList<>();
        for (TripSegmentRequest request : segmentRequests) {
            TripSegment segment = TripSegment.builder()
                    .reportId(reportId)
                    .departureCity(request.getDepartureCity())
                    .arrivalCity(request.getArrivalCity())
                    .departureDate(request.getDepartureDate())
                    .returnDate(request.getReturnDate())
                    .transportType(request.getTransportType())
                    .transportAmount(AmountUtils.nullToZero(request.getTransportAmount()))
                    .accommodationAmount(AmountUtils.nullToZero(request.getAccommodationAmount()))
                    .mealAmount(AmountUtils.nullToZero(request.getMealAmount()))
                    .otherAmount(AmountUtils.nullToZero(request.getOtherAmount()))
                    .remark(request.getRemark())
                    .build();
            segments.add(segmentRepository.save(segment));
        }
        return segments;
    }
    
    private void updateReportTotalAmount(ExpenseReport report, List<TripSegment> segments) {
        BigDecimal total = BigDecimal.ZERO;
        for (TripSegment segment : segments) {
            total = AmountUtils.add(total, segment.getSegmentTotal());
        }
        report.setTotalAmount(total);
    }
    
    private void checkDuplicateAttachments(Long reportId) {
        List<ExpenseAttachment> attachments = attachmentRepository.findByReportIdOrderById(reportId);
        for (ExpenseAttachment attachment : attachments) {
            if (attachment.getFileHash() != null) {
                boolean exists = attachmentRepository.existsByFileHashExcludingReport(attachment.getFileHash(), reportId);
                if (exists) {
                    throw new BusinessException(String.format("票据 %s 已在其他报销单中使用", attachment.getFileName()));
                }
            }
        }
    }
    
    private EmployeeLevel getApplicantLevel(Long applicantId) {
        return EmployeeLevel.STAFF;
    }
    
    @Data
    @lombok.Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ExpenseReviewResult {
        private ExpenseReport report;
        private List<TripSegment> segments;
        private List<ExpenseAttachment> attachments;
        private List<ApprovalRecord> approvalRecords;
        private PaymentRecord paymentRecord;
    }
}
