package com.zq.baoxiao.common.dto;

import com.zq.baoxiao.common.enums.TransportType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TripSegmentRequest {
    private Long id;
    
    private String departureCity;
    
    private String arrivalCity;
    
    private LocalDate departureDate;
    
    private LocalDate returnDate;
    
    private TransportType transportType;
    
    private BigDecimal transportAmount;
    
    private BigDecimal accommodationAmount;
    
    private BigDecimal mealAmount;
    
    private BigDecimal otherAmount;
    
    private String remark;
}
