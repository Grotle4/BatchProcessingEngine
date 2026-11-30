# BatchProcessingEngine

A Java command-line tool that batch-validates customer CSV reports. Point it at a folder of pipe-delimited `.csv` files and it checks every file and every row, then writes the results to timestamped output files: records that passed, records that failed (with the reasons), files that were rejected outright, and a summary report.

## Features

- **Folder picker:** choose the input directory through a native directory chooser dialog.
- **File-level validation:** rejects files that are blank, have the wrong header, or contain only a header.
- **Row-level validation:** checks column count, customer ID, first/last name, email, and account balance. A row can collect several failure reasons.
- **Cross-file duplicate detection:** a customer ID that already appeared in an earlier valid row (in the same file or a previous file) is flagged as a duplicate.
- **Balance normalization:** valid balances are rounded to two decimal places (half-up) in the output.
- **Reporting:** passed records, failed records with reasons, invalid files, and a summary with an overall status.
- **Cross-platform:** output paths are built with `Path` APIs, so the tool runs on Windows, macOS, and Linux.

## Requirements

- **JDK 26** (the `pom.xml` sets `maven.compiler.source` and `target` to 26)
- **Maven 3.x**
- A desktop environment, since the input folder is selected with a Swing `JFileChooser` dialog. The tool will not work on a headless machine.

## Build and run

```bash
# Compile
mvn compile

# Run the tests
mvn test

# Run the program
mvn exec:java -Dexec.mainClass=Main
```

If you don't have the `exec` plugin set up, you can also run the compiled classes directly:

```bash
mvn compile
java -cp target/classes Main
```

When it starts, the program prints a prompt and, after a two-second pause, opens a dialog. Select the folder containing your CSV reports. Output is written to an `output/` folder relative to the directory you launched the program from.

## Input format

Files must be **pipe-delimited** (`|`), use a `.csv` extension, and sit directly in the selected folder (subfolders are not searched). The first line must be exactly this header:

```
customerId|firstName|lastName|email|accountBalance
```

Example:

```
customerId|firstName|lastName|email|accountBalance
1030|Maria|Lopez|maria.lopez@example.com|405.5
1031|Jean-Luc|Picard|jl.picard@example.com|1200.756
```

Files are processed in case-insensitive alphabetical order by file name, which matters for duplicate detection: the first occurrence of an ID wins and later occurrences fail.

## Validation rules

### File-level (the whole file is rejected)

| Condition | Failure reason recorded |
|---|---|
| File is empty | `File is blank.` |
| Header does not match the expected header exactly | `File has invalid header structure` |
| Header present but no data rows | `No content present in file besides header.` |

### Row-level (only that row fails)

| Field | Rule | Failure reason |
|---|---|---|
| Column count | Exactly 5 columns | `Invalid column size, has N columns.` or `Row is empty.` |
| `customerId` | Parses as an integer | `Unique ID column is not a sequence of whole numbers.` |
| `firstName` / `lastName` | Latin letters, with optional `-`, `'` or `.` between letter groups and an optional trailing `.`. No digits or spaces | `Invalid character found in first name...` / `...last name...` |
| `email` | Matches the pattern `local@domain.tld` (TLD of 2–7 letters) | `Invalid email structure provided. Should be ####@####.###` |
| `accountBalance` | Parses as a decimal number | `Account balance is not a valid number.` |
| `customerId` (cross-file) | Not already used by an earlier valid row | `Duplicate unique id found in prior entry.` |

Name examples: `Jean-Luc`, `O'Brien`, `St.John`, `Jr.` and `José` are accepted. `-Smith`, `Smith-`, `O''Brien`, `Mary Ann` and `test1` are rejected.

## Output

Everything is written under `output/`, with a timestamp (`MMddyyHHmmss`) in each file name:

```
output/
├── passed/    PassedRecords_<timestamp>.csv
├── failed/    FailedRecords_<timestamp>.csv
├── invalid/   InvalidFiles_<timestamp>.csv      (only written if any files were rejected)
└── summary/   SummaryReport_<timestamp>.txt
```

- **PassedRecords**: comma-separated rows with the header `Customer ID, First Name, Last Name, Email, Account Balance`. Balances are rounded to two decimals.
- **FailedRecords**: the same columns plus `Failure Reasons`, with one extra column appended per reason.
- **InvalidFiles**: each rejected file's path and why it was rejected.
- **SummaryReport**: file and record counts, plus a status line.

### Summary status

| Status | When |
|---|---|
| `Complete` | At least one valid file, no rejected files, and no failed rows |
| `Completed with errors` | Some rows failed, or some files were rejected while others were processed |
| `Error` | Every file was rejected |
| `No files found` | No CSV files were found in the selected folder |

## Project structure

```
src/main/java/
├── Main.java              Entry point; wires the pipeline together
├── InputParser.java       Prompts for and opens the directory chooser
├── FileSearcher.java      Finds and sorts .csv files in the chosen folder
├── FileValidator.java     Reads files and applies all validation rules
├── Entry.java             One input file: its rows, header status, and failure reason
├── Row.java               One data row: values, failure reasons, balance rounding
├── ProcessingResult.java  Splits validated rows into passed and failed lists
└── OutputWriter.java      Creates output folders and writes CSV and summary files

src/test/
├── java/                  JUnit 5 tests (FileSearcher, FileValidator, OutputWriter, ProcessingResult)
└── resources/             Sample CSVs: valid, invalid, empty, header-only, wrong header, mixed
```

### How it works

1. `InputParser` asks the user to choose a directory.
2. `FileSearcher` lists the `.csv` files in that directory.
3. `FileValidator` reads each file into an `Entry`, validates the header, then validates each row and checks for duplicate IDs.
4. `ProcessingResult` rounds balances and splits rows into passed and failed.
5. `OutputWriter` creates the `output/` folders and writes the reports.

## Testing

Tests use JUnit 5 and Mockito and run with `mvn test`. The fixtures in `src/test/resources/` cover valid files, files with every row invalid, an empty file, a header-only file, a file with a misspelled header (`test2.csv`), and a mixed file (`test.csv`) that exercises each row-level rule.
