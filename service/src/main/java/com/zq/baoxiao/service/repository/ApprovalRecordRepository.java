package com.zq.baoxiao.service.repository;

import com.zq.baoxiao.common.entity.ApprovalRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ApprovalRecordRepository extends JpaRepository<ApprovalRecord, Long> {
    
    List<ApprovalRecord> findByReportIdOrderByActedAtAsc(Long reportId);
    
    List<ApprovalRecord> findByApproverIdOrderByActedAtDesc(Long approverId);
}
