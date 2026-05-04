package com.zq.baoxiao.service.service;

import com.zq.baoxiao.common.entity.ExpenseReport;
import com.zq.baoxiao.common.entity.ReimbursementPolicy;
import com.zq.baoxiao.common.entity.TripSegment;
import com.zq.baoxiao.common.enums.EmployeeLevel;
import com.zq.baoxiao.common.exception.BusinessException;
import com.zq.baoxiao.common.util.AmountUtils;
import com.zq.baoxiao.service.repository.ExpenseAttachmentRepository;
import com.zq.baoxiao.service.repository.ReimbursementPolicyRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ValidationService {
    
    private final ReimbursementPolicyRepository policyRepository;
    private final ExpenseAttachmentRepository attachmentRepository;
    
    public void validateReportForSubmit(ExpenseReport report, List<TripSegment> segments, EmployeeLevel employeeLevel) {
        if (report.getTitle() == null || report.getTitle().isBlank()) {
            throw new BusinessException("标题不能为空");
        }
        if (segments == null || segments.isEmpty()) {
            throw new BusinessException("至少需要添加一段行程");
        }
        
        for (TripSegment segment : segments) {
            validateSegment(segment, employeeLevel);
        }
        
        validateAttachmentRequirements(report.getId());
    }
    
    private void validateSegment(TripSegment segment, EmployeeLevel employeeLevel) {
        if (segment.getDepartureCity() == null || segment.getDepartureCity().isBlank()) {
            throw new BusinessException("出发城市不能为空");
        }
        if (segment.getArrivalCity() == null || segment.getArrivalCity().isBlank()) {
            throw new BusinessException("到达城市不能为空");
        }
        if (segment.getDepartureDate() == null) {
            throw new BusinessException("出发日期不能为空");
        }
        if (segment.getTransportType() == null) {
            throw new BusinessException("交通类型不能为空");
        }
        
        if (AmountUtils.isGreaterThan(segment.getSegmentTotal(), BigDecimal.ZERO)) {
            checkPolicyCompliance(segment, employeeLevel);
        }
    }
    
    private void checkPolicyCompliance(TripSegment segment, EmployeeLevel employeeLevel) {
        LocalDate effectiveDate = segment.getDepartureDate() != null ? segment.getDepartureDate() : LocalDate.now();
        
        ReimbursementPolicy policy = policyRepository.findLatestPolicy(employeeLevel, segment.getTransportType(), effectiveDate)
                .orElse(null);
        
        if (policy == null) {
            return;
        }
        
        if (AmountUtils.isGreaterThan(segment.getTransportAmount(), policy.getMaxTransportAmount())) {
            throw new BusinessException(String.format("交通费用超标，上限为：%s", policy.getMaxTransportAmount()));
        }
        
        long days = calculateDays(segment.getDepartureDate(), segment.getReturnDate());
        
        BigDecimal maxAccommodation = policy.getMaxDailyAccommodation().multiply(BigDecimal.valueOf(days));
        if (AmountUtils.isGreaterThan(segment.getAccommodationAmount(), maxAccommodation)) {
            throw new BusinessException(String.format("住宿费用超标，上限为：%s", maxAccommodation));
        }
        
        BigDecimal maxMeal = policy.getMaxDailyMeal().multiply(BigDecimal.valueOf(days));
        if (AmountUtils.isGreaterThan(segment.getMealAmount(), maxMeal)) {
            throw new BusinessException(String.format("餐饮费用超标，上限为：%s", maxMeal));
        }
    }
    
    private void validateAttachmentRequirements(Long reportId) {
        List<com.zq.baoxiao.common.entity.ExpenseAttachment> attachments = attachmentRepository.findByReportIdOrderById(reportId);
        
        if (attachments.isEmpty()) {
            throw new BusinessException("请上传至少一张票据");
        }
        
        BigDecimal totalVerified = attachmentRepository.sumVerifiedAmountByReportId(reportId);
        
        BigDecimal totalAmount = BigDecimal.ZERO;
        
        double requiredRatio = 0.8;
        BigDecimal requiredAmount = totalAmount.multiply(BigDecimal.valueOf(requiredRatio));
        
        if (AmountUtils.isLessThan(totalVerified, requiredAmount)) {
            throw new BusinessException(String.format("票据金额需达到报销总金额的 80%%，当前票据金额：%s，需至少：%s", totalVerified, requiredAmount));
        }
    }
    
    public void validateStatusTransition(ExpenseReport report, com.zq.baoxiao.common.enums.ExpenseStatus targetStatus) {
        com.zq.baoxiao.common.enums.ExpenseStatus currentStatus = report.getStatus();
        
        switch (currentStatus) {
            case DRAFT:
                if (targetStatus != com.zq.baoxiao.common.enums.ExpenseStatus.SUBMITTED && targetStatus != com.zq.baoxiao.common.enums.ExpenseStatus.DRAFT) {
                    throw new BusinessException("草稿状态只能提交");
                }
                break;
            case SUBMITTED:
                if (targetStatus != com.zq.baoxiao.common.enums.ExpenseStatus.UNDER_REVIEW) {
                    throw new BusinessException("已提交状态只能进入审核中");
                }
                break;
            case UNDER_REVIEW:
                if (targetStatus != com.zq.baoxiao.common.enums.ExpenseStatus.APPROVED 
                        && targetStatus != com.zq.baoxiao.common.enums.ExpenseStatus.REJECTED
                        && targetStatus != com.zq.baoxiao.common.enums.ExpenseStatus.DRAFT) {
                    throw new BusinessException("审核中状态只能通过、驳回或退回修改");
                }
                break;
            case APPROVED:
                if (targetStatus != com.zq.baoxiao.common.enums.ExpenseStatus.REIMBURSED) {
                    throw new BusinessException("已通过状态只能进入已打款");
                }
                break;
            default:
                throw new BusinessException("当前状态不可修改");
        }
    }
    
    private long calculateDays(LocalDate start, LocalDate end) {
        if (start == null || end == null) {
            return 1;
        }
        long days = java.time.temporal.ChronoUnit.DAYS.between(start, end);
        return Math.max(1, days + 1);
    }
}
