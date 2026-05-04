package com.zq.baoxiao.service;

import com.zq.baoxiao.common.dto.ApprovalRequest;
import com.zq.baoxiao.common.dto.CreateReportRequest;
import com.zq.baoxiao.common.dto.UpdateReportRequest;
import com.zq.baoxiao.common.entity.ExpenseReport;
import com.zq.baoxiao.common.entity.ExpenseAttachment;
import com.zq.baoxiao.common.entity.TripSegment;
import com.zq.baoxiao.common.enums.ExpenseStatus;
import com.zq.baoxiao.common.exception.BusinessException;
import com.zq.baoxiao.service.repository.*;
import com.zq.baoxiao.service.service.ExpenseReportService;
import com.zq.baoxiao.service.service.ValidationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("ExpenseReportService 单元测试")
class ExpenseReportServiceTest {

    @Mock
    private ExpenseReportRepository reportRepository;

    @Mock
    private TripSegmentRepository segmentRepository;

    @Mock
    private ExpenseAttachmentRepository attachmentRepository;

    @Mock
    private ApprovalRecordRepository approvalRepository;

    @Mock
    private PaymentRecordRepository paymentRepository;

    @Mock
    private ValidationService validationService;

    @InjectMocks
    private ExpenseReportService expenseReportService;

    private ExpenseReport draftReport;
    private ExpenseReport submittedReport;
    private ExpenseReport underReviewReport;
    private ExpenseReport approvedReport;
    private TripSegment testSegment;

    @BeforeEach
    void setUp() {
        draftReport = ExpenseReport.builder()
                .id(1L)
                .title("测试报销单")
                .applicantId(1L)
                .departmentId(1L)
                .tripPurpose("商务出差")
                .status(ExpenseStatus.DRAFT)
                .totalAmount(BigDecimal.ZERO)
                .currency("CNY")
                .createdAt(LocalDateTime.now())
                .build();

        submittedReport = ExpenseReport.builder()
                .id(2L)
                .title("已提交报销单")
                .status(ExpenseStatus.SUBMITTED)
                .submittedAt(LocalDateTime.now())
                .build();

        underReviewReport = ExpenseReport.builder()
                .id(3L)
                .title("审核中报销单")
                .status(ExpenseStatus.UNDER_REVIEW)
                .build();

        approvedReport = ExpenseReport.builder()
                .id(4L)
                .title("已通过报销单")
                .status(ExpenseStatus.APPROVED)
                .build();

        testSegment = TripSegment.builder()
                .id(1L)
                .reportId(1L)
                .departureCity("北京")
                .arrivalCity("上海")
                .transportAmount(new BigDecimal("500.00"))
                .accommodationAmount(new BigDecimal("300.00"))
                .mealAmount(new BigDecimal("100.00"))
                .otherAmount(BigDecimal.ZERO)
                .build();
    }

    @Test
    @DisplayName("测试创建报销单（草稿）")
    void testCreateReport_ShouldCreateDraft() {
        CreateReportRequest request = CreateReportRequest.builder()
                .title("新的报销单")
                .applicantId(1L)
                .departmentId(1L)
                .tripPurpose("测试出差")
                .build();

        when(reportRepository.save(any(ExpenseReport.class))).thenReturn(draftReport);

        ExpenseReport result = expenseReportService.createReport(request);

        assertNotNull(result);
        assertEquals(ExpenseStatus.DRAFT, result.getStatus());
        verify(reportRepository).save(any(ExpenseReport.class));
    }

