# Daily Expense Tracker

A modern desktop app for tracking money in and out across several accounts, written in Java with JavaFX.
Record income and expenses, see where your money goes on a live dashboard, dig into trends on the analytics
page, and export anything to CSV. Light and dark themes included.

Originally built as my graduation project, version 2 is a complete rewrite with a new UI and architecture.
It still reads the data files from the first version.

![Java](https://img.shields.io/badge/Java-17+-ED8B00?logo=openjdk&logoColor=white)
![JavaFX](https://img.shields.io/badge/JavaFX-21-1E88E5)
![Maven](https://img.shields.io/badge/build-Maven-C71A36?logo=apachemaven&logoColor=white)
![Tests](https://img.shields.io/badge/tests-JUnit%205-25A162?logo=junit5&logoColor=white)

![Dashboard, light theme](docs/screenshots/dashboard-light.png)

## Features

- **Dashboard**: total balance with this month's income and spending, change against last month, savings
  rate, a 6-month balance trend, a spending donut for the last 30 days, recent activity and monthly cash flow.
  Numbers count up when they change.
- **Transactions**: a fast, sortable table with instant search and filters by type, category, date range and
  minimum amount. In/out/net totals follow the filters.
  Edit with a double-click or <kbd>Enter</kbd>, delete with <kbd>Delete</kbd>, and undo from the notification.
- **Categories**: 15 income and expense categories, each with its own icon and colour. While you type a
  description, a category is suggested ("Uber to the airport" → Transport, "Netflix" → Entertainment).
- **Analytics**: pick this month, 3 or 6 months, this year or all time. You get income, expenses, net savings,
  average daily spend, income and spending breakdowns, monthly cash flow and top spending categories.
- **Accounts**: payment-card style tiles with balance and this month's in/out. Click one to focus the whole
  app on that account, or use the account picker in the header.
- **Reversals**: cancel a transaction with a balancing "Canceled: …" entry, as in the original app,
  instead of rewriting history.
- **CSV export**: exports exactly the rows you filtered. The file opens cleanly in Excel, LibreOffice and
  Google Sheets, accents included.
- **Light and dark themes** and a choice of display currency (€, $, £, ₹, ¥, …), both remembered between runs.
- **Keyboard first**: shortcuts for every page and the common actions (see below).
- **Safe storage**: plain text files, saved in the background after every change. Each save goes to a
  temporary file that is then moved into place, so a crash can't leave a half-written file.

| Dark mode | Analytics |
|---|---|
| ![Dashboard, dark theme](docs/screenshots/dashboard-dark.png) | ![Analytics](docs/screenshots/analytics-dark.png) |
| **Transactions** | **Accounts** |
| ![Transactions](docs/screenshots/transactions.png) | ![Accounts](docs/screenshots/accounts.png) |
| **New transaction** | **Settings** |
| ![New transaction dialog](docs/screenshots/new-transaction.png) | ![Settings](docs/screenshots/settings-dark.png) |

## Run it

You only need **JDK 17 or newer**. JavaFX and Maven are downloaded automatically on the first run.

```bash
git clone https://github.com/SumitDendage/Daily-Expense-tracker.git
cd Daily-Expense-tracker
./mvnw javafx:run
```

On Windows use `mvnw.cmd javafx:run`. The repository includes sample data for two accounts, so the dashboard
has something to show straight away.

Other useful commands:

| Command | What it does |
|---|---|
| `./mvnw test` | Runs the unit tests |
| `./mvnw javafx:jlink` | Builds a self-contained app in `target/expense-tracker` (no Java needed to run it) and a zip of it |
| `target/expense-tracker/bin/expense-tracker` | Starts the app built by `javafx:jlink` |

You can also open the folder in IntelliJ IDEA, Eclipse or NetBeans as a Maven project and run `App`.

### Where data is kept

Data lives in two text files in the folder the app is started from. To keep it somewhere else, start the
app with `-Dexpensetracker.dataDir=/path/to/folder`. Both files use the format of the first version, with
one new, optional category column:

```text
accounts.txt       ES9121000418450200051332;Pepa Ruiz
transactions.txt   ES9121000418450200051332;01/12/2026;Monthly salary;2850.00;SALARY
```

Older files without the category column still load, and a category is suggested from each description.
Files saved in a Windows code page (Latin-1) are read correctly too.

## Keyboard shortcuts

<kbd>Ctrl</kbd> is <kbd>Cmd</kbd> on macOS.

| Keys | Action | Keys | Action |
|---|---|---|---|
| <kbd>Ctrl</kbd>+<kbd>N</kbd> | New transaction | <kbd>Ctrl</kbd>+<kbd>1</kbd>…<kbd>5</kbd> | Go to Dashboard … Settings |
| <kbd>Ctrl</kbd>+<kbd>F</kbd> | Search transactions | <kbd>Enter</kbd> | Edit selected transaction |
| <kbd>Ctrl</kbd>+<kbd>E</kbd> | Export to CSV | <kbd>Delete</kbd> | Delete selected (with undo) |
| <kbd>Ctrl</kbd>+<kbd>D</kbd> | Toggle dark mode | | |

## Architecture

The UI is written entirely in Java (no FXML) as small, reusable components on top of a UI-independent core,
in a single JPMS module.

```text
src/main/java/io/github/sumitdendage/expensetracker/
├── App.java                 # entry point: loads data, builds the window
├── model/                   # immutable records: Account, Transaction, Category, TransactionType
├── data/                    # DataStore interface, TextFileStore (atomic saves), CsvExporter
├── service/
│   ├── Ledger.java          # observable single source of truth; saves on a background thread
│   ├── Analytics.java       # pure functions: summaries, category totals, cash flow, balance trend
│   └── Period.java
└── ui/
    ├── MainView.java        # sidebar, header, animated page switching, shortcuts
    ├── Actions.java         # user actions with confirmations, undo and notifications
    ├── Theme, Settings, MoneyFormat, CurrencyOption, Shortcuts, …
    ├── components/          # Card, StatCard, DonutChart, SegmentedControl, Toaster, CountUp, icons …
    ├── dialogs/             # transaction and account forms with validation
    └── views/               # Dashboard, Transactions, Analytics, Accounts, Settings
src/main/resources/…/ui/     # app.css + theme-light.css / theme-dark.css (colour tokens)
src/test/java/…              # JUnit 5 tests for model, storage, ledger, analytics and formatting
```

Design notes:

- **Money is `BigDecimal`**, rounded to cents, so totals never drift the way they do with `double`.
- **Income and spending are counted by category, not by sign.** Reversing a salary payment lowers income
  rather than counting as spending, and a refund lowers spending. The balance is always income minus spending.
- **The UI never waits for the disk.** `Ledger` saves a snapshot after every change on its own thread, in
  order, and reports failures as a notification.
- **Themes are CSS colour tokens** (`-c-surface`, `-c-primary`, …). The light and dark stylesheets only
  define colours, so switching theme is instant and every component follows it.
- **The core never touches UI controls**: `model`, `data` and `service` are tested without starting JavaFX.

## Author

**Sumit Dendage** · [GitHub](https://github.com/SumitDendage) · [LinkedIn](https://www.linkedin.com/in/sumit-dendage-636a50201) · [Medium](https://dendagesumitbalkrishna123.medium.com)
