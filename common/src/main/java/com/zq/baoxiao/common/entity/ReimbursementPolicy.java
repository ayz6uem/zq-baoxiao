package com.zq.baoxiao.common.entity;

import com.zq.baoxiao.common.enums.EmployeeLevel;
import com.zq.baoxiao.common.enums.TransportType;
import jakarta.persistence.*;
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
@Entity
@Table(name = "reimbursement_policies")
public class ReimbursementPolicy {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @Enumerated(EnumType.STRING)
    @Column(name = "transport_type", length = 20)
    private TransportType transportType;
    
    @Enumerated(EnumType.STRING)
    @Column(name = "employee_level", length = 20)
    private EmployeeLevel employeeLevel;
    
    @Column(name = "max_daily_accommodation", precision = 12, scale = 2)
    private BigDecimal maxDailyAccommodation;
    
    @Column(name = "max_daily_meal", precision = 12, scale = 2)
    private BigDecimal maxDailyMeal;
    
    @Column(name = "max_transport_amount", precision = 12, scale = 2)
    private BigDecimal maxTransportAmount;
    
    @Column(name = "per_km_allowance", precision = 12, scale = 2)
    private BigDecimal perKmAllowance;
    
    @Column(name = "effective_date")
    private LocalDate effectiveDate;
    
    @PrePersist
    public void prePersist() {
        if (maxDailyAccommodation == null) {
            maxDailyAccommodation = BigDecimal.ZERO;
        }
        if (maxDailyMeal == null) {
            maxDailyMeal = BigDecimal.ZERO;
        }
        if (maxTransportAmount == null) {
            maxTransportAmount = BigDecimal.ZERO;
        }
        if (perKmAllowance == null) {
            perKmAllowance = BigDecimal.ZERO;
        }
        if (effectiveDate == null) {
            effectiveDate = LocalDate.now();
        }
    }
}
