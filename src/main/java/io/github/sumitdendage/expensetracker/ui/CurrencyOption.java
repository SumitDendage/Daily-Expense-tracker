package io.github.sumitdendage.expensetracker.ui;

import java.util.Arrays;
import java.util.Currency;
import java.util.Locale;

/** Currencies amounts can be displayed in. Only the symbol changes; stored amounts are not converted. */
public enum CurrencyOption {
    EUR("€", "Euro", 2),
    USD("$", "US dollar", 2),
    GBP("£", "British pound", 2),
    INR("₹", "Indian rupee", 2),
    JPY("¥", "Japanese yen", 0),
    AUD("A$", "Australian dollar", 2),
    CAD("C$", "Canadian dollar", 2),
    CHF("CHF\u00A0", "Swiss franc", 2); // a no-break space keeps "CHF 10.00" on one line

    private final String symbol;
    private final String displayName;
    private final int decimals;
    private MoneyFormat format;

    CurrencyOption(String symbol, String displayName, int decimals) {
        this.symbol = symbol;
        this.displayName = displayName;
        this.decimals = decimals;
    }

    public String symbol() {
        return symbol;
    }

    public int decimals() {
        return decimals;
    }

    /** The shared formatter for this currency (UI thread only). */
    public MoneyFormat format() {
        if (format == null) {
            format = new MoneyFormat(this);
        }
        return format;
    }

    public static CurrencyOption fromCode(String code, CurrencyOption fallback) {
        return Arrays.stream(values()).filter(c -> c.name().equalsIgnoreCase(code)).findFirst().orElse(fallback);
    }

    /** The currency of the system locale if it is offered, otherwise the euro used by the original app. */
    public static CurrencyOption systemDefault() {
        try {
            return fromCode(Currency.getInstance(Locale.getDefault()).getCurrencyCode(), EUR);
        } catch (IllegalArgumentException | NullPointerException e) {
            return EUR;
        }
    }

    @Override
    public String toString() {
        return name() + " — " + displayName + " (" + symbol.replace('\u00A0', ' ').strip() + ")";
    }
}
