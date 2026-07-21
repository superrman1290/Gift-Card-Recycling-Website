package com.shouka.enterprise.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;

class EnterpriseBatchFileParserTest {
    private final EnterpriseBatchFileParser parser = new EnterpriseBatchFileParser();

    @Test
    void parsesCsvAndExcelUsingTheSameColumns() throws Exception {
        String csv = "cardProductCode,cardNo,cardPassword,faceValue\n"
                + "JD_ECARD,6214000012345678,ABCD-EFGH,100.00\n";
        var csvRows = parser.parse("batch.csv", csv.getBytes(StandardCharsets.UTF_8));

        ByteArrayOutputStream output = new ByteArrayOutputStream();
        try (XSSFWorkbook workbook = new XSSFWorkbook()) {
            var sheet = workbook.createSheet("cards");
            var header = sheet.createRow(0);
            header.createCell(0).setCellValue("cardProductCode");
            header.createCell(1).setCellValue("cardNo");
            header.createCell(2).setCellValue("cardPassword");
            header.createCell(3).setCellValue("faceValue");
            var row = sheet.createRow(1);
            row.createCell(0).setCellValue("JD_ECARD");
            row.createCell(1).setCellValue("6214000012345678");
            row.createCell(2).setCellValue("ABCD-EFGH");
            row.createCell(3).setCellValue(100);
            workbook.write(output);
        }
        var excelRows = parser.parse("batch.xlsx", output.toByteArray());

        assertThat(csvRows).hasSize(1);
        assertThat(excelRows).hasSize(1);
        assertThat(csvRows.get(0).cardProductCode()).isEqualTo(excelRows.get(0).cardProductCode());
        assertThat(excelRows.get(0).faceValue()).isEqualByComparingTo("100.00");
    }
}
