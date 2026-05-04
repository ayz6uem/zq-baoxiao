package com.zq.baoxiao.service;

import com.zq.baoxiao.common.entity.ExpenseReport;
import com.zq.baoxiao.common.entity.ReimbursementPolicy;
import com.zq.baoxiao.common.entity.TripSegment;
import com.zq.baoxiao.common.enums.EmployeeLevel;
import com.zq.baoxiao.common.enums.ExpenseStatus;
import com.zq.baoxiao.common.enums.TransportType;
import com.zq.baoxiao.common.exception.BusinessException;
import com.zq.baoxiao.service.repository.ExpenseAttachmentRepository;
import com.zq.baoxiao.service.repository.ReimbursementPolicyRepository;
import com.zq.baoxiao.service.service.ValidationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Collections;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("ValidationService 单元测试")
class ValidationServiceTest {

    @Mock
    private ReimbursementPolicyRepository policyRepository;

    @Mock
    private ExpenseAttachmentRepository attachmentRepository;

    @InjectMocks
    private ValidationService validationService;

    private ExpenseReport draftReport;
    private ExpenseReport submittedReport;
    private ExpenseReport underReviewReport;
    private ExpenseReport approvedReport;
    private ReimbursementPolicy staffPolicy;

    @BeforeEach
    void setUp() {
        draftReport = ExpenseReport.builder()
                .id(1L)
                .title("测试报销单")
                .status(ExpenseStatus.DRAFT)
                .totalAmount(BigDecimal.ZERO)
                .build();

        submittedReport = ExpenseReport.builder()
                .id(2L)
                .title("已提交报销单")
                .status(ExpenseStatus.SUBMITTED)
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

        staffPolicy = ReimbursementPolicy.builder()
                .id(1L)
                .employeeLevel(EmployeeLevel.STAFF)
                .transportType(TransportType.FLIGHT)
                .maxDailyAccommodation(new BigDecimal("300.00"))
                .maxDailyMeal(new BigDecimal("100.00"))
                .maxTransportAmount(new BigDecimal("1500.00"))
                .perKmAllowance(BigDecimal.ZERO)
                .effectiveDate(LocalDate.now())
                .build();
    }

    @Test
    @DisplayName("测试状态流转：草稿 -> 已提交")
    void testStatusTransition_DraftToSubmitted() {
        assertDoesNotThrow(() -> 
            validationService.validateStatusTransition(draftReport, ExpenseStatus.SUBMITTED)
        );
    }

    @Test
    @DisplayName("测试状态流转：草稿 -> 审核中（不合法）")
    void testStatusTransition_DraftToUnderReview_ShouldThrow() {
        BusinessException exception = assertThrows(BusinessException.class, () ->
            validationService.validateStatusTransition(draftReport, ExpenseStatus.UNDER_REVIEW)
        );
        assertEquals("草稿状态只能提交", exception.getMessage());
    }

    @Test
    @DisplayName("测试状态流转：已提交 -> 审核中")
    void testStatusTransition_SubmittedToUnderReview() {
        assertDoesNotThrow(() ->
            validationService.validateStatusTransition(submittedReport, ExpenseStatus.UNDER_REVIEW)
        );
    }

    @Test
    @DisplayName("测试状态流转：已提交 -> 已通过（不合法）")
    void testStatusTransition_SubmittedToApproved_ShouldThrow() {
        BusinessException exception = assertThrows(BusinessException.class, () ->
            validationService.validateStatusTransition(submittedReport, ExpenseStatus.APPROVED)
        );
        assertEquals("已提交状态只能进入审核中", exception.getMessage());
    }

    @Test
    @DisplayName("测试状态流转：审核中 -> 已通过")
    void testStatusTransition_UnderReviewToApproved() {
        assertDoesNotThrow(() ->
            validationService.validateStatusTransition(underReviewReport, ExpenseStatus.APPROVED)
        );
    }

    @Test
    @DisplayName("测试状态流转：审核中 -> 已驳回")
    void testStatusTransition_UnderReviewToRejected() {
        assertDoesNotThrow(() ->
            validationService.validateStatusTransition(underReviewReport, ExpenseStatus.REJECTED)
        );
    }

    @Test
    @DisplayName("测试状态流转：审核中 -> 草稿（退回修改）")
    void testStatusTransition_UnderReviewToDraft() {
        assertDoesNotThrow(() ->
            validationService.validateStatusTransition(underReviewReport, ExpenseStatus.DRAFT)
        );
    }

    @Test
    @DisplayName("测试状态流转：已通过 -> 已打款")
    void testStatusTransition_ApprovedToReimbursed() {
        assertDoesNotThrow(() ->
            validationService.validateStatusTransition(approvedReport, ExpenseStatus.REIMBURSED)
        );
    }

    @Test
    @DisplayName("测试状态流转：已通过 -> 草稿（不合法）")
    void testStatusTransition_ApprovedToDraft_ShouldThrow() {
        BusinessException exception = assertThrows(BusinessException.class, () ->
            validationService.validateStatusTransition(approvedReport, ExpenseStatus.DRAFT)
        );
        assertEquals("已通过状态只能进入已打款", exception.getMessage());
    }

