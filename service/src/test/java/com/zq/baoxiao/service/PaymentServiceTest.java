package com.zq.baoxiao.service;

import com.zq.baoxiao.common.dto.PaymentRequest;
import com.zq.baoxiao.common.entity.ExpenseReport;
import com.zq.baoxiao.common.entity.PaymentRecord;
import com.zq.baoxiao.common.enums.ExpenseStatus;
import com.zq.baoxiao.common.enums.PaymentMethod;
import com.zq.baoxiao.common.enums.PaymentStatus;
import com.zq.baoxiao.common.exception.BusinessException;
import com.zq.baoxiao.service.repository.ExpenseReportRepository;
import com.zq.baoxiao.service.repository.PaymentRecordRepository;
import com.zq.baoxiao.service.service.PaymentService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("PaymentService 单元测试")
class PaymentServiceTest {

    @Mock
    private PaymentRecordRepository paymentRepository;

    @Mock
    private ExpenseReportRepository reportRepository;

    @InjectMocks
    private PaymentService paymentService;

    private ExpenseReport approvedReport;
    private ExpenseReport draftReport;
    private ExpenseReport reimbursedReport;
    private PaymentRecord pendingPayment;
    private PaymentRecord paidPayment;

    @BeforeEach
    void setUp() {
        approvedReport = ExpenseReport.builder()
                .id(1L)
                .title("已通过报销单")
                .status(ExpenseStatus.APPROVED)
                .totalAmount(new BigDecimal("1500.00"))
                .build();

        draftReport = ExpenseReport.builder()
                .id(2L)
                .title("草稿报销单")
                .status(ExpenseStatus.DRAFT)
                .totalAmount(new BigDecimal("500.00"))
                .build();

        reimbursedReport = ExpenseReport.builder()
                .id(3L)
                .title("已打款报销单")
                .status(ExpenseStatus.REIMBURSED)
                .totalAmount(new BigDecimal("2000.00"))
                .build();

        pendingPayment = PaymentRecord.builder()
                .id(1L)
                .reportId(1L)
                .amount(new BigDecimal("1500.00"))
                .paymentMethod(PaymentMethod.BANK_TRANSFER)
                .accountInfo("{\"bank\":\"ICBC\",\"account\":\"6222021234567890\"}")
                .status(PaymentStatus.PENDING)
                .build();

        paidPayment = PaymentRecord.builder()
                .id(2L)
                .reportId(3L)
                .amount(new BigDecimal("2000.00"))
                .paymentMethod(PaymentMethod.BANK_TRANSFER)
                .accountInfo("{\"bank\":\"ABC\",\"account\":\"6228481234567890\"}")
                .status(PaymentStatus.PAID)
                .paidAt(LocalDateTime.now())
                .build();
    }

    @Test
    @DisplayName("测试发起打款：已通过状态可打款")
    void testInitiatePayment_ApprovedStatus_ShouldSucceed() {
        PaymentRequest request = PaymentRequest.builder()
                .amount(new BigDecimal("1500.00"))
                .paymentMethod(PaymentMethod.BANK_TRANSFER)
                .accountInfo("{\"bank\":\"ICBC\",\"account\":\"6222021234567890\"}")
                .build();

        when(reportRepository.findById(1L)).thenReturn(Optional.of(approvedReport));
        when(paymentRepository.save(any(PaymentRecord.class))).thenReturn(pendingPayment);

        PaymentRecord result = paymentService.initiatePayment(1L, request);

        assertNotNull(result);
        assertEquals(PaymentStatus.PENDING, result.getStatus());
        assertEquals(new BigDecimal("1500.00"), result.getAmount());
    }

    @Test
    @DisplayName("测试发起打款：草稿状态不可打款")
    void testInitiatePayment_DraftStatus_ShouldThrow() {
        PaymentRequest request = PaymentRequest.builder()
                .amount(new BigDecimal("500.00"))
                .build();

        when(reportRepository.findById(2L)).thenReturn(Optional.of(draftReport));

        BusinessException exception = assertThrows(BusinessException.class, () ->
            paymentService.initiatePayment(2L, request)
        );
        assertEquals("只能对已通过的报销单发起打款", exception.getMessage());
    }

    @Test
    @DisplayName("测试发起打款：报销单不存在")
    void testInitiatePayment_ReportNotFound_ShouldThrow() {
        PaymentRequest request = PaymentRequest.builder()
                .amount(new BigDecimal("1000.00"))
                .build();

        when(reportRepository.findById(999L)).thenReturn(Optional.empty());

        BusinessException exception = assertThrows(BusinessException.class, () ->
            paymentService.initiatePayment(999L, request)
        );
        assertEquals("报销单不存在", exception.getMessage());
    }

