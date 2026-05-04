package com.zq.baoxiao.service.service;

import com.zq.baoxiao.common.entity.ReimbursementPolicy;
import com.zq.baoxiao.common.enums.EmployeeLevel;
import com.zq.baoxiao.common.enums.TransportType;
import com.zq.baoxiao.common.exception.BusinessException;
import com.zq.baoxiao.service.repository.ReimbursementPolicyRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class PolicyService {
    
    private final ReimbursementPolicyRepository policyRepository;
    
    public List<ReimbursementPolicy> getAllPolicies() {
        return policyRepository.findAllByOrderByEmployeeLevelAscTransportTypeAscEffectiveDateDesc();
    }
    
    public Optional<ReimbursementPolicy> getLatestPolicy(EmployeeLevel level, TransportType type) {
        return policyRepository.findLatestPolicy(level, type, LocalDate.now());
    }
    
    public List<ReimbursementPolicy> getPoliciesByLevel(EmployeeLevel level) {
        return policyRepository.findByEmployeeLevelAndEffectiveDateLessThanEqualOrderByEffectiveDateDesc(level, LocalDate.now());
    }
    
    @Transactional
    public ReimbursementPolicy createPolicy(ReimbursementPolicy policy) {
        if (policy.getEmployeeLevel() == null) {
            throw new BusinessException("员工级别不能为空");
        }
        if (policy.getTransportType() == null) {
            throw new BusinessException("交通类型不能为空");
        }
        if (policy.getEffectiveDate() == null) {
            policy.setEffectiveDate(LocalDate.now());
        }
        return policyRepository.save(policy);
    }
    
    @Transactional
    public ReimbursementPolicy updatePolicy(Long id, ReimbursementPolicy policyUpdate) {
        ReimbursementPolicy policy = policyRepository.findById(id)
                .orElseThrow(() -> new BusinessException("政策不存在"));
        
        if (policyUpdate.getMaxDailyAccommodation() != null) {
            policy.setMaxDailyAccommodation(policyUpdate.getMaxDailyAccommodation());
        }
        if (policyUpdate.getMaxDailyMeal() != null) {
            policy.setMaxDailyMeal(policyUpdate.getMaxDailyMeal());
        }
        if (policyUpdate.getMaxTransportAmount() != null) {
            policy.setMaxTransportAmount(policyUpdate.getMaxTransportAmount());
        }
        if (policyUpdate.getPerKmAllowance() != null) {
            policy.setPerKmAllowance(policyUpdate.getPerKmAllowance());
        }
        if (policyUpdate.getEffectiveDate() != null) {
            policy.setEffectiveDate(policyUpdate.getEffectiveDate());
        }
        
        return policyRepository.save(policy);
    }
    
    public void initializeDefaultPolicies() {
        if (policyRepository.count() > 0) {
            return;
        }
        
        java.math.BigDecimal zero = java.math.BigDecimal.ZERO;
        
        createPolicy(ReimbursementPolicy.builder()
                .employeeLevel(EmployeeLevel.STAFF)
                .transportType(TransportType.FLIGHT)
                .maxDailyAccommodation(new java.math.BigDecimal("300.00"))
                .maxDailyMeal(new java.math.BigDecimal("100.00"))
                .maxTransportAmount(new java.math.BigDecimal("1500.00"))
                .perKmAllowance(zero)
                .build());
        
        createPolicy(ReimbursementPolicy.builder()
                .employeeLevel(EmployeeLevel.STAFF)
                .transportType(TransportType.TRAIN)
                .maxDailyAccommodation(new java.math.BigDecimal("300.00"))
                .maxDailyMeal(new java.math.BigDecimal("100.00"))
                .maxTransportAmount(new java.math.BigDecimal("500.00"))
                .perKmAllowance(zero)
                .build());
        
        createPolicy(ReimbursementPolicy.builder()
                .employeeLevel(EmployeeLevel.STAFF)
                .transportType(TransportType.SELF_DRIVE)
                .maxDailyAccommodation(new java.math.BigDecimal("300.00"))
                .maxDailyMeal(new java.math.BigDecimal("100.00"))
                .maxTransportAmount(zero)
                .perKmAllowance(new java.math.BigDecimal("1.50"))
                .build());
        
        createPolicy(ReimbursementPolicy.builder()
                .employeeLevel(EmployeeLevel.MANAGER)
                .transportType(TransportType.FLIGHT)
                .maxDailyAccommodation(new java.math.BigDecimal("500.00"))
                .maxDailyMeal(new java.math.BigDecimal("150.00"))
                .maxTransportAmount(new java.math.BigDecimal("2500.00"))
                .perKmAllowance(zero)
                .build());
        
        createPolicy(ReimbursementPolicy.builder()
                .employeeLevel(EmployeeLevel.MANAGER)
                .transportType(TransportType.TRAIN)
                .maxDailyAccommodation(new java.math.BigDecimal("500.00"))
                .maxDailyMeal(new java.math.BigDecimal("150.00"))
                .maxTransportAmount(new java.math.BigDecimal("800.00"))
                .perKmAllowance(zero)
                .build());
        
        createPolicy(ReimbursementPolicy.builder()
                .employeeLevel(EmployeeLevel.MANAGER)
                .transportType(TransportType.SELF_DRIVE)
                .maxDailyAccommodation(new java.math.BigDecimal("500.00"))
                .maxDailyMeal(new java.math.BigDecimal("150.00"))
                .maxTransportAmount(zero)
                .perKmAllowance(new java.math.BigDecimal("2.00"))
                .build());
        
        createPolicy(ReimbursementPolicy.builder()
                .employeeLevel(EmployeeLevel.DIRECTOR)
                .transportType(TransportType.FLIGHT)
                .maxDailyAccommodation(new java.math.BigDecimal("800.00"))
                .maxDailyMeal(new java.math.BigDecimal("200.00"))
                .maxTransportAmount(new java.math.BigDecimal("5000.00"))
                .perKmAllowance(zero)
                .build());
        
        createPolicy(ReimbursementPolicy.builder()
                .employeeLevel(EmployeeLevel.DIRECTOR)
                .transportType(TransportType.TRAIN)
                .maxDailyAccommodation(new java.math.BigDecimal("800.00"))
                .maxDailyMeal(new java.math.BigDecimal("200.00"))
                .maxTransportAmount(new java.math.BigDecimal("1200.00"))
                .perKmAllowance(zero)
                .build());
        
        createPolicy(ReimbursementPolicy.builder()
                .employeeLevel(EmployeeLevel.VP)
                .transportType(TransportType.FLIGHT)
                .maxDailyAccommodation(new java.math.BigDecimal("1500.00"))
                .maxDailyMeal(new java.math.BigDecimal("300.00"))
                .maxTransportAmount(new java.math.BigDecimal("10000.00"))
                .perKmAllowance(zero)
                .build());
    }
}
