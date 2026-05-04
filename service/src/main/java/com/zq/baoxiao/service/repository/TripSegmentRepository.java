package com.zq.baoxiao.service.repository;

import com.zq.baoxiao.common.entity.TripSegment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface TripSegmentRepository extends JpaRepository<TripSegment, Long> {
    
    List<TripSegment> findByReportIdOrderById(Long reportId);
    
    void deleteByReportId(Long reportId);
}
