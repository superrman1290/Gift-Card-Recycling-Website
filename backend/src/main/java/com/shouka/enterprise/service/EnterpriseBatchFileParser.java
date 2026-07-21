package com.shouka.enterprise.service;

import com.shouka.common.exception.BusinessException;
import com.shouka.common.exception.ErrorCode;
import com.shouka.enterprise.dto.EnterpriseDtos.BatchCardRequest;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.springframework.stereotype.Service;

@Service
public class EnterpriseBatchFileParser {
    public List<BatchCardRequest> parse(String filename, byte[] content) {
        if (content.length == 0) throw new BusinessException(ErrorCode.BAD_REQUEST, "上传文件不能为空");
        if (content.length > 2_000_000) throw new BusinessException(ErrorCode.BAD_REQUEST, "上传文件不能超过 2MB");
        String lower = filename == null ? "" : filename.toLowerCase(Locale.ROOT);
        try {
            List<BatchCardRequest> rows = lower.endsWith(".csv") ? parseCsv(content)
                    : lower.endsWith(".xlsx") || lower.endsWith(".xls") ? parseWorkbook(content)
                    : throwUnsupported();
            if (rows.isEmpty()) throw new BusinessException(ErrorCode.BAD_REQUEST, "文件中没有卡券数据");
            if (rows.size() > 1000) throw new BusinessException(ErrorCode.BAD_REQUEST, "单个批次最多 1000 张卡券");
            return rows;
        } catch (BusinessException exception) {
            throw exception;
        } catch (Exception exception) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "文件格式无法解析");
        }
    }

    private List<BatchCardRequest> parseCsv(byte[] content) throws IOException {
        CSVFormat format = CSVFormat.DEFAULT.builder()
                .setHeader("cardProductCode", "cardNo", "cardPassword", "faceValue")
                .setSkipHeaderRecord(true).setTrim(true).get();
        try (CSVParser parser = format.parse(new InputStreamReader(
                new ByteArrayInputStream(content), StandardCharsets.UTF_8))) {
            List<BatchCardRequest> rows = new ArrayList<>();
            for (CSVRecord record : parser) {
                rows.add(row(record.get(0), record.get(1), record.get(2), record.get(3)));
            }
            return rows;
        }
    }

    private List<BatchCardRequest> parseWorkbook(byte[] content) throws IOException {
        try (Workbook workbook = WorkbookFactory.create(new ByteArrayInputStream(content))) {
            Sheet sheet = workbook.getSheetAt(0);
            DataFormatter formatter = new DataFormatter(Locale.ROOT);
            List<BatchCardRequest> rows = new ArrayList<>();
            for (int index = 1; index <= sheet.getLastRowNum(); index++) {
                Row source = sheet.getRow(index);
                if (source == null) continue;
                String product = formatter.formatCellValue(source.getCell(0)).trim();
                String cardNo = formatter.formatCellValue(source.getCell(1)).trim();
                String password = formatter.formatCellValue(source.getCell(2)).trim();
                String faceValue = formatter.formatCellValue(source.getCell(3)).trim();
                if (product.isEmpty() && cardNo.isEmpty() && password.isEmpty() && faceValue.isEmpty()) continue;
                rows.add(row(product, cardNo, password, faceValue));
            }
            return rows;
        }
    }

    private BatchCardRequest row(String product, String cardNo, String password, String faceValue) {
        try {
            return new BatchCardRequest(product, cardNo, password, new BigDecimal(faceValue));
        } catch (NumberFormatException exception) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "文件中存在无效面值");
        }
    }

    private List<BatchCardRequest> throwUnsupported() {
        throw new BusinessException(ErrorCode.BAD_REQUEST, "仅支持 CSV、XLS 和 XLSX 文件");
    }
}