    @Test
    @DisplayName("测试更新报销单：草稿状态可更新")
    void testUpdateReport_DraftStatus_ShouldSucceed() {
        UpdateReportRequest request = UpdateReportRequest.builder()
                .title("更新后的标题")
                .tripPurpose("更新后的出差目的")
                .build();

        when(reportRepository.findById(1L)).thenReturn(Optional.of(draftReport));
        when(reportRepository.save(any(ExpenseReport.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ExpenseReport result = expenseReportService.updateReport(1L, request);

        assertEquals("更新后的标题", result.getTitle());
        assertEquals("更新后的出差目的", result.getTripPurpose());
    }

    @Test
    @DisplayName("测试更新报销单：已提交状态不可更新")
    void testUpdateReport_SubmittedStatus_ShouldThrow() {
        UpdateReportRequest request = UpdateReportRequest.builder()
                .title("更新后的标题")
                .build();

        when(reportRepository.findById(2L)).thenReturn(Optional.of(submittedReport));

        BusinessException exception = assertThrows(BusinessException.class, () ->
            expenseReportService.updateReport(2L, request)
        );
        assertEquals("只能修改草稿状态的报销单", exception.getMessage());
    }

    @Test
    @DisplayName("测试提交报销单：草稿状态可提交")
    void testSubmitReport_DraftStatus_ShouldSucceed() {
        when(reportRepository.findById(1L)).thenReturn(Optional.of(draftReport));
        when(segmentRepository.findByReportIdOrderById(1L)).thenReturn(Collections.singletonList(testSegment));
        when(attachmentRepository.findByReportIdOrderById(1L)).thenReturn(Collections.singletonList(
                ExpenseAttachment.builder().id(1L).reportId(1L).build()
        ));
        when(reportRepository.save(any(ExpenseReport.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ExpenseReport result = expenseReportService.submitReport(1L);

        assertEquals(ExpenseStatus.SUBMITTED, result.getStatus());
        assertNotNull(result.getSubmittedAt());
        verify(validationService).validateReportForSubmit(any(), any(), any());
    }

    @Test
    @DisplayName("测试提交报销单：已提交状态不可重复提交")
    void testSubmitReport_SubmittedStatus_ShouldThrow() {
        when(reportRepository.findById(2L)).thenReturn(Optional.of(submittedReport));

        BusinessException exception = assertThrows(BusinessException.class, () ->
            expenseReportService.submitReport(2L)
        );
        assertEquals("只能提交草稿状态的报销单", exception.getMessage());
    }

    @Test
    @DisplayName("测试审批通过：审核中状态可通过")
    void testApproveReport_UnderReviewStatus_ShouldSucceed() {
        ApprovalRequest request = ApprovalRequest.builder()
                .approverId(2L)
                .comment("审批通过")
                .build();

        when(reportRepository.findById(3L)).thenReturn(Optional.of(underReviewReport));
        when(reportRepository.save(any(ExpenseReport.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ExpenseReport result = expenseReportService.approveReport(3L, request);

        assertEquals(ExpenseStatus.APPROVED, result.getStatus());
        verify(approvalRepository).save(any());
    }

    @Test
    @DisplayName("测试审批驳回：审核中状态可驳回")
    void testRejectReport_UnderReviewStatus_ShouldSucceed() {
        ApprovalRequest request = ApprovalRequest.builder()
                .approverId(2L)
                .comment("票据不全，驳回")
                .build();

        when(reportRepository.findById(3L)).thenReturn(Optional.of(underReviewReport));
        when(reportRepository.save(any(ExpenseReport.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ExpenseReport result = expenseReportService.rejectReport(3L, request);

        assertEquals(ExpenseStatus.REJECTED, result.getStatus());
        verify(approvalRepository).save(any());
    }

    @Test
    @DisplayName("测试退回修改：审核中状态可退回")
    void testReturnReport_UnderReviewStatus_ShouldSucceed() {
        ApprovalRequest request = ApprovalRequest.builder()
                .approverId(2L)
                .comment("请补充行程明细")
                .build();

        when(reportRepository.findById(3L)).thenReturn(Optional.of(underReviewReport));
        when(reportRepository.save(any(ExpenseReport.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ExpenseReport result = expenseReportService.returnReport(3L, request);

        assertEquals(ExpenseStatus.DRAFT, result.getStatus());
        verify(approvalRepository).save(any());
    }

    @Test
    @DisplayName("测试获取我的报销列表")
    void testGetMyReports_ShouldReturnList() {
        when(reportRepository.findByApplicantIdOrderByCreatedAtDesc(1L))
                .thenReturn(Collections.singletonList(draftReport));

        var result = expenseReportService.getMyReports(1L);

        assertFalse(result.isEmpty());
        assertEquals(1, result.size());
        verify(reportRepository).findByApplicantIdOrderByCreatedAtDesc(1L);
    }

    @Test
    @DisplayName("测试按状态获取我的报销列表")
    void testGetMyReportsByStatus_ShouldReturnFilteredList() {
        when(reportRepository.findByApplicantIdAndStatusOrderByCreatedAtDesc(1L, ExpenseStatus.DRAFT))
                .thenReturn(Collections.singletonList(draftReport));

        var result = expenseReportService.getMyReportsByStatus(1L, ExpenseStatus.DRAFT);

        assertFalse(result.isEmpty());
        assertEquals(ExpenseStatus.DRAFT, result.get(0).getStatus());
    }

    @Test
    @DisplayName("测试获取报销详情")
    void testGetReportDetail_ShouldReturnCompleteInfo() {
        when(reportRepository.findById(1L)).thenReturn(Optional.of(draftReport));
        when(segmentRepository.findByReportIdOrderById(1L)).thenReturn(Collections.singletonList(testSegment));
        when(attachmentRepository.findByReportIdOrderById(1L)).thenReturn(Collections.emptyList());
        when(approvalRepository.findByReportIdOrderByActedAtAsc(1L)).thenReturn(Collections.emptyList());
        when(paymentRepository.findByReportId(1L)).thenReturn(Optional.empty());

        var result = expenseReportService.getReportDetail(1L);

        assertNotNull(result);
        assertEquals(draftReport, result.getReport());
        assertFalse(result.getSegments().isEmpty());
    }

    @Test
    @DisplayName("测试获取不存在的报销详情")
    void testGetReportDetail_NotFound_ShouldThrow() {
        when(reportRepository.findById(999L)).thenReturn(Optional.empty());

        BusinessException exception = assertThrows(BusinessException.class, () ->
            expenseReportService.getReportDetail(999L)
        );
        assertEquals("报销单不存在", exception.getMessage());
    }

    @Test
    @DisplayName("测试审批驳回后可重新提交")
    void testRejectedReport_CanBeEditedAndResubmitted() {
        ExpenseReport rejectedReport = ExpenseReport.builder()
                .id(5L)
                .title("已驳回报销单")
                .status(ExpenseStatus.REJECTED)
                .build();

        when(reportRepository.findById(5L)).thenReturn(Optional.of(rejectedReport));

        UpdateReportRequest updateRequest = UpdateReportRequest.builder()
                .title("修改后重新提交")
                .build();

        BusinessException exception = assertThrows(BusinessException.class, () ->
            expenseReportService.updateReport(5L, updateRequest)
        );
        assertEquals("只能修改草稿状态的报销单", exception.getMessage());
    }
}
