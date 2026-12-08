package io.github.sumitdendage.expensetracker.model;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TransactionTest {

    private static final LocalDate DAY = LocalDate.of(2026, 3, 14);

    @Test
    void normalisesItsFields() {
        Transaction t = Transaction.create(" es91 2100\t0418 ", DAY, "  Rent;March\nflat  ", Category.HOUSING,
                new BigDecimal("-950.005"));
        assertEquals("ES9121000418", t.accountNumber());
        assertEquals("Rent,March flat", t.description());
        assertEquals(new BigDecimal("-950.01"), t.amount());
        assertEquals(TransactionType.EXPENSE, t.type());
        assertFalse(t.isCredit());
    }

    @Test
    void rejectsMissingValues() {
        assertThrows(IllegalArgumentException.class,
                () -> Transaction.create("ES1", DAY, "   ", Category.FOOD, BigDecimal.ONE));
        assertThrows(IllegalArgumentException.class,
                () -> Transaction.create(" ; ", DAY, "Lunch", Category.FOOD, BigDecimal.ONE));
        assertThrows(NullPointerException.class,
                () -> Transaction.create("ES1", null, "Lunch", Category.FOOD, BigDecimal.ONE));
    }

    @Test
    void reversalCancelsTheOriginal() {
        Transaction salary = Transaction.create("ES1", DAY, "Salary", Category.SALARY, new BigDecimal("2500"));
        Transaction reversal = salary.reversal(DAY.plusDays(2));

        assertTrue(reversal.isReversal());
        assertFalse(salary.isReversal());
        assertEquals("Canceled: Salary", reversal.description());
        assertEquals(new BigDecimal("-2500.00"), reversal.amount());
        assertEquals(Category.SALARY, reversal.category());
        assertEquals(TransactionType.INCOME, reversal.type());
        assertEquals(DAY.plusDays(2), reversal.date());
        assertNotEquals(salary.id(), reversal.id());
    }

    @Test
    void matchesDescriptionCategoryAndAmount() {
        Transaction t = Transaction.create("ES1", DAY, "Coffee with Ana", Category.FOOD, new BigDecimal("-4.50"));
        assertTrue(t.matches(""));
        assertTrue(t.matches("coffee"));
        assertTrue(t.matches("dining"));
        assertTrue(t.matches("4.5"));
        assertFalse(t.matches("rent"));
    }

    @Test
    void accountHelpers() {
        Account account = new Account("es91 2100 0418 4502 0005 1332", "  pepa   ruiz ");
        assertEquals("ES9121000418450200051332", account.number());
        assertEquals("pepa   ruiz", account.owner());
        assertEquals("•••• 1332", account.maskedNumber());
        assertEquals("ES91 2100 0418 4502 0005 1332", account.groupedNumber());
        assertEquals("PR", account.initials());
    }
}
