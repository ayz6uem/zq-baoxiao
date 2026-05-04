package com.zq.baoxiao.service.repository;

import com.zq.baoxiao.common.entity.ExpenseReport;
import com.zq.baoxiao.common.enums.ExpenseStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface ExpenseReportRepository extends JpaRepository<ExpenseReport, Long> {
    
    List<ExpenseReport> findByApplicantIdOrderByCreatedAtDesc(Long applicantId);
    
    Page<ExpenseReport> findByApplicantIdOrderByCreatedAtDesc(Long applicantId, Pageable pageable);
    
    List<ExpenseReport> findByApplicantIdAndStatusOrderByCreatedAtDesc(Long applicantId, ExpenseStatus status);
    
    Page<ExpenseReport> findByApplicantIdAndStatusOrderByCreatedAtDesc(Long applicantId, ExpenseStatus status, Pageable pageable);
    
    List<ExpenseReport> findByStatusInOrderBySubmittedAtDesc(List<ExpenseStatus> statuses);
    
    @Query("SELECT e FROM ExpenseReport e WHERE e.status IN :statuses ORDER BY e.totalAmount DESC, e.submittedAt DESC")
    Page<ExpenseReport> findPendingForReview(@Param("statuses") List<ExpenseStatus> statuses, Pageable pageable);
    
    @Query("SELECT COALESCE(SUM(e.totalAmount), 0) FROM ExpenseReport e WHERE e.createdAt BETWEEN :startDate AND :endDate")
    java.math.BigDecimal sumTotalAmountByDateRange(@Param("startDate") LocalDateTime startDate, @Param("endDate") LocalDateTime endDate);
    
    @Query("SELECT COUNT(DISTINCT e.applicantId) FROM ExpenseReport e WHERE e.createdAt BETWEEN :startDate AND :endDate")
    Long countDistinctApplicantsByDateRange(@Param("startDate") LocalDateTime startDate, @Param("endDate") LocalDateTime endDate);
    
    @Query("SELECT e.departmentId, COALESCE(SUM(e.totalAmount), 0) FROM ExpenseReport e WHERE e.createdAt BETWEEN :startDate AND :endDate GROUP BY e.departmentId")
    List<Object[]> sumByDepartmentAndDateRange(@Param("startDate") LocalDateTime startDate, @Param("endDate") LocalDateTime endDate);
}
