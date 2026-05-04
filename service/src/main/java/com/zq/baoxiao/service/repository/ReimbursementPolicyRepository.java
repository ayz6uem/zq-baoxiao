package com.zq.baoxiao.service.repository;

import com.zq.baoxiao.common.entity.ReimbursementPolicy;
import com.zq.baoxiao.common.enums.EmployeeLevel;
import com.zq.baoxiao.common.enums.TransportType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface ReimbursementPolicyRepository extends JpaRepository<ReimbursementPolicy, Long> {
    
    List<ReimbursementPolicy> findByEmployeeLevelAndEffectiveDateLessThanEqualOrderByEffectiveDateDesc(EmployeeLevel level, LocalDate effectiveDate);
    
    Optional<ReimbursementPolicy> findByEmployeeLevelAndTransportTypeAndEffectiveDateLessThanEqualOrderByEffectiveDateDesc(EmployeeLevel level, TransportType type, LocalDate effectiveDate);
    
    @Query("SELECT r FROM ReimbursementPolicy r WHERE r.employeeLevel = :level AND r.transportType = :type AND r.effectiveDate <= :effectiveDate ORDER BY r.effectiveDate DESC LIMIT 1")
    Optional<ReimbursementPolicy> findLatestPolicy(@Param("level") EmployeeLevel level, @Param("type") TransportType type, @Param("effectiveDate") LocalDate effectiveDate);
    
    List<ReimbursementPolicy> findAllByOrderByEmployeeLevelAscTransportTypeAscEffectiveDateDesc();
}
