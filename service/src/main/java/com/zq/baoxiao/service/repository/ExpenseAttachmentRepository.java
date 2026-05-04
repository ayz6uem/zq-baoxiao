package com.zq.baoxiao.service.repository;

import com.zq.baoxiao.common.entity.ExpenseAttachment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ExpenseAttachmentRepository extends JpaRepository<ExpenseAttachment, Long> {
    
    List<ExpenseAttachment> findByReportIdOrderById(Long reportId);
    
    List<ExpenseAttachment> findBySegmentId(Long segmentId);
    
    Optional<ExpenseAttachment> findByFileHash(String fileHash);
    
    @Query("SELECT COUNT(e) > 0 FROM ExpenseAttachment e WHERE e.fileHash = :fileHash AND e.reportId <> :excludeReportId")
    boolean existsByFileHashExcludingReport(@Param("fileHash") String fileHash, @Param("excludeReportId") Long excludeReportId);
    
    @Query("SELECT COALESCE(SUM(COALESCE(e.ocrAmount, e.verifiedAmount, 0)), 0) FROM ExpenseAttachment e WHERE e.reportId = :reportId")
    java.math.BigDecimal sumVerifiedAmountByReportId(@Param("reportId") Long reportId);
    
    void deleteByReportId(Long reportId);
}
