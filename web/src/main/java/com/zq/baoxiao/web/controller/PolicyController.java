package com.zq.baoxiao.web.controller;

import com.zq.baoxiao.common.entity.ReimbursementPolicy;
import com.zq.baoxiao.common.enums.EmployeeLevel;
import com.zq.baoxiao.common.enums.TransportType;
import com.zq.baoxiao.service.service.PolicyService;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/expense/policies")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class PolicyController {
    
    private final PolicyService policyService;
    
    @PostConstruct
    public void init() {
        policyService.initializeDefaultPolicies();
    }
    
    @GetMapping
    public ResponseEntity<Map<String, Object>> getAllPolicies() {
        List<ReimbursementPolicy> policies = policyService.getAllPolicies();
        return successResponse(policies);
    }
    
    @GetMapping("/level/{level}")
    public ResponseEntity<Map<String, Object>> getPoliciesByLevel(@PathVariable EmployeeLevel level) {
        List<ReimbursementPolicy> policies = policyService.getPoliciesByLevel(level);
        return successResponse(policies);
    }
    
    @GetMapping("/latest")
    public ResponseEntity<Map<String, Object>> getLatestPolicy(
            @RequestParam EmployeeLevel level,
            @RequestParam TransportType type) {
        Optional<ReimbursementPolicy> policy = policyService.getLatestPolicy(level, type);
        return successResponse(policy.orElse(null));
    }
    
    @PostMapping
    public ResponseEntity<Map<String, Object>> createPolicy(@RequestBody ReimbursementPolicy policy) {
        ReimbursementPolicy created = policyService.createPolicy(policy);
        return successResponse(created);
    }
    
    @PutMapping("/{id}")
    public ResponseEntity<Map<String, Object>> updatePolicy(
            @PathVariable Long id,
            @RequestBody ReimbursementPolicy policy) {
        ReimbursementPolicy updated = policyService.updatePolicy(id, policy);
        return successResponse(updated);
    }
    
    private ResponseEntity<Map<String, Object>> successResponse(Object data) {
        Map<String, Object> body = new HashMap<>();
        body.put("success", true);
        body.put("data", data);
        return ResponseEntity.ok(body);
    }
}
