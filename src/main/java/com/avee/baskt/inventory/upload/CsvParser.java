package com.avee.baskt.inventory.upload;

import com.avee.baskt.common.BadRequestException;
import org.springframework.stereotype.Component;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

@Component
public class CsvParser {

    public static final int MAX_ROWS = 5000;

    /** Expected header, in order: productId,price,inStock */
    public List<CsvRow> parse(InputStream in) {
        List<CsvRow> rows = new ArrayList<>();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
            String header = reader.readLine();
            if (header == null || !header.replace(" ", "").equalsIgnoreCase("productId,price,inStock")) {
                throw new BadRequestException("CSV header must be: productId,price,inStock");
            }
            String line;
            int lineNumber = 1;
            while ((line = reader.readLine()) != null) {
                lineNumber++;
                if (line.isBlank()) continue;
                if (rows.size() >= MAX_ROWS) {
                    throw new BadRequestException("CSV exceeds maximum of " + MAX_ROWS + " rows");
                }
                rows.add(parseLine(lineNumber, line));
            }
            return rows;
        } catch (IOException e) {
            throw new BadRequestException("Could not read CSV: " + e.getMessage());
        }
    }

    private CsvRow parseLine(int lineNumber, String line) {
        String[] cells = line.split(",", -1);
        if (cells.length != 3) {
            throw new BadRequestException("Line " + lineNumber + ": expected 3 columns, got " + cells.length);
        }
        long productId;
        BigDecimal price;
        boolean inStock;
        try {
            productId = Long.parseLong(cells[0].trim());
        } catch (NumberFormatException e) {
            throw new BadRequestException("Line " + lineNumber + ": invalid productId '" + cells[0].trim() + "'");
        }
        try {
            price = new BigDecimal(cells[1].trim());
        } catch (NumberFormatException e) {
            throw new BadRequestException("Line " + lineNumber + ": invalid price '" + cells[1].trim() + "'");
        }
        String stockCell = cells[2].trim().toLowerCase();
        if (!stockCell.equals("true") && !stockCell.equals("false")) {
            throw new BadRequestException("Line " + lineNumber + ": inStock must be true or false");
        }
        inStock = Boolean.parseBoolean(stockCell);
        if (price.signum() < 0) {
            throw new BadRequestException("Line " + lineNumber + ": price must be >= 0");
        }
        if (price.scale() > 2) {
            throw new BadRequestException("Line " + lineNumber + ": price has more than 2 decimal places");
        }
        return new CsvRow(lineNumber, productId, price, inStock);
    }
}