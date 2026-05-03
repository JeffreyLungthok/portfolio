# CLAUDE.md

## Project Overview

Portfolio Performance is an Eclipse RCP (Rich Client Platform) application for tracking and analyzing investment portfolios. The codebase uses Java 21, Maven with Tycho for Eclipse-specific builds, and follows a modular OSGi plugin-based architecture.

Current version: `0.83.3-SNAPSHOT`

## Module Structure

| Module | Purpose |
|--------|---------|
| `portfolio-app/` | Maven/Tycho build entry point (parent pom.xml) |
| `name.abuchen.portfolio/` | Core domain and business logic (OSGi bundle) |
| `name.abuchen.portfolio.ui/` | User interface layer (Eclipse RCP E4, OSGi bundle) |
| `name.abuchen.portfolio.tests/` | Core module tests |
| `name.abuchen.portfolio.ui.tests/` | UI-specific tests |
| `name.abuchen.portfolio.junit/` | Shared JUnit test helpers (`TestCurrencyConverter`, etc.) |
| `name.abuchen.portfolio.bootstrap/` | OSGi bootstrap/application launcher |
| `name.abuchen.portfolio.pdfbox1/` | PDFBox 1.8 adapter bundle |
| `name.abuchen.portfolio.pdfbox3/` | PDFBox 3.x adapter bundle |
| `name.abuchen.portfolio.feature/` | Eclipse RCP feature definition |
| `portfolio-product/` | Application packaging and installers |
| `portfolio-target-definition/` | Eclipse P2 target platform definitions |
| `portfolio-build-tools/` | Maven build plugins |
| `portfolio-build-tools-check/` | Build verification tools |

## Key Package Structure

### Core Module (`name.abuchen.portfolio/src/name/abuchen/portfolio/`)

```
model/           - Domain model: Client, Portfolio, Account, Security, transactions
money/           - Currency, Money, CurrencyConverter
snapshot/        - Portfolio snapshots, performance calculations
  balance/       - Balance snapshots
  filter/        - Client/portfolio filters
  security/      - Security-level snapshots
  trades/        - Trade analysis
  trail/          - Calculation audit trails
datatransfer/    - Import/export
  pdf/           - PDF bank/broker statement extractors (130+ banks)
  csv/           - CSV importers/exporters
  ibflex/        - Interactive Brokers Flex Query XML importer
  traderepublic/ - Trade Republic JSON importer
  actions/       - Import action helpers
checks/          - Data integrity checks
events/          - Domain event system
math/            - Financial math utilities
online/          - Online price feeds
oauth/           - OAuth authentication
json/            - JSON serialization helpers
util/            - General utilities (TextUtil, etc.)
```

### UI Module (`name.abuchen.portfolio.ui/src/name/abuchen/portfolio/ui/`)

```
views/           - Main application views/perspectives
  dashboard/     - Configurable dashboard widgets
  columns/       - Reusable table column definitions
  taxonomy/      - Asset classification views
  trades/        - Trade analysis views
  securitychart/ - Security price charts
parts/           - Eclipse E4 parts
dialogs/         - Modal dialogs
wizards/         - Multi-step wizards (import, security creation, etc.)
handlers/        - Eclipse command handlers
jobs/            - Background jobs (price updates, etc.)
util/            - UI utilities
  chart/         - SWT chart helpers
  viewers/       - JFace viewer utilities
  swt/           - SWT widget helpers
  format/        - Value formatters
theme/           - CSS theme support
```

## Build Commands

### Prerequisites
- `JAVA_HOME` must point to Java 21 JDK
- Use Maven Tycho for builds (Tycho 5.0.2)
- All commands use `-f portfolio-app/pom.xml`
- Use `-Plocal-dev` profile for faster local development (skips coverage, checkstyle, babel translations)

### Full Build
```bash
export MAVEN_OPTS="-Xmx4g"
mvn -f portfolio-app/pom.xml clean verify -Plocal-dev
```

