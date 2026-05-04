package com.zq.baoxiao.service.service;

import com.zq.baoxiao.common.dto.PaymentRequest;
import com.zq.baoxiao.common.entity.ExpenseReport;
import com.zq.baoxiao.common.entity.PaymentRecord;
import com.zq.baoxiao.common.enums.ExpenseStatus;
import com.zq.baoxiao.common.enums.PaymentMethod;
import com.zq.baoxiao.common.enums.PaymentStatus;
import com.zq.baoxiao.common.exception.BusinessException;
import com.zq.baoxiao.service.repository.ExpenseReportRepository;
import com.zq.baoxiao.service.repository.PaymentRecordRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class PaymentService {
    
    private final PaymentRecordRepository paymentRepository;
    private final ExpenseReportRepository reportRepository;
    
    @Transactional
    public PaymentRecord initiatePayment(Long reportId, PaymentRequest request) {
        ExpenseReport report = reportRepository.findById(reportId)
                .orElseThrow(() -> new BusinessException("报销单不存在"));
        
        if (report.getStatus() != ExpenseStatus.APPROVED) {
            throw new BusinessException("只能对已通过的报销单发起打款");
        }
        
        PaymentRecord payment = PaymentRecord.builder()
                .reportId(reportId)
                .amount(request.getAmount())
                .paymentMethod(request.getPaymentMethod() != null ? request.getPaymentMethod() : PaymentMethod.BANK_TRANSFER)
                .accountInfo(request.getAccountInfo())
                .status(PaymentStatus.PENDING)
                .build();
        
        return paymentRepository.save(payment);
    }
    
    @Transactional
    public PaymentRecord markAsPaid(Long reportId) {
        ExpenseReport report = reportRepository.findById(reportId)
                .orElseThrow(() -> new BusinessException("报销单不存在"));
        
        PaymentRecord payment = paymentRepository.findByReportId(reportId)
                .orElseThrow(() -> new BusinessException("打款记录不存在"));
        
        if (payment.getStatus() == PaymentStatus.PAID) {
            throw new BusinessException("该报销单已打款");
        }
        
        payment.setStatus(PaymentStatus.PAID);
        payment.setPaidAt(LocalDateTime.now());
        
        report.setStatus(ExpenseStatus.REIMBURSED);
        reportRepository.save(report);
        
        return paymentRepository.save(payment);
    }
    
    public PaymentRecord getPaymentRecord(Long reportId) {
        return paymentRepository.findByReportId(reportId)
                .orElse(null);
    }
}
