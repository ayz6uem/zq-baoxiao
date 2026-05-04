package com.zq.baoxiao.service;

import com.zq.baoxiao.common.entity.ExpenseAttachment;
import com.zq.baoxiao.common.enums.AttachmentStatus;
import com.zq.baoxiao.common.enums.FileType;
import com.zq.baoxiao.common.exception.BusinessException;
import com.zq.baoxiao.service.repository.ExpenseAttachmentRepository;
import com.zq.baoxiao.service.service.AttachmentService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("AttachmentService 单元测试")
class AttachmentServiceTest {

    @Mock
    private ExpenseAttachmentRepository attachmentRepository;

    @InjectMocks
    private AttachmentService attachmentService;

    private ExpenseAttachment pendingAttachment;
    private ExpenseAttachment verifiedAttachment;

    @BeforeEach
    void setUp() {
        pendingAttachment = ExpenseAttachment.builder()
                .id(1L)
                .reportId(1L)
                .segmentId(1L)
                .fileType(FileType.INVOICE)
                .fileName("invoice_001.pdf")
                .filePath("/uploads/1/invoice_001.pdf")
                .fileHash("abc123def456")
                .status(AttachmentStatus.PENDING)
                .build();

        verifiedAttachment = ExpenseAttachment.builder()
                .id(2L)
                .reportId(1L)
                .segmentId(1L)
                .fileType(FileType.RECEIPT)
                .fileName("receipt_hotel.pdf")
                .ocrAmount(new BigDecimal("300.00"))
                .verifiedAmount(new BigDecimal("300.00"))
                .status(AttachmentStatus.VERIFIED)
                .build();
    }

    @Test
    @DisplayName("测试上传附件：新文件上传成功")
    void testUploadAttachment_NewFile_ShouldSucceed() {
        MockMultipartFile mockFile = new MockMultipartFile(
                "file",
                "test_invoice.pdf",
                "application/pdf",
                "test content".getBytes()
        );

        when(attachmentRepository.existsByFileHashExcludingReport(anyString(), anyLong())).thenReturn(false);
        when(attachmentRepository.save(any(ExpenseAttachment.class))).thenReturn(pendingAttachment);

        ExpenseAttachment result = attachmentService.uploadAttachment(1L, 1L, mockFile, FileType.INVOICE);

        assertNotNull(result);
        assertEquals(AttachmentStatus.PENDING, result.getStatus());
        verify(attachmentRepository).save(any(ExpenseAttachment.class));
    }

    @Test
    @DisplayName("测试上传附件：文件已在其他报销单中使用")
    void testUploadAttachment_DuplicateFile_ShouldThrow() {
        MockMultipartFile mockFile = new MockMultipartFile(
                "file",
                "duplicate_invoice.pdf",
                "application/pdf",
                "duplicate content".getBytes()
        );

        when(attachmentRepository.existsByFileHashExcludingReport(anyString(), anyLong())).thenReturn(true);

        BusinessException exception = assertThrows(BusinessException.class, () ->
            attachmentService.uploadAttachment(1L, 1L, mockFile, FileType.INVOICE)
        );
        assertEquals("该票据已在其他报销单中上传", exception.getMessage());
    }