### Build Core Module Only
```bash
mvn -f portfolio-app/pom.xml clean compile -Plocal-dev \
  -pl :portfolio-target-definition,:name.abuchen.portfolio.pdfbox1,:name.abuchen.portfolio.pdfbox3,:name.abuchen.portfolio -am -amd
```

### Build Core and UI Modules
```bash
mvn -f portfolio-app/pom.xml clean compile -Plocal-dev \
  -pl :portfolio-target-definition,:name.abuchen.portfolio.pdfbox1,:name.abuchen.portfolio.pdfbox3,:name.abuchen.portfolio,:name.abuchen.portfolio.bootstrap,:name.abuchen.portfolio.ui -am -amd
```

### CI Build (full, no shortcuts)
```bash
export MAVEN_OPTS="-Xmx4g"
mvn -f portfolio-app/pom.xml clean verify
```

## Test Commands

### Run Core Tests
```bash
mvn -f portfolio-app/pom.xml verify -Plocal-dev -o \
  -pl :portfolio-target-definition,:name.abuchen.portfolio.pdfbox1,:name.abuchen.portfolio.pdfbox3,:name.abuchen.portfolio,:name.abuchen.portfolio.junit,:name.abuchen.portfolio.tests -am -amd
```

### Run Single Test Class
```bash
mvn -f portfolio-app/pom.xml verify -Plocal-dev -o \
  -pl :portfolio-target-definition,:name.abuchen.portfolio.pdfbox1,:name.abuchen.portfolio.pdfbox3,:name.abuchen.portfolio,:name.abuchen.portfolio.junit,:name.abuchen.portfolio.tests -am -amd \
  -Dtest=<fully.qualified.TestClassName>
```

Example:
```bash
mvn -f portfolio-app/pom.xml verify -Plocal-dev -o \
  -pl :portfolio-target-definition,:name.abuchen.portfolio.pdfbox1,:name.abuchen.portfolio.pdfbox3,:name.abuchen.portfolio,:name.abuchen.portfolio.junit,:name.abuchen.portfolio.tests -am -amd \
  -Dtest=name.abuchen.portfolio.datatransfer.pdf.baaderbank.BaaderBankPDFExtractorTest
```

### Run UI Tests
```bash
mvn -f portfolio-app/pom.xml verify -Plocal-dev \
  -pl :portfolio-target-definition,:name.abuchen.portfolio.pdfbox1,:name.abuchen.portfolio.pdfbox3,:name.abuchen.portfolio,:name.abuchen.portfolio.ui,:name.abuchen.portfolio.bootstrap,:name.abuchen.portfolio.junit,:name.abuchen.portfolio.ui.tests -am -amd
```

Note: Include `:name.abuchen.portfolio.bootstrap` for UI tests — `name.abuchen.portfolio.ui` requires that OSGi bundle and Tycho does not infer it from `-Dtest`.

### Run Single UI Test Class
```bash
mvn -f portfolio-app/pom.xml verify -Plocal-dev \
  -pl :portfolio-target-definition,:name.abuchen.portfolio.pdfbox1,:name.abuchen.portfolio.pdfbox3,:name.abuchen.portfolio,:name.abuchen.portfolio.bootstrap,:name.abuchen.portfolio.ui,:name.abuchen.portfolio.junit,:name.abuchen.portfolio.ui.tests -am -amd \
  -Dtest=<fully.qualified.UITestClass>
```

## Code Style

- Use `var` keyword for local variables where type is obvious from context
- Do NOT generate `$NON-NLS-1$` comments (internationalization warnings are suppressed globally)
- Do NOT auto-format PDF extractor files — use `@formatter:off` / `@formatter:on` where formatting is intentional; otherwise carefully insert code manually preserving existing alignment
- Do not reformat code unrelated to your change
- Keep PRs small and focused on a single feature or fix
- Follow existing code patterns; consistency across extractors is more important than locally "nicer" code
- Name tests `*Test.java`

