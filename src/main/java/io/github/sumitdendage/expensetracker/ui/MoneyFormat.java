package io.github.sumitdendage.expensetracker.ui;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;

/** Formats amounts for display, e.g. {@code €1,234.50}, {@code +€80.00}, {@code −€45.00} or {@code €12.5k}. */
public final class MoneyFormat {

    /** A real minus sign, which lines up with "+" and reads better than a hyphen. */
    private static final String MINUS = "−";

    private final CurrencyOption currency;
    private final DecimalFormat full;
    private final DecimalFormat whole = new DecimalFormat("#,##0", DecimalFormatSymbols.getInstance(Locale.US));
    private final DecimalFormat compact = new DecimalFormat("0.#", DecimalFormatSymbols.getInstance(Locale.US));

    MoneyFormat(CurrencyOption currency) {
        this.currency = currency;
        this.full = new DecimalFormat(currency.decimals() == 0 ? "#,##0" : "#,##0.00",
                DecimalFormatSymbols.getInstance(Locale.US));
        this.full.setRoundingMode(RoundingMode.HALF_UP);
        this.compact.setRoundingMode(RoundingMode.HALF_UP);
    }

    public String symbol() {
        return currency.symbol();
    }

    /** {@code €1,234.50}; negative amounts get a leading minus. */
    public String format(BigDecimal amount) {
        String body = currency.symbol() + full.format(amount.abs());
        return amount.signum() < 0 ? MINUS + body : body;
    }

    public String format(double amount) {
        return format(BigDecimal.valueOf(amount));
    }

    /** Rounded to whole units for tight spaces, e.g. {@code €38,586}. */
    public String rounded(BigDecimal amount) {
        String body = currency.symbol() + whole.format(amount.abs().setScale(0, RoundingMode.HALF_UP));
        return amount.signum() < 0 && amount.abs().compareTo(new BigDecimal("0.5")) >= 0 ? MINUS + body : body;
    }

    /** Always shows the sign: {@code +€80.00} or {@code −€45.00}. */
    public String signed(BigDecimal amount) {
        String body = currency.symbol() + full.format(amount.abs());
        if (amount.signum() == 0) {
            return body;
        }
        return (amount.signum() < 0 ? MINUS : "+") + body;
    }

    /** Short form for chart axes: {@code €950}, {@code €12.5k}, {@code €1.2M}. */
    public String compact(double amount) {
        double abs = Math.abs(amount);
        String body;
        if (abs >= 1_000_000) {
            body = compact.format(abs / 1_000_000) + "M";
        } else if (abs >= 1_000) {
            body = compact.format(abs / 1_000) + "k";
        } else {
            body = new DecimalFormat("0").format(abs);
        }
        return (amount < 0 ? MINUS : "") + currency.symbol() + body;
    }
}
