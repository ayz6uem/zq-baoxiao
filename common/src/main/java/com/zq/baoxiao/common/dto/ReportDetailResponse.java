package com.zq.baoxiao.common.dto;

import com.zq.baoxiao.common.entity.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ReportDetailResponse {
    private ExpenseReport report;
    private List<TripSegment> segments;
    private List<ExpenseAttachment> attachments;
    private List<ApprovalRecord> approvalRecords;
    private PaymentRecord paymentRecord;
}
