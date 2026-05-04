package com.zq.baoxiao.common.entity;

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
@Table(name = "trip_segments")
public class TripSegment {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @Column(name = "report_id", nullable = false)
    private Long reportId;
    
    @Column(name = "departure_city", length = 100)
    private String departureCity;
    
    @Column(name = "arrival_city", length = 100)
    private String arrivalCity;
    
    @Column(name = "departure_date")
    private LocalDate departureDate;
    
    @Column(name = "return_date")
    private LocalDate returnDate;
    
    @Enumerated(EnumType.STRING)
    @Column(name = "transport_type", length = 20)
    private TransportType transportType;
    
    @Column(name = "transport_amount", precision = 12, scale = 2)
    private BigDecimal transportAmount;
    
    @Column(name = "accommodation_amount", precision = 12, scale = 2)
    private BigDecimal accommodationAmount;
    
    @Column(name = "meal_amount", precision = 12, scale = 2)
    private BigDecimal mealAmount;
    
    @Column(name = "other_amount", precision = 12, scale = 2)
    private BigDecimal otherAmount;
    
    @Column(length = 500)
    private String remark;
    
    @Transient
    public BigDecimal getSegmentTotal() {
        BigDecimal total = BigDecimal.ZERO;
        if (transportAmount != null) {
            total = total.add(transportAmount);
        }
        if (accommodationAmount != null) {
            total = total.add(accommodationAmount);
        }
        if (mealAmount != null) {
            total = total.add(mealAmount);
        }
        if (otherAmount != null) {
            total = total.add(otherAmount);
        }
        return total;
    }
    
    @PrePersist
    public void prePersist() {
        if (transportAmount == null) {
            transportAmount = BigDecimal.ZERO;
        }
        if (accommodationAmount == null) {
            accommodationAmount = BigDecimal.ZERO;
        }
        if (mealAmount == null) {
            mealAmount = BigDecimal.ZERO;
        }
        if (otherAmount == null) {
            otherAmount = BigDecimal.ZERO;
        }
    }
}