    @Test
    @DisplayName("测试 OCR 识别：模拟识别机票金额")
    void testPerformOcr_FlightTicket_ShouldReturnAmount() {
        ExpenseAttachment flightAttachment = ExpenseAttachment.builder()
                .id(3L)
                .reportId(1L)
                .fileName("flight_ticket_北京上海.pdf")
                .status(AttachmentStatus.PENDING)
                .build();

        when(attachmentRepository.findById(3L)).thenReturn(Optional.of(flightAttachment));
        when(attachmentRepository.save(any(ExpenseAttachment.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ExpenseAttachment result = attachmentService.performOcr(3L);

        assertNotNull(result.getOcrAmount());
        assertTrue(result.getOcrAmount().compareTo(BigDecimal.ZERO) > 0);
    }

    @Test
    @DisplayName("测试 OCR 识别：模拟识别酒店发票金额")
    void testPerformOcr_HotelInvoice_ShouldReturnAmount() {
        ExpenseAttachment hotelAttachment = ExpenseAttachment.builder()
                .id(4L)
                .reportId(1L)
                .fileName("住宿发票_希尔顿.pdf")
                .status(AttachmentStatus.PENDING)
                .build();

        when(attachmentRepository.findById(4L)).thenReturn(Optional.of(hotelAttachment));
        when(attachmentRepository.save(any(ExpenseAttachment.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ExpenseAttachment result = attachmentService.performOcr(4L);

        assertNotNull(result.getOcrAmount());
        assertTrue(result.getOcrAmount().compareTo(new BigDecimal("200.00")) >= 0);
    }

    @Test
    @DisplayName("测试 OCR 识别：附件不存在")
    void testPerformOcr_AttachmentNotFound_ShouldThrow() {
        when(attachmentRepository.findById(999L)).thenReturn(Optional.empty());

        BusinessException exception = assertThrows(BusinessException.class, () ->
            attachmentService.performOcr(999L)
        );
        assertEquals("附件不存在", exception.getMessage());
    }

    @Test
    @DisplayName("测试财务核定：设置核定金额")
    void testVerifyAttachment_ShouldSetVerifiedAmount() {
        com.zq.baoxiao.common.dto.VerifyAttachmentRequest request = 
                com.zq.baoxiao.common.dto.VerifyAttachmentRequest.builder()
                        .verifiedAmount(new BigDecimal("280.00"))
                        .comment("核定金额为 280 元")
                        .build();

        when(attachmentRepository.findById(1L)).thenReturn(Optional.of(pendingAttachment));
        when(attachmentRepository.save(any(ExpenseAttachment.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ExpenseAttachment result = attachmentService.verifyAttachment(1L, request);

        assertEquals(new BigDecimal("280.00"), result.getVerifiedAmount());
        assertEquals(AttachmentStatus.VERIFIED, result.getStatus());
        assertNotNull(result.getVerifiedAt());
    }

    @Test
    @DisplayName("测试财务核定：附件不存在")
    void testVerifyAttachment_NotFound_ShouldThrow() {
        com.zq.baoxiao.common.dto.VerifyAttachmentRequest request = 
                com.zq.baoxiao.common.dto.VerifyAttachmentRequest.builder()
                        .verifiedAmount(new BigDecimal("100.00"))
                        .build();

        when(attachmentRepository.findById(999L)).thenReturn(Optional.empty());

        BusinessException exception = assertThrows(BusinessException.class, () ->
            attachmentService.verifyAttachment(999L, request)
        );
        assertEquals("附件不存在", exception.getMessage());
    }

    @Test
    @DisplayName("测试发票去重检测：同一文件在不同报销单中")
    void testDuplicateDetection_DifferentReports_ShouldThrow() {
        MockMultipartFile mockFile = new MockMultipartFile(
                "file",
                "invoice.pdf",
                "application/pdf",
                "invoice content".getBytes()
        );

        when(attachmentRepository.existsByFileHashExcludingReport(anyString(), eq(1L))).thenReturn(true);

        BusinessException exception = assertThrows(BusinessException.class, () ->
            attachmentService.uploadAttachment(1L, 1L, mockFile, FileType.INVOICE)
        );
        assertEquals("该票据已在其他报销单中上传", exception.getMessage());
    }

    @Test
    @DisplayName("测试发票去重检测：同一文件在同一报销单中（允许）")
    void testDuplicateDetection_SameReport_ShouldAllow() {
        MockMultipartFile mockFile = new MockMultipartFile(
                "file",
                "invoice.pdf",
                "application/pdf",
                "invoice content".getBytes()
        );

        when(attachmentRepository.existsByFileHashExcludingReport(anyString(), eq(1L))).thenReturn(false);
        when(attachmentRepository.save(any(ExpenseAttachment.class))).thenReturn(pendingAttachment);

        ExpenseAttachment result = attachmentService.uploadAttachment(1L, 1L, mockFile, FileType.INVOICE);

        assertNotNull(result);
        verify(attachmentRepository).save(any(ExpenseAttachment.class));
    }

    @Test
    @DisplayName("测试 OCR 金额自动填入")
    void testOcrAmount_ShouldBeSetOnAttachment() {
        ExpenseAttachment attachment = ExpenseAttachment.builder()
                .id(5L)
                .reportId(1L)
                .fileName("taxi_receipt.pdf")
                .status(AttachmentStatus.PENDING)
                .build();

        when(attachmentRepository.findById(5L)).thenReturn(Optional.of(attachment));
        when(attachmentRepository.save(any(ExpenseAttachment.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ExpenseAttachment result = attachmentService.performOcr(5L);

        assertNotNull(result.getOcrAmount());
        assertNull(result.getVerifiedAmount());
        assertEquals(AttachmentStatus.PENDING, result.getStatus());
    }
}
