package com.zq.baoxiao.service.repository;

import com.zq.baoxiao.common.entity.PaymentRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface PaymentRecordRepository extends JpaRepository<PaymentRecord, Long> {
    
    Optional<PaymentRecord> findByReportId(Long reportId);
}
