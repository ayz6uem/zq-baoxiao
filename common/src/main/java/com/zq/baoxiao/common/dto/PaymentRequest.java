package com.zq.baoxiao.common.dto;

import com.zq.baoxiao.common.enums.PaymentMethod;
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
public class PaymentRequest {
    @NotNull(message = "金额不能为空")
    private BigDecimal amount;
    
    private PaymentMethod paymentMethod;
    
    private String accountInfo;
}