### Checkstyle Rules (enforced in CI)
- No star imports (`import foo.*`)
- No tab characters in Java/XML files (use 4 spaces)
- Left curly on new line; right curly alone on its line
- No unused imports, no redundant imports
- No nested blocks, no empty statements
- Javadoc is NOT required (those checks are disabled)

## PDF Extractor Development

PDF importers are the most actively developed area of the codebase. Each bank/broker has a dedicated extractor.

### File Locations
- **Extractor:** `name.abuchen.portfolio/src/name/abuchen/portfolio/datatransfer/pdf/<BankName>PDFExtractor.java`
- **Tests:** `name.abuchen.portfolio.tests/src/name/abuchen/portfolio/datatransfer/pdf/<bankname>/`
- **Test PDFs (as .txt):** Same directory as the test class

### Implementation Pattern

Use `BaaderBankPDFExtractor` as the canonical reference implementation.

```java
public class ExampleBankPDFExtractor extends AbstractPDFExtractor
{
    public ExampleBankPDFExtractor(Client client)
    {
        super(client);

        addBankIdentifier("Example Bank AG");

        addBuySellTransaction();
        addDividendTransaction();
        addInterestTransaction();
    }

    private void addBuySellTransaction()
    {
        DocumentType type = new DocumentType("Wertpapier Abrechnung Kauf");
        this.addDocumentTyp(type);

        Transaction<BuySellEntry> pdfTransaction = new Transaction<>();

        Block firstRelevantLine = new Block("^Wertpapier Abrechnung.*$");
        type.addBlock(firstRelevantLine);
        firstRelevantLine.set(pdfTransaction);

        pdfTransaction
            // @formatter:off
            // ISIN: DE0005140008
            // @formatter:on
            .section("isin")
            .match("^ISIN: (?<isin>[A-Z]{2}[A-Z0-9]{9}[0-9])$")
            .assign((t, v) -> t.setSecurity(getOrCreateSecurity(v)))

            .wrap(BuySellEntryItem::new);

        addTaxesSectionsTransaction(pdfTransaction, type);
        addFeesSectionsTransaction(pdfTransaction, type);
    }
}
```

Key points:
- Extend `AbstractPDFExtractor`; call `addBankIdentifier()` in constructor
- Split into methods: `addBuySellTransaction()`, `addDividendTransaction()`, `addInterestTransaction()`, etc.
- Surround each regex section's comment block with `@formatter:off` / `@formatter:on`
- Use `ExtractorUtils` for additional utilities beyond the base class
- Use `TextUtil` for text manipulation

### Test Pattern

Every extractor must have matching tests. Use this structure exactly:

```java
@Test
public void testWertpapierKauf01()
{
    var extractor = new ExampleBankPDFExtractor(new Client());

    List<Exception> errors = new ArrayList<>();

    var results = extractor.extract(PDFInputFile.loadTestCase(getClass(), "Kauf01.txt"), errors);

    // All 8 assertions are mandatory
    assertThat(errors, empty());
    assertThat(countSecurities(results), is(1L));
    assertThat(countBuySell(results), is(1L));
    assertThat(countAccountTransactions(results), is(0L));
    assertThat(countAccountTransfers(results), is(0L));
    assertThat(countItemsWithFailureMessage(results), is(0L));
    assertThat(countSkippedItems(results), is(0L));
    assertThat(results.size(), is(2));
    new AssertImportActions().check(results, "EUR");

    // check security
    assertThat(results, hasItem(security( //
                    hasIsin("DE0005140008"), hasWkn(null), hasTicker(null), //
                    hasName("Deutsche Bank AG"), //
                    hasCurrencyCode("EUR"))));

    // check buy transaction
    assertThat(results, hasItem(purchase( //
                    hasDate("2024-01-15T00:00"), hasShares(10.00), //
                    hasSource("Kauf01.txt"), //
                    hasNote("Order-Nr.: 12345"), //
                    hasAmount("EUR", 100.00), hasGrossValue("EUR", 99.00), //
                    hasTaxes("EUR", 0.00), hasFees("EUR", 1.00))));
}
```

