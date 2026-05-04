package com.zq.baoxiao.common.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateReportRequest {
    @NotBlank(message = "标题不能为空")
    private String title;
    
    @NotNull(message = "申请人ID不能为空")
    private Long applicantId;
    
    private Long departmentId;
    
    private String tripPurpose;
    
    private List<TripSegmentRequest> segments;
    
    private String exceedReason;
}
