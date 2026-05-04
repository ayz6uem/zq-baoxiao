package com.zq.baoxiao.service;

import com.zq.baoxiao.common.entity.ReimbursementPolicy;
import com.zq.baoxiao.common.enums.EmployeeLevel;
import com.zq.baoxiao.common.enums.TransportType;
import com.zq.baoxiao.common.exception.BusinessException;
import com.zq.baoxiao.service.repository.ReimbursementPolicyRepository;
import com.zq.baoxiao.service.service.PolicyService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.Collections;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("PolicyService 单元测试")
class PolicyServiceTest {

    @Mock
    private ReimbursementPolicyRepository policyRepository;

    @InjectMocks
    private PolicyService policyService;

    private ReimbursementPolicy staffFlightPolicy;
    private ReimbursementPolicy staffTrainPolicy;
    private ReimbursementPolicy managerFlightPolicy;
    private ReimbursementPolicy directorFlightPolicy;
    private ReimbursementPolicy vpFlightPolicy;

    @BeforeEach
    void setUp() {
        staffFlightPolicy = ReimbursementPolicy.builder()
                .id(1L)
                .employeeLevel(EmployeeLevel.STAFF)
                .transportType(TransportType.FLIGHT)
                .maxDailyAccommodation(new BigDecimal("300.00"))
                .maxDailyMeal(new BigDecimal("100.00"))
                .maxTransportAmount(new BigDecimal("1500.00"))
                .perKmAllowance(BigDecimal.ZERO)
                .effectiveDate(LocalDate.now())
                .build();

        staffTrainPolicy = ReimbursementPolicy.builder()
                .id(2L)
                .employeeLevel(EmployeeLevel.STAFF)
                .transportType(TransportType.TRAIN)
                .maxDailyAccommodation(new BigDecimal("300.00"))
                .maxDailyMeal(new BigDecimal("100.00"))
                .maxTransportAmount(new BigDecimal("500.00"))
                .perKmAllowance(BigDecimal.ZERO)
                .effectiveDate(LocalDate.now())
                .build();

        managerFlightPolicy = ReimbursementPolicy.builder()
                .id(3L)
                .employeeLevel(EmployeeLevel.MANAGER)
                .transportType(TransportType.FLIGHT)
                .maxDailyAccommodation(new BigDecimal("500.00"))
                .maxDailyMeal(new BigDecimal("150.00"))
                .maxTransportAmount(new BigDecimal("2500.00"))
                .perKmAllowance(BigDecimal.ZERO)
                .effectiveDate(LocalDate.now())
                .build();

        directorFlightPolicy = ReimbursementPolicy.builder()
                .id(4L)
                .employeeLevel(EmployeeLevel.DIRECTOR)
                .transportType(TransportType.FLIGHT)
                .maxDailyAccommodation(new BigDecimal("800.00"))
                .maxDailyMeal(new BigDecimal("200.00"))
                .maxTransportAmount(new BigDecimal("5000.00"))
                .perKmAllowance(BigDecimal.ZERO)
                .effectiveDate(LocalDate.now())
                .build();

        vpFlightPolicy = ReimbursementPolicy.builder()
                .id(5L)
                .employeeLevel(EmployeeLevel.VP)
                .transportType(TransportType.FLIGHT)
                .maxDailyAccommodation(new BigDecimal("1500.00"))
                .maxDailyMeal(new BigDecimal("300.00"))
                .maxTransportAmount(new BigDecimal("10000.00"))
                .perKmAllowance(BigDecimal.ZERO)
                .effectiveDate(LocalDate.now())
                .build();
    }

    @Test
    @DisplayName("测试获取所有差旅标准")
    void testGetAllPolicies_ShouldReturnList() {
        when(policyRepository.findAllByOrderByEmployeeLevelAscTransportTypeAscEffectiveDateDesc())
                .thenReturn(Arrays.asList(
                        staffFlightPolicy, staffTrainPolicy,
                        managerFlightPolicy, directorFlightPolicy, vpFlightPolicy
                ));

        var result = policyService.getAllPolicies();

        assertFalse(result.isEmpty());
        assertEquals(5, result.size());
    }

