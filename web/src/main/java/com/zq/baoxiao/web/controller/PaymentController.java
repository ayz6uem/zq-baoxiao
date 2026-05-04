package com.zq.baoxiao.web.controller;

import com.zq.baoxiao.common.dto.PaymentRequest;
import com.zq.baoxiao.common.entity.PaymentRecord;
import com.zq.baoxiao.service.service.PaymentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/expense")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class PaymentController {
    
    private final PaymentService paymentService;
    
    @PostMapping("/reports/{reportId}/payment")
    public ResponseEntity<Map<String, Object>> initiatePayment(
            @PathVariable Long reportId,
            @Valid @RequestBody PaymentRequest request) {
        PaymentRecord payment = paymentService.initiatePayment(reportId, request);
        return successResponse(payment);
    }
    
    @PostMapping("/reports/{reportId}/payment/mark-paid")
    public ResponseEntity<Map<String, Object>> markAsPaid(@PathVariable Long reportId) {
        PaymentRecord payment = paymentService.markAsPaid(reportId);
        return successResponse(payment);
    }
    
    @GetMapping("/reports/{reportId}/payment")
    public ResponseEntity<Map<String, Object>> getPaymentRecord(@PathVariable Long reportId) {
        PaymentRecord payment = paymentService.getPaymentRecord(reportId);
        return successResponse(payment);
    }
    
    private ResponseEntity<Map<String, Object>> successResponse(Object data) {
        Map<String, Object> body = new HashMap<>();
        body.put("success", true);
        body.put("data", data);
        return ResponseEntity.ok(body);
    }
}
