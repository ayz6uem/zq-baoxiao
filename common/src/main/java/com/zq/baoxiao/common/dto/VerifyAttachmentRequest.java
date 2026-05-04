package com.zq.baoxiao.common.dto;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class VerifyAttachmentRequest {
    @NotNull(message = "核定金额不能为空")
    private BigDecimal verifiedAmount;
    
    private String comment;
}