    @Test
    @DisplayName("测试费用超标校验：交通费用超标")
    void testCheckPolicyCompliance_TransportExceed_ShouldThrow() {
        when(policyRepository.findLatestPolicy(
                eq(EmployeeLevel.STAFF),
                eq(TransportType.FLIGHT),
                any(LocalDate.class)
        )).thenReturn(Optional.of(staffPolicy));

        TripSegment segment = TripSegment.builder()
                .departureCity("北京")
                .arrivalCity("上海")
                .departureDate(LocalDate.now())
                .returnDate(LocalDate.now().plusDays(2))
                .transportType(TransportType.FLIGHT)
                .transportAmount(new BigDecimal("2000.00"))
                .accommodationAmount(BigDecimal.ZERO)
                .mealAmount(BigDecimal.ZERO)
                .otherAmount(BigDecimal.ZERO)
                .build();

        ExpenseReport report = ExpenseReport.builder()
                .id(1L)
                .title("测试报销")
                .build();

        BusinessException exception = assertThrows(BusinessException.class, () ->
            validationService.validateReportForSubmit(report, Collections.singletonList(segment), EmployeeLevel.STAFF)
        );
        assertTrue(exception.getMessage().contains("交通费用超标"));
    }

    @Test
    @DisplayName("测试费用超标校验：住宿费用超标")
    void testCheckPolicyCompliance_AccommodationExceed_ShouldThrow() {
        when(policyRepository.findLatestPolicy(
                eq(EmployeeLevel.STAFF),
                eq(TransportType.FLIGHT),
                any(LocalDate.class)
        )).thenReturn(Optional.of(staffPolicy));

        TripSegment segment = TripSegment.builder()
                .departureCity("北京")
                .arrivalCity("上海")
                .departureDate(LocalDate.now())
                .returnDate(LocalDate.now().plusDays(2))
                .transportType(TransportType.FLIGHT)
                .transportAmount(new BigDecimal("1000.00"))
                .accommodationAmount(new BigDecimal("1000.00"))
                .mealAmount(BigDecimal.ZERO)
                .otherAmount(BigDecimal.ZERO)
                .build();

        ExpenseReport report = ExpenseReport.builder()
                .id(1L)
                .title("测试报销")
                .build();

        BusinessException exception = assertThrows(BusinessException.class, () ->
            validationService.validateReportForSubmit(report, Collections.singletonList(segment), EmployeeLevel.STAFF)
        );
        assertTrue(exception.getMessage().contains("住宿费用超标"));
    }

    @Test
    @DisplayName("测试费用超标校验：费用未超标")
    void testCheckPolicyCompliance_WithinLimit_ShouldPass() {
        when(policyRepository.findLatestPolicy(
                eq(EmployeeLevel.STAFF),
                eq(TransportType.FLIGHT),
                any(LocalDate.class)
        )).thenReturn(Optional.of(staffPolicy));

        when(attachmentRepository.findByReportIdOrderById(anyLong())).thenReturn(Collections.emptyList());
        when(attachmentRepository.sumVerifiedAmountByReportId(anyLong())).thenReturn(BigDecimal.ZERO);

        TripSegment segment = TripSegment.builder()
                .departureCity("北京")
                .arrivalCity("上海")
                .departureDate(LocalDate.now())
                .returnDate(LocalDate.now().plusDays(2))
                .transportType(TransportType.FLIGHT)
                .transportAmount(new BigDecimal("1000.00"))
                .accommodationAmount(new BigDecimal("300.00"))
                .mealAmount(new BigDecimal("100.00"))
                .otherAmount(BigDecimal.ZERO)
                .build();

        ExpenseReport report = ExpenseReport.builder()
                .id(1L)
                .title("测试报销")
                .build();

        assertDoesNotThrow(() ->
            validationService.validateReportForSubmit(report, Collections.singletonList(segment), EmployeeLevel.STAFF)
        );
    }

    @Test
    @DisplayName("测试提交校验：缺少行程")
    void testValidateReportForSubmit_NoSegments_ShouldThrow() {
        ExpenseReport report = ExpenseReport.builder()
                .id(1L)
                .title("测试报销")
                .build();

        BusinessException exception = assertThrows(BusinessException.class, () ->
            validationService.validateReportForSubmit(report, Collections.emptyList(), EmployeeLevel.STAFF)
        );
        assertEquals("至少需要添加一段行程", exception.getMessage());
    }

    @Test
    @DisplayName("测试提交校验：缺少出发城市")
    void testValidateReportForSubmit_MissingDepartureCity_ShouldThrow() {
        TripSegment segment = TripSegment.builder()
                .arrivalCity("上海")
                .departureDate(LocalDate.now())
                .transportType(TransportType.FLIGHT)
                .build();

        ExpenseReport report = ExpenseReport.builder()
                .id(1L)
                .title("测试报销")
                .build();

        BusinessException exception = assertThrows(BusinessException.class, () ->
            validationService.validateReportForSubmit(report, Collections.singletonList(segment), EmployeeLevel.STAFF)
        );
        assertEquals("出发城市不能为空", exception.getMessage());
    }

    @Test
    @DisplayName("测试已驳回状态修改：不允许")
    void testStatusTransition_Rejected_ShouldThrow() {
        ExpenseReport rejectedReport = ExpenseReport.builder()
                .id(5L)
                .title("已驳回报销单")
                .status(ExpenseStatus.REJECTED)
                .build();

        BusinessException exception = assertThrows(BusinessException.class, () ->
            validationService.validateStatusTransition(rejectedReport, ExpenseStatus.DRAFT)
        );
        assertEquals("当前状态不可修改", exception.getMessage());
    }
}
