package com.zq.baoxiao.common.entity;

import com.zq.baoxiao.common.enums.PaymentMethod;
import com.zq.baoxiao.common.enums.PaymentStatus;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "payment_records")
public class PaymentRecord {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @Column(name = "report_id", nullable = false)
    private Long reportId;
    
    @Column(precision = 12, scale = 2)
    private BigDecimal amount;
    
    @Enumerated(EnumType.STRING)
    @Column(name = "payment_method", length = 20)
    private PaymentMethod paymentMethod;
    
    @Column(name = "account_info", columnDefinition = "TEXT")
    private String accountInfo;
    
    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private PaymentStatus status;
    
    @Column(name = "paid_at")
    private LocalDateTime paidAt;
    
    @PrePersist
    public void prePersist() {
        if (paymentMethod == null) {
            paymentMethod = PaymentMethod.BANK_TRANSFER;
        }
        if (status == null) {
            status = PaymentStatus.PENDING;
        }
    }
}
