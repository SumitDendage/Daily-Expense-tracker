# Daily Expense Tracker (JavaFX)

A desktop app for tracking money in and out across several accounts. Record dated income and expense transactions, filter them, see the running balance, and compare income against spending with pie charts. Built as my graduation project.

![Java](https://img.shields.io/badge/Java-8+-ED8B00?logo=openjdk&logoColor=white)
![JavaFX](https://img.shields.io/badge/JavaFX-FXML-1E88E5)
[![CI](https://github.com/SumitDendage/Daily-Expense-tracker/actions/workflows/ci.yml/badge.svg)](https://github.com/SumitDendage/Daily-Expense-tracker/actions/workflows/ci.yml)
[![License: MIT](https://img.shields.io/badge/License-MIT-yellow.svg)](LICENSE)

## Features

- **Multiple accounts** – add accounts (account number + owner) and switch between them.
- **Transactions** – add dated entries with a description and a positive (income) or negative (expense) amount, shown in a sortable table.
- **Filters** – narrow the table by date, description, amount, or show only income or only expenses.
- **Balance** – running total for the selected account.
- **Charts** – side-by-side *Income* and *Expenses* pie charts, grouped by transaction description.
- **Local storage** – data is saved to plain text files (`accounts.txt`, `transactions.txt`) next to the app, so nothing needs a database.

## Architecture

```text
src/bankaccountsfx/
├── BankAccountsFX.java            # JavaFX Application entry point
├── FXMLDocument.fxml              # UI layout (forms, table, combo boxes, pie charts)
├── FXMLDocumentController.java    # event handling, filters, totals, charts
├── model/
│   ├── Account.java
│   └── Transaction.java
└── utils/
    ├── FileUtils.java             # load/save accounts and transactions
    └── MessageUtils.java          # dialogs
```

The app follows the standard JavaFX **MVC** split: FXML view, a controller, plain model classes and a small persistence layer.

## Run it

Requirements: JDK 8 with JavaFX bundled, or JDK 11+ with the [OpenJFX SDK](https://openjfx.io/).

```bash
git clone https://github.com/SumitDendage/Daily-Expense-tracker.git
cd Daily-Expense-tracker
javac --module-path $PATH_TO_FX --add-modules javafx.controls,javafx.fxml -d out $(find src -name "*.java")
cp src/bankaccountsfx/FXMLDocument.fxml out/bankaccountsfx/
java --module-path $PATH_TO_FX --add-modules javafx.controls,javafx.fxml -cp out bankaccountsfx.BankAccountsFX
```

Or open the folder in NetBeans / IntelliJ IDEA as a JavaFX project and run `BankAccountsFX`. A sample `accounts.txt` is included.

## Author

**Sumit Dendage** · [GitHub](https://github.com/SumitDendage) · [LinkedIn](https://www.linkedin.com/in/sumit-dendage-636a50201) · [Medium](https://dendagesumitbalkrishna123.medium.com)