Rules:
- All 8 count assertions must be present in every test method
- Use `//` line breaks when checking securities and transactions (improves readability)
- Include time (HH:MM:SS) in `hasDate` when the source document provides it
- Do not merge/consolidate fees and taxes — list each one separately
- Assertion helpers are in `ExtractorMatchers`
- To create test `.txt` files: `File` → `Import` → `Debug: Create text from PDF...` in the running app, then anonymize personal data

## Testing Conventions

- Business logic tests belong in `name.abuchen.portfolio.tests`
- UI behavior tests belong in `name.abuchen.portfolio.ui.tests`
- Issue regression tests go in `name.abuchen.portfolio.tests/src/issues/` named `Issue<number><Description>Test.java`
- Test fixtures (XML portfolio files) live alongside the test class in `src/` resources
- Prefer focused regression tests over broad fixture modifications
- Use `ClientFactory.load()` to load XML portfolio fixtures
- Use `TestCurrencyConverter` for currency conversion in tests

## Architecture Notes

### OSGi/Eclipse RCP
- Each module is an OSGi bundle defined by `META-INF/MANIFEST.MF`
- Bundle activation is lazy
- Dependencies declared in `Require-Bundle` and `Import-Package` in MANIFEST.MF
- Service components declared in `OSGI-INF/`

### Data Model
- `Client` is the top-level aggregate root (loaded from/saved to `.xml` files)
- `Portfolio` holds `PortfolioTransaction` entries (buy/sell)
- `Account` holds `AccountTransaction` entries (deposits, withdrawals, dividends, taxes, fees)
- `Security` represents a tradable instrument with historical prices

### PDF Processing
- Two PDFBox versions (1.8 and 3.x) are maintained as separate adapter bundles because some older PDFs require the legacy parser
- The `datatransfer/pdf/` directory contains 130+ extractor classes, one per bank/broker

### Build Profiles
- **default:** Full build — coverage (JaCoCo), Checkstyle, protobuf generation, Babel translations, product packaging
- **local-dev:** Fast build — skips coverage, Checkstyle, Babel, protobuf; uses local dev target platform

## CI/CD

GitHub Actions (`.github/workflows/main.yml`):
- **PR builds:** `mvn verify --batch-mode -f portfolio-app/pom.xml`
- **Master builds:** Adds SonarCloud analysis (`sonar:sonar`)
- Java 21 (Zulu distribution), Maven 3.9.11
- Caches: Maven repository, SonarQube analysis cache

## Custom Claude Commands

### `/release-notes`
Generates release notes from git history since the last tag.
- Runs: `git log --oneline $(git describe --tags --abbrev=0)..HEAD`
- Output format: XML `<release version="X.Y.Z" date="YYYY-MM-DD">` with `<ul><li>` entries
- Categories: `New:`, `Improvement:`, `Fix:`
- Combine all PDF importer changes into one line
- Exclude merge commits, version bumps, CI/CD, docs-only changes

## External Dependencies (key libraries)

| Library | Version | Purpose |
|---------|---------|---------|
| Eclipse RCP E4 | 4.38.0 | Application framework |
| PDFBox 1.8 | 1.8.17 | Legacy PDF parsing |
| PDFBox 3.x | 3.0.6 | Modern PDF parsing |
| Google Protobuf | — | Binary serialization |
| Google Gson | — | JSON serialization |
| Google Guava | — | Utilities |
| Apache Commons CSV | — | CSV import/export |
| Apache Commons Math3 | 3.6.1 | Financial calculations |
| XStream | — | XML serialization |
| Jsoup | — | HTML parsing |
| Bouncy Castle | 1.81.0 | Cryptography |
| Hamcrest | 2.2.0 | Test assertions |
| Mockito | 5.19.0 | Test mocking |
| JUnit | 4.13.2 | Test framework |
| Nebula CDateTime | 1.5.0 | Date/time widgets |
