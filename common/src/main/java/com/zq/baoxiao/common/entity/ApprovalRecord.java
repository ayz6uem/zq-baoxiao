package com.zq.baoxiao.common.entity;

import com.zq.baoxiao.common.enums.ApprovalAction;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "approval_records")
public class ApprovalRecord {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @Column(name = "report_id", nullable = false)
    private Long reportId;
    
    @Column(name = "approver_id", nullable = false)
    private Long approverId;
    
    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private ApprovalAction action;
    
    @Column(length = 500)
    private String comment;
    
    @Column(name = "acted_at")
    private LocalDateTime actedAt;
    
    @PrePersist
    public void prePersist() {
        if (actedAt == null) {
            actedAt = LocalDateTime.now();
        }
    }
}