    @Test
    @DisplayName("测试获取最新差旅标准")
    void testGetLatestPolicy_ShouldReturnLatest() {
        when(policyRepository.findLatestPolicy(
                eq(EmployeeLevel.STAFF),
                eq(TransportType.FLIGHT),
                any(LocalDate.class)
        )).thenReturn(Optional.of(staffFlightPolicy));

        var result = policyService.getLatestPolicy(EmployeeLevel.STAFF, TransportType.FLIGHT);

        assertTrue(result.isPresent());
        assertEquals(EmployeeLevel.STAFF, result.get().getEmployeeLevel());
        assertEquals(TransportType.FLIGHT, result.get().getTransportType());
    }

    @Test
    @DisplayName("测试按员工级别获取差旅标准")
    void testGetPoliciesByLevel_ShouldReturnLevelPolicies() {
        when(policyRepository.findByEmployeeLevelAndEffectiveDateLessThanEqualOrderByEffectiveDateDesc(
                eq(EmployeeLevel.STAFF),
                any(LocalDate.class)
        )).thenReturn(Arrays.asList(staffFlightPolicy, staffTrainPolicy));

        var result = policyService.getPoliciesByLevel(EmployeeLevel.STAFF);

        assertFalse(result.isEmpty());
        assertEquals(2, result.size());
        assertTrue(result.stream().allMatch(p -> p.getEmployeeLevel() == EmployeeLevel.STAFF));
    }

    @Test
    @DisplayName("测试创建差旅标准：缺少员工级别")
    void testCreatePolicy_MissingEmployeeLevel_ShouldThrow() {
        ReimbursementPolicy policy = ReimbursementPolicy.builder()
                .transportType(TransportType.FLIGHT)
                .build();

        BusinessException exception = assertThrows(BusinessException.class, () ->
            policyService.createPolicy(policy)
        );
        assertEquals("员工级别不能为空", exception.getMessage());
    }

    @Test
    @DisplayName("测试创建差旅标准：缺少交通类型")
    void testCreatePolicy_MissingTransportType_ShouldThrow() {
        ReimbursementPolicy policy = ReimbursementPolicy.builder()
                .employeeLevel(EmployeeLevel.STAFF)
                .build();

        BusinessException exception = assertThrows(BusinessException.class, () ->
            policyService.createPolicy(policy)
        );
        assertEquals("交通类型不能为空", exception.getMessage());
    }

    @Test
    @DisplayName("测试创建差旅标准：成功创建")
    void testCreatePolicy_ValidPolicy_ShouldSucceed() {
        ReimbursementPolicy policy = ReimbursementPolicy.builder()
                .employeeLevel(EmployeeLevel.STAFF)
                .transportType(TransportType.TAXI)
                .maxDailyAccommodation(new BigDecimal("300.00"))
                .maxDailyMeal(new BigDecimal("100.00"))
                .maxTransportAmount(new BigDecimal("200.00"))
                .perKmAllowance(BigDecimal.ZERO)
                .build();

        when(policyRepository.save(any(ReimbursementPolicy.class))).thenReturn(policy);

        var result = policyService.createPolicy(policy);

        assertNotNull(result);
        assertEquals(EmployeeLevel.STAFF, result.getEmployeeLevel());
        assertEquals(TransportType.TAXI, result.getTransportType());
    }

    @Test
    @DisplayName("测试更新差旅标准")
    void testUpdatePolicy_ShouldUpdateFields() {
        ReimbursementPolicy updatePolicy = ReimbursementPolicy.builder()
                .maxDailyAccommodation(new BigDecimal("400.00"))
                .maxDailyMeal(new BigDecimal("120.00"))
                .maxTransportAmount(new BigDecimal("2000.00"))
                .build();

        when(policyRepository.findById(1L)).thenReturn(Optional.of(staffFlightPolicy));
        when(policyRepository.save(any(ReimbursementPolicy.class))).thenAnswer(invocation -> invocation.getArgument(0));

        var result = policyService.updatePolicy(1L, updatePolicy);

        assertEquals(new BigDecimal("400.00"), result.getMaxDailyAccommodation());
        assertEquals(new BigDecimal("120.00"), result.getMaxDailyMeal());
        assertEquals(new BigDecimal("2000.00"), result.getMaxTransportAmount());
    }

