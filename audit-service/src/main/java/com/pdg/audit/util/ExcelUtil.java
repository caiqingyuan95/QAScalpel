package com.pdg.audit.util;

import com.pdg.audit.model.TestCase;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.io.FileInputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public class ExcelUtil {

    /**
     * 解析 Excel 测试用例文件。
     * 列映射：Col0=用例ID, Col1=页面, Col2=目标组件/关键词, Col3=验证规则, Col4=完整描述
     */
    public static List<TestCase> parse(String excelPath) throws IOException {
        List<TestCase> cases = new ArrayList<>();

        try (FileInputStream fis = new FileInputStream(excelPath);
             Workbook workbook = new XSSFWorkbook(fis)) {

            Sheet sheet = workbook.getSheetAt(0);
            for (int i = 1; i <= sheet.getLastRowNum(); i++) { // 跳过表头
                Row row = sheet.getRow(i);
                if (row == null) continue;

                TestCase tc = new TestCase();
                tc.setId(getCellString(row, 0));
                tc.setPage(getCellString(row, 1));
                tc.setTargetComponent(getCellString(row, 2));
                tc.setRule(getCellString(row, 3));
                tc.setFullDescription(getCellString(row, 4));

                // 跳过空行
                if (tc.getId() == null || tc.getId().isBlank()) continue;

                cases.add(tc);
            }
        }
        return cases;
    }

    private static String getCellString(Row row, int colIndex) {
        Cell cell = row.getCell(colIndex);
        if (cell == null) return "";
        return switch (cell.getCellType()) {
            case STRING -> cell.getStringCellValue();
            case NUMERIC -> String.valueOf((long) cell.getNumericCellValue());
            case BOOLEAN -> String.valueOf(cell.getBooleanCellValue());
            default -> "";
        };
    }
}