    @Test
    @DisplayName("测试标记已打款：待打款状态可标记")
    void testMarkAsPaid_PendingStatus_ShouldSucceed() {
        when(reportRepository.findById(1L)).thenReturn(Optional.of(approvedReport));
        when(paymentRepository.findByReportId(1L)).thenReturn(Optional.of(pendingPayment));
        when(paymentRepository.save(any(PaymentRecord.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(reportRepository.save(any(ExpenseReport.class))).thenAnswer(invocation -> invocation.getArgument(0));

        PaymentRecord result = paymentService.markAsPaid(1L);

        assertEquals(PaymentStatus.PAID, result.getStatus());
        assertNotNull(result.getPaidAt());
        verify(reportRepository).save(any(ExpenseReport.class));
    }

    @Test
    @DisplayName("测试标记已打款：已打款状态不可重复标记")
    void testMarkAsPaid_AlreadyPaid_ShouldThrow() {
        when(reportRepository.findById(3L)).thenReturn(Optional.of(reimbursedReport));
        when(paymentRepository.findByReportId(3L)).thenReturn(Optional.of(paidPayment));

        BusinessException exception = assertThrows(BusinessException.class, () ->
            paymentService.markAsPaid(3L)
        );
        assertEquals("该报销单已打款", exception.getMessage());
    }

    @Test
    @DisplayName("测试标记已打款：打款记录不存在")
    void testMarkAsPaid_PaymentNotFound_ShouldThrow() {
        when(reportRepository.findById(1L)).thenReturn(Optional.of(approvedReport));
        when(paymentRepository.findByReportId(1L)).thenReturn(Optional.empty());

        BusinessException exception = assertThrows(BusinessException.class, () ->
            paymentService.markAsPaid(1L)
        );
        assertEquals("打款记录不存在", exception.getMessage());
    }

    @Test
    @DisplayName("测试获取打款记录：存在时返回记录")
    void testGetPaymentRecord_Exists_ShouldReturnRecord() {
        when(paymentRepository.findByReportId(1L)).thenReturn(Optional.of(pendingPayment));

        PaymentRecord result = paymentService.getPaymentRecord(1L);

        assertNotNull(result);
        assertEquals(1L, result.getReportId());
    }

    @Test
    @DisplayName("测试获取打款记录：不存在时返回 null")
    void testGetPaymentRecord_NotExists_ShouldReturnNull() {
        when(paymentRepository.findByReportId(999L)).thenReturn(Optional.empty());

        PaymentRecord result = paymentService.getPaymentRecord(999L);

        assertNull(result);
    }

    @Test
    @DisplayName("测试打款状态更新：从 PENDING 到 PAID")
    void testMarkAsPaid_StatusTransition_ShouldChangeToPaid() {
        PaymentRecord pending = PaymentRecord.builder()
                .id(1L)
                .reportId(1L)
                .amount(new BigDecimal("1000.00"))
                .status(PaymentStatus.PENDING)
                .build();

        when(reportRepository.findById(1L)).thenReturn(Optional.of(approvedReport));
        when(paymentRepository.findByReportId(1L)).thenReturn(Optional.of(pending));
        when(paymentRepository.save(any(PaymentRecord.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(reportRepository.save(any(ExpenseReport.class))).thenAnswer(invocation -> invocation.getArgument(0));

        PaymentRecord result = paymentService.markAsPaid(1L);

        assertEquals(PaymentStatus.PAID, result.getStatus());
        assertNotNull(result.getPaidAt());
    }

    @Test
    @DisplayName("测试报销单状态更新：打款后变为已打款")
    void testMarkAsPaid_ReportStatus_ShouldChangeToReimbursed() {
        PaymentRecord pending = PaymentRecord.builder()
                .id(1L)
                .reportId(1L)
                .amount(new BigDecimal("1000.00"))
                .status(PaymentStatus.PENDING)
                .build();

        when(reportRepository.findById(1L)).thenReturn(Optional.of(approvedReport));
        when(paymentRepository.findByReportId(1L)).thenReturn(Optional.of(pending));
        when(paymentRepository.save(any(PaymentRecord.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(reportRepository.save(any(ExpenseReport.class))).thenAnswer(invocation -> {
            ExpenseReport report = invocation.getArgument(0);
            assertEquals(ExpenseStatus.REIMBURSED, report.getStatus());
            return report;
        });

        paymentService.markAsPaid(1L);

        verify(reportRepository).save(argThat(report -> 
            report.getStatus() == ExpenseStatus.REIMBURSED
        ));
    }

    @Test
    @DisplayName("测试发起打款：默认付款方式为银行转账")
    void testInitiatePayment_DefaultPaymentMethod_ShouldBeBankTransfer() {
        PaymentRequest request = PaymentRequest.builder()
                .amount(new BigDecimal("1500.00"))
                .accountInfo("{\"bank\":\"ICBC\",\"account\":\"6222021234567890\"}")
                .build();

        when(reportRepository.findById(1L)).thenReturn(Optional.of(approvedReport));
        when(paymentRepository.save(any(PaymentRecord.class))).thenAnswer(invocation -> invocation.getArgument(0));

        PaymentRecord result = paymentService.initiatePayment(1L, request);

        assertEquals(PaymentMethod.BANK_TRANSFER, result.getPaymentMethod());
    }

    @Test
    @DisplayName("测试打款状态流转完整流程")
    void testPaymentFlow_Complete_ShouldTransitionCorrectly() {
        PaymentRequest request = PaymentRequest.builder()
                .amount(new BigDecimal("1500.00"))
                .paymentMethod(PaymentMethod.BANK_TRANSFER)
                .accountInfo("{\"bank\":\"ICBC\",\"account\":\"6222021234567890\"}")
                .build();

        PaymentRecord pending = PaymentRecord.builder()
                .id(1L)
                .reportId(1L)
                .amount(new BigDecimal("1500.00"))
                .paymentMethod(PaymentMethod.BANK_TRANSFER)
                .status(PaymentStatus.PENDING)
                .build();

        when(reportRepository.findById(1L)).thenReturn(Optional.of(approvedReport));
        when(paymentRepository.save(any(PaymentRecord.class))).thenReturn(pending);

        PaymentRecord initiated = paymentService.initiatePayment(1L, request);
        assertEquals(PaymentStatus.PENDING, initiated.getStatus());

        when(paymentRepository.findByReportId(1L)).thenReturn(Optional.of(pending));
        when(paymentRepository.save(any(PaymentRecord.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(reportRepository.save(any(ExpenseReport.class))).thenAnswer(invocation -> invocation.getArgument(0));

        PaymentRecord paid = paymentService.markAsPaid(1L);
        assertEquals(PaymentStatus.PAID, paid.getStatus());
        assertNotNull(paid.getPaidAt());
    }
}
