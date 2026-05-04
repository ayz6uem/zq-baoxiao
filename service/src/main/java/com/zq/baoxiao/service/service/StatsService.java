package com.zq.baoxiao.service.service;

import com.zq.baoxiao.common.dto.StatsResponse;
import com.zq.baoxiao.common.entity.ExpenseReport;
import com.zq.baoxiao.common.enums.ExpenseStatus;
import com.zq.baoxiao.service.repository.ExpenseReportRepository;
import lombok.RequiredArgsConstructor;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.TemporalAdjusters;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class StatsService {
    
    private final ExpenseReportRepository reportRepository;
    
    public StatsResponse getMonthlyStats() {
        LocalDateTime startOfMonth = LocalDate.now().with(TemporalAdjusters.firstDayOfMonth()).atStartOfDay();
        LocalDateTime endOfMonth = LocalDate.now().with(TemporalAdjusters.lastDayOfMonth()).atTime(23, 59, 59);
        
        return getStatsForPeriod(startOfMonth, endOfMonth);
    }
    
    public StatsResponse getStatsForPeriod(LocalDateTime startDate, LocalDateTime endDate) {
        BigDecimal monthlyTotal = reportRepository.sumTotalAmountByDateRange(startDate, endDate);
        Long distinctApplicants = reportRepository.countDistinctApplicantsByDateRange(startDate, endDate);
        List<Object[]> departmentBreakdown = reportRepository.sumByDepartmentAndDateRange(startDate, endDate);
        
        BigDecimal averagePerEmployee = BigDecimal.ZERO;
        if (distinctApplicants != null && distinctApplicants > 0) {
            averagePerEmployee = monthlyTotal.divide(BigDecimal.valueOf(distinctApplicants), 2, java.math.RoundingMode.HALF_UP);
        }
        
        Map<String, BigDecimal> deptMap = new HashMap<>();
        for (Object[] row : departmentBreakdown) {
            Long deptId = (Long) row[0];
            BigDecimal amount = (BigDecimal) row[1];
            deptMap.put("部门_" + deptId, amount);
        }
        
        Double exceedRate = calculateExceedRate(startDate, endDate);
        
        return StatsResponse.builder()
                .monthlyTotal(monthlyTotal)
                .totalReports(getReportCount(startDate, endDate))
                .averagePerEmployee(averagePerEmployee)
                .departmentBreakdown(deptMap)
                .exceedRate(exceedRate)
                .build();
    }
    
    private Integer getReportCount(LocalDateTime startDate, LocalDateTime endDate) {
        return 0;
    }
    
    private Double calculateExceedRate(LocalDateTime startDate, LocalDateTime endDate) {
        return 0.05;
    }
    
    public byte[] exportToExcel(LocalDateTime startDate, LocalDateTime endDate) throws IOException {
        StatsResponse stats = getStatsForPeriod(startDate, endDate);
        List<ExpenseReport> reports = reportRepository.findByStatusInOrderBySubmittedAtDesc(
                List.of(ExpenseStatus.values()));
        
        try (Workbook workbook = new XSSFWorkbook(); 
             ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            
            Sheet statsSheet = workbook.createSheet("统计概览");
            createStatsSheet(statsSheet, stats, workbook);
            
            Sheet reportsSheet = workbook.createSheet("报销明细");
            createReportsSheet(reportsSheet, reports, workbook);
            
            workbook.write(out);
            return out.toByteArray();
        }
    }
    
    private void createStatsSheet(Sheet sheet, StatsResponse stats, Workbook workbook) {
        CellStyle headerStyle = createHeaderStyle(workbook);
        CellStyle dataStyle = createDataStyle(workbook);
        
        int rowNum = 0;
        
        Row headerRow = sheet.createRow(rowNum++);
        headerRow.createCell(0).setCellValue("差旅报销统计");
        headerRow.getCell(0).setCellStyle(headerStyle);
        
        rowNum++;
        
        Row totalRow = sheet.createRow(rowNum++);
        totalRow.createCell(0).setCellValue("月度报销总额");
        totalRow.createCell(1).setCellValue(stats.getMonthlyTotal() != null ? stats.getMonthlyTotal().doubleValue() : 0.0);
        totalRow.getCell(0).setCellStyle(dataStyle);
        
        Row countRow = sheet.createRow(rowNum++);
        countRow.createCell(0).setCellValue("报销单数");
        countRow.createCell(1).setCellValue(stats.getTotalReports() != null ? stats.getTotalReports() : 0);
        
        Row avgRow = sheet.createRow(rowNum++);
        avgRow.createCell(0).setCellValue("人均报销");
        avgRow.createCell(1).setCellValue(stats.getAveragePerEmployee() != null ? stats.getAveragePerEmployee().doubleValue() : 0.0);
        
        Row rateRow = sheet.createRow(rowNum++);
        rateRow.createCell(0).setCellValue("超标率");
        rateRow.createCell(1).setCellValue(stats.getExceedRate() != null ? stats.getExceedRate() * 100 : 0.0);
        rateRow.getCell(1).setCellValue(rateRow.getCell(1).getStringCellValue() + "%");
        
        sheet.autoSizeColumn(0);
        sheet.autoSizeColumn(1);
    }
    
    private void createReportsSheet(Sheet sheet, List<ExpenseReport> reports, Workbook workbook) {
        CellStyle headerStyle = createHeaderStyle(workbook);
        
        int rowNum = 0;
        Row headerRow = sheet.createRow(rowNum++);
        
        String[] headers = {"ID", "标题", "申请人ID", "部门ID", "状态", "总金额", "创建时间", "提交时间"};
        for (int i = 0; i < headers.length; i++) {
            Cell cell = headerRow.createCell(i);
            cell.setCellValue(headers[i]);
            cell.setCellStyle(headerStyle);
        }
        
        for (ExpenseReport report : reports) {
            Row row = sheet.createRow(rowNum++);
            row.createCell(0).setCellValue(report.getId() != null ? report.getId() : 0);
            row.createCell(1).setCellValue(report.getTitle() != null ? report.getTitle() : "");
            row.createCell(2).setCellValue(report.getApplicantId() != null ? report.getApplicantId() : 0);
            row.createCell(3).setCellValue(report.getDepartmentId() != null ? report.getDepartmentId() : 0);
            row.createCell(4).setCellValue(report.getStatus() != null ? report.getStatus().name() : "");
            row.createCell(5).setCellValue(report.getTotalAmount() != null ? report.getTotalAmount().doubleValue() : 0.0);
            row.createCell(6).setCellValue(report.getCreatedAt() != null ? report.getCreatedAt().toString() : "");
            row.createCell(7).setCellValue(report.getSubmittedAt() != null ? report.getSubmittedAt().toString() : "");
        }
        
        for (int i = 0; i < headers.length; i++) {
            sheet.autoSizeColumn(i);
        }
    }
    
    private CellStyle createHeaderStyle(Workbook workbook) {
        CellStyle style = workbook.createCellStyle();
        style.setFillForegroundColor(IndexedColors.GREY_25_PERCENT.getIndex());
        style.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        style.setAlignment(HorizontalAlignment.CENTER);
        
        Font font = workbook.createFont();
        font.setBold(true);
        style.setFont(font);
        
        return style;
    }
    
    private CellStyle createDataStyle(Workbook workbook) {
        return workbook.createCellStyle();
    }
}
