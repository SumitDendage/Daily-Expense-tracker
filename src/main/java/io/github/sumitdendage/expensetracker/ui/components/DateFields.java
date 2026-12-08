package io.github.sumitdendage.expensetracker.ui.components;

import javafx.scene.control.DatePicker;
import javafx.util.StringConverter;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeFormatterBuilder;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.List;
import java.util.Locale;

/**
 * Date pickers that show an unambiguous date ({@code 8 Dec 2026}) whatever the system locale, and that
 * accept the common ways of typing one: {@code 8 Dec 2026}, {@code 8/12/2026} (day first, as in the data
 * files) and {@code 2026-12-08}.
 */
public final class DateFields {

    private static final DateTimeFormatter DISPLAY = DateTimeFormatter.ofPattern("d MMM uuuu", Locale.ENGLISH);
    private static final List<DateTimeFormatter> INPUTS = List.of(
            input("d MMM uuuu"), input("d MMMM uuuu"), input("d/M/uuuu"), input("d-M-uuuu"), input("d.M.uuuu"),
            DateTimeFormatter.ISO_LOCAL_DATE);

    private static final StringConverter<LocalDate> CONVERTER = new StringConverter<>() {
        @Override
        public String toString(LocalDate date) {
            return date == null ? "" : DISPLAY.format(date);
        }

        @Override
        public LocalDate fromString(String text) {
            return parse(text);
        }
    };

    private DateFields() {
    }

    /** Strict, so "31/2/2026" is refused instead of quietly becoming 28 February. */
    private static DateTimeFormatter input(String pattern) {
        return new DateTimeFormatterBuilder().parseCaseInsensitive().appendPattern(pattern)
                .toFormatter(Locale.ENGLISH).withResolverStyle(ResolverStyle.STRICT);
    }

    public static DatePicker configure(DatePicker picker) {
        picker.setConverter(CONVERTER);
        return picker;
    }

    /**
     * Reads a typed date. Blank text means no date.
     *
     * @throws DateTimeParseException if the text is not a date in any of the accepted forms
     */
    public static LocalDate parse(String text) {
        if (text == null || text.isBlank()) {
            return null;
        }
        String trimmed = text.strip();
        for (DateTimeFormatter format : INPUTS) {
            try {
                return LocalDate.parse(trimmed, format);
            } catch (DateTimeParseException ignored) {
                // try the next form
            }
        }
        throw new DateTimeParseException("Not a date: " + trimmed, trimmed, 0);
    }
}
