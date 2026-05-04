package com.zq.baoxiao.web.controller;

import com.zq.baoxiao.common.dto.StatsResponse;
import com.zq.baoxiao.service.service.StatsService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/expense/stats")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class StatsController {
    
    private final StatsService statsService;
    
    @GetMapping
    public ResponseEntity<Map<String, Object>> getMonthlyStats() {
        StatsResponse stats = statsService.getMonthlyStats();
        return successResponse(stats);
    }
    
    @GetMapping("/period")
    public ResponseEntity<Map<String, Object>> getStatsForPeriod(
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate) {
        
        LocalDateTime start = startDate != null ? 
                LocalDate.parse(startDate).atStartOfDay() : 
                LocalDate.now().withDayOfMonth(1).atStartOfDay();
        
        LocalDateTime end = endDate != null ? 
                LocalDate.parse(endDate).atTime(LocalTime.MAX) : 
                LocalDate.now().atTime(LocalTime.MAX);
        
        StatsResponse stats = statsService.getStatsForPeriod(start, end);
        return successResponse(stats);
    }
    
    @GetMapping("/export")
    public ResponseEntity<byte[]> exportToExcel(
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate) throws IOException {
        
        LocalDateTime start = startDate != null ? 
                LocalDate.parse(startDate).atStartOfDay() : 
                LocalDate.now().withDayOfMonth(1).atStartOfDay();
        
        LocalDateTime end = endDate != null ? 
                LocalDate.parse(endDate).atTime(LocalTime.MAX) : 
                LocalDate.now().atTime(LocalTime.MAX);
        
        byte[] excelBytes = statsService.exportToExcel(start, end);
        
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=expense-stats.xlsx")
                .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .body(excelBytes);
    }
    
    private ResponseEntity<Map<String, Object>> successResponse(Object data) {
        Map<String, Object> body = new HashMap<>();
        body.put("success", true);
        body.put("data", data);
        return ResponseEntity.ok(body);
    }
}
