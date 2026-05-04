package com.zq.baoxiao.common.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UpdateReportRequest {
    @NotBlank(message = "标题不能为空")
    private String title;
    
    private String tripPurpose;
    
    private List<TripSegmentRequest> segments;
    
    private String exceedReason;
}
