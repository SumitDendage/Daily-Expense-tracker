package io.github.sumitdendage.expensetracker.ui;

import io.github.sumitdendage.expensetracker.ui.components.DateFields;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class MoneyFormatTest {

    private static final String MINUS = "−";
    private final MoneyFormat eur = CurrencyOption.EUR.format();

    @Test
    void formatsWithGroupingAndTwoDecimals() {
        assertEquals("€1,234.50", eur.format(new BigDecimal("1234.5")));
        assertEquals(MINUS + "€45.00", eur.format(new BigDecimal("-45")));
        assertEquals("€0.01", eur.format(new BigDecimal("0.005")));
    }

    @Test
    void signedAlwaysShowsTheDirection() {
        assertEquals("+€80.00", eur.signed(new BigDecimal("80")));
        assertEquals(MINUS + "€0.99", eur.signed(new BigDecimal("-0.99")));
        assertEquals("€0.00", eur.signed(BigDecimal.ZERO));
    }

    @Test
    void roundedDropsTheCents() {
        assertEquals("€38,586", eur.rounded(new BigDecimal("38585.95")));
        assertEquals(MINUS + "€3", eur.rounded(new BigDecimal("-2.5")));
        assertEquals("€0", eur.rounded(new BigDecimal("-0.4")));
    }

    @Test
    void compactForChartAxes() {
        assertEquals("€950", eur.compact(950));
        assertEquals("€12.5k", eur.compact(12_500));
        assertEquals("€1.2M", eur.compact(1_234_567));
        assertEquals(MINUS + "€2k", eur.compact(-2_000));
    }

    @Test
    void currenciesWithoutCents() {
        assertEquals("¥1,235", CurrencyOption.JPY.format().format(new BigDecimal("1234.5")));
        assertEquals("CHF\u00A010.00", CurrencyOption.CHF.format().format(BigDecimal.TEN));
        assertEquals("CHF — Swiss franc (CHF)", CurrencyOption.CHF.toString());
    }

    @Test
    void unknownCurrencyCodeFallsBack() {
        assertEquals(CurrencyOption.INR, CurrencyOption.fromCode("inr", CurrencyOption.EUR));
        assertEquals(CurrencyOption.EUR, CurrencyOption.fromCode("XYZ", CurrencyOption.EUR));
        assertEquals(CurrencyOption.EUR, CurrencyOption.fromCode(null, CurrencyOption.EUR));
    }

    @Test
    void typedDatesAreReadDayFirst() {
        LocalDate expected = LocalDate.of(2026, 12, 8);
        assertEquals(expected, DateFields.parse("8 Dec 2026"));
        assertEquals(expected, DateFields.parse("8 december 2026"));
        assertEquals(expected, DateFields.parse("08/12/2026"));
        assertEquals(expected, DateFields.parse("8-12-2026"));
        assertEquals(expected, DateFields.parse("8.12.2026"));
        assertEquals(expected, DateFields.parse(" 2026-12-08 "));
        assertNull(DateFields.parse("  "));
        assertThrows(DateTimeParseException.class, () -> DateFields.parse("31/02/2026"));
        assertThrows(DateTimeParseException.class, () -> DateFields.parse("someday"));
    }
}
