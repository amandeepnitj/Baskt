package com.avee.baskt.inventory.upload;

import com.avee.baskt.common.BadRequestException;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.*;

class CsvParserTest {

    private final CsvParser parser = new CsvParser();

    private ByteArrayInputStream in(String s) {
        return new ByteArrayInputStream(s.getBytes(java.nio.charset.StandardCharsets.UTF_8));
    }

    @Test
    void parsesValidFile() {
        var rows = parser.parse(in("productId,price,inStock\n1,4.99,true\n2,10.00,false\n"));
        assertThat(rows).hasSize(2);
        assertThat(rows.get(0).lineNumber()).isEqualTo(2);
        assertThat(rows.get(0).productId()).isEqualTo(1L);
        assertThat(rows.get(0).price()).isEqualByComparingTo(new BigDecimal("4.99"));
        assertThat(rows.get(0).inStock()).isTrue();
        assertThat(rows.get(1).inStock()).isFalse();
    }

    @Test
    void rejectsBadHeader() {
        assertThatThrownBy(() -> parser.parse(in("id,cost,stock\n1,1.00,true\n")))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("header");
    }

    @Test
    void rejectsNegativePrice() {
        assertThatThrownBy(() -> parser.parse(in("productId,price,inStock\n1,-1.00,true\n")))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Line 2");
    }

    @Test
    void rejectsTooManyDecimals() {
        assertThatThrownBy(() -> parser.parse(in("productId,price,inStock\n1,1.999,true\n")))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("decimal");
    }

    @Test
    void rejectsBadInStock() {
        assertThatThrownBy(() -> parser.parse(in("productId,price,inStock\n1,1.00,maybe\n")))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("inStock");
    }
}