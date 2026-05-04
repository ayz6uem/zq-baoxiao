package com.zq.baoxiao.common.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StatsResponse {
    private BigDecimal monthlyTotal;
    private Integer totalReports;
    private BigDecimal averagePerEmployee;
    private Map<String, BigDecimal> departmentBreakdown;
    private Double exceedRate;
}
