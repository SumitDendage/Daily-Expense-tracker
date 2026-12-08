package io.github.sumitdendage.expensetracker.model;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CategoryTest {

    @ParameterizedTest(name = "\"{0}\" as {1} -> {2}")
    @CsvSource({
            "Monthly salary,         INCOME,  SALARY",
            "Invoice 42 for client,  INCOME,  FREELANCE",
            "Stock dividends,        INCOME,  INVESTMENTS",
            "Uber to the airport,    EXPENSE, TRANSPORT",
            "Netflix subscription,   EXPENSE, ENTERTAINMENT",
            "Grocery store,          EXPENSE, FOOD",
            "Apartment rent,         EXPENSE, HOUSING",
            "Mobile phone bill,      EXPENSE, BILLS",
            "Weekend movies,         EXPENSE, ENTERTAINMENT",
            "Something unusual,      EXPENSE, OTHER_EXPENSE",
            "Found on the street,    INCOME,  OTHER_INCOME",
    })
    void guessesFromKeywords(String description, TransactionType type, Category expected) {
        assertEquals(expected, Category.guess(description, type));
    }

    @Test
    void matchesWholeWordsOnly() {
        // "business" contains "bus", "rented" is not "rent", "trainer" is not "train"
        assertEquals(Category.OTHER_EXPENSE, Category.guess("Business meeting", TransactionType.EXPENSE));
        assertEquals(Category.FOOD, Category.guess("Business lunch", TransactionType.EXPENSE));
        assertEquals(Category.OTHER_EXPENSE, Category.guess("Personal trainer", TransactionType.EXPENSE));
    }

    @Test
    void onlySuggestsCategoriesOfTheRequestedType() {
        assertEquals(Category.GIFTS_REFUNDS, Category.guess("Refund for shoes", TransactionType.INCOME));
        assertEquals(Category.SHOPPING, Category.guess("Refund for shoes", TransactionType.EXPENSE));
    }

    @Test
    void ignoresTheReversalPrefix() {
        assertEquals(Category.FOOD, Category.guess(Transaction.REVERSAL_PREFIX + "Pizza night", TransactionType.EXPENSE));
        assertEquals(Category.OTHER_EXPENSE, Category.guess(null, TransactionType.EXPENSE));
    }

    @Test
    void parsesConstantNamesAndLabels() {
        assertEquals(Optional.of(Category.FOOD), Category.parse("FOOD"));
        assertEquals(Optional.of(Category.FOOD), Category.parse(" food "));
        assertEquals(Optional.of(Category.BILLS), Category.parse("Bills & utilities"));
        assertEquals(Optional.empty(), Category.parse("NOT_A_CATEGORY"));
        assertEquals(Optional.empty(), Category.parse("  "));
        assertEquals(Optional.empty(), Category.parse(null));
    }

    @Test
    void everyCategoryBelongsToExactlyOneType() {
        List<Category> all = new ArrayList<>(Category.forType(TransactionType.INCOME));
        all.addAll(Category.forType(TransactionType.EXPENSE));
        assertEquals(List.of(Category.values()), all);
        assertTrue(Category.forType(TransactionType.INCOME).contains(Category.other(TransactionType.INCOME)));
        assertTrue(Category.forType(TransactionType.EXPENSE).contains(Category.other(TransactionType.EXPENSE)));
    }

    @Test
    void coloursAreHexAndDistinct() {
        for (Category category : Category.values()) {
            assertTrue(category.color().matches("#[0-9A-F]{6}"), category + " " + category.color());
        }
        for (TransactionType type : TransactionType.values()) {
            List<Category> sameType = Category.forType(type);
            assertEquals(sameType.size(), sameType.stream().map(Category::color).distinct().count(),
                    type + " categories share a colour");
        }
    }
}