    @Test
    @DisplayName("测试更新差旅标准：政策不存在")
    void testUpdatePolicy_NotFound_ShouldThrow() {
        ReimbursementPolicy updatePolicy = ReimbursementPolicy.builder().build();

        when(policyRepository.findById(999L)).thenReturn(Optional.empty());

        BusinessException exception = assertThrows(BusinessException.class, () ->
            policyService.updatePolicy(999L, updatePolicy)
        );
        assertEquals("政策不存在", exception.getMessage());
    }

    @Test
    @DisplayName("测试差旅标准按级别区分：普通员工 vs 经理")
    void testPolicyByLevel_StaffVsManager_ShouldHaveDifferentLimits() {
        assertTrue(managerFlightPolicy.getMaxDailyAccommodation()
                .compareTo(staffFlightPolicy.getMaxDailyAccommodation()) > 0);
        assertTrue(managerFlightPolicy.getMaxDailyMeal()
                .compareTo(staffFlightPolicy.getMaxDailyMeal()) > 0);
        assertTrue(managerFlightPolicy.getMaxTransportAmount()
                .compareTo(staffFlightPolicy.getMaxTransportAmount()) > 0);
    }

    @Test
    @DisplayName("测试差旅标准按级别区分：总监 vs 副总裁")
    void testPolicyByLevel_DirectorVsVP_ShouldHaveDifferentLimits() {
        assertTrue(vpFlightPolicy.getMaxDailyAccommodation()
                .compareTo(directorFlightPolicy.getMaxDailyAccommodation()) > 0);
        assertTrue(vpFlightPolicy.getMaxDailyMeal()
                .compareTo(directorFlightPolicy.getMaxDailyMeal()) > 0);
        assertTrue(vpFlightPolicy.getMaxTransportAmount()
                .compareTo(directorFlightPolicy.getMaxTransportAmount()) > 0);
    }

    @Test
    @DisplayName("测试初始化默认政策：政策已存在时不初始化")
    void testInitializeDefaultPolicies_ExistingPolicies_ShouldNotInitialize() {
        when(policyRepository.count()).thenReturn(5L);

        policyService.initializeDefaultPolicies();

        verify(policyRepository, never()).save(any(ReimbursementPolicy.class));
    }

    @Test
    @DisplayName("测试初始化默认政策：政策为空时初始化")
    void testInitializeDefaultPolicies_EmptyPolicies_ShouldInitialize() {
        when(policyRepository.count()).thenReturn(0L);
        when(policyRepository.save(any(ReimbursementPolicy.class))).thenAnswer(invocation -> invocation.getArgument(0));

        policyService.initializeDefaultPolicies();

        verify(policyRepository, atLeastOnce()).save(any(ReimbursementPolicy.class));
    }

    @Test
    @DisplayName("测试自驾补贴政策")
    void testSelfDrivePolicy_ShouldHavePerKmAllowance() {
        ReimbursementPolicy staffSelfDrivePolicy = ReimbursementPolicy.builder()
                .id(6L)
                .employeeLevel(EmployeeLevel.STAFF)
                .transportType(TransportType.SELF_DRIVE)
                .maxDailyAccommodation(new BigDecimal("300.00"))
                .maxDailyMeal(new BigDecimal("100.00"))
                .maxTransportAmount(BigDecimal.ZERO)
                .perKmAllowance(new BigDecimal("1.50"))
                .effectiveDate(LocalDate.now())
                .build();

        assertTrue(staffSelfDrivePolicy.getPerKmAllowance().compareTo(BigDecimal.ZERO) > 0);
        assertEquals(BigDecimal.ZERO, staffSelfDrivePolicy.getMaxTransportAmount());
    }
}
