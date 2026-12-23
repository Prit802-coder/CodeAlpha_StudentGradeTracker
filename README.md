# SmartGrade
### Student Grade Management & Academic Performance Analysis

SmartGrade is a Java-based desktop application designed to simplify student grade management, examination tracking, and academic performance analysis through an intuitive graphical interface.

## Overview

SmartGrade provides an integrated workspace for managing academic records, recording examination marks, calculating results, monitoring student performance, and generating reports.

The application uses Java Swing for its desktop interface and CSV-based local persistence for academic data.

## Features

### 1. Student Management
- Add and manage student records.
- Maintain student academic information.
- View and organize student details.

### 2. Subject & Examination Management
- Manage subjects and examinations.
- Configure maximum marks.
- Organize examination-related information.

### 3. Gradebook
- Enter and manage examination marks.
- Validate marks before saving.
- Support different mark statuses.
- Track mark changes through history.

### 4. Results & Grading
- Automatic percentage calculation.
- Configurable grading system.
- Pass/fail determination.
- Competition ranking.
- Weighted result calculations.
- Required-average calculations.

### 5. Analytics
- Academic performance statistics.
- Subject-level performance analysis.
- Examination performance trends.

### 6. Early Warning System
- Identify students requiring academic attention.
- Monitor performance warnings.
- Categorize warning statuses.

### 7. Import & History
- Import academic records through CSV.
- Preview and validate imported records.
- Track mark changes.

### 8. Reports
- Generate academic performance reports.
- Export reports in CSV and HTML formats.

### 9. Settings
- Configure grading and academic rules.
- Manage application settings.

### 10. Data Management
- CSV-based local persistence.
- Automatic backup support.
- Backup restoration and recovery.
- Safe data-saving mechanisms.

## Technology Stack

| Technology | Purpose |
|---|---|
| Java 17 | Core programming language target |
| Java Swing | Desktop graphical interface |
| Apache Maven | Build and dependency management |
| JUnit 5 | Automated testing |
| CSV | Local data persistence |

## Project Architecture

The application follows a layered architecture:

- **domain:** Academic entities, marks, grading models and result structures.
- **repository:** CSV data persistence, backups and recovery.
- **service:** Business logic, calculations, validation, analytics and warnings.
- **ui:** Java Swing screens and user interactions.

## Project Structure

```text
SmartGrade/
├── src/
│   ├── main/
│   │   └── java/com/codealpha/smartgrade/
│   │       ├── domain/
│   │       ├── repository/
│   │       ├── service/
│   │       ├── ui/
│   │       └── App.java
│   └── test/
│       └── java/com/codealpha/smartgrade/
├── .github/
├── .gitignore
├── pom.xml
├── PROGRESS.md
└── README.md
```

## Prerequisites

- Java Development Kit 17 or compatible newer JDK.
- Apache Maven 3.10.3 or compatible Maven installation.

## Installation and Execution

### 1. Clone the repository

```bash
git clone YOUR_GITHUB_REPOSITORY_URL
cd CodeAlpha_StudentGradeTracker
```

### 2. Build the application

```bash
mvn clean package
```

### 3. Run automated tests

```bash
mvn test
```

### 4. Launch SmartGrade

```bash
java -jar target/smartgrade-1.0.0-SNAPSHOT.jar
```

## Testing

The project currently contains 28 automated tests.

Latest verification:

- Maven clean package: BUILD SUCCESS.
- Tests executed: 28.
- Failures: 0.
- Errors: 0.
- Skipped: 0.
- Executable JAR generated successfully.

## Data Storage

SmartGrade uses local CSV-based persistence to maintain academic information.

The repository layer supports backup creation, recovery, and safe data-saving operations.

## Future Enhancements

Potential future improvements include:

- PDF report generation.
- Additional data visualization.
- Enhanced reporting options.
- Further usability improvements.

## Project Information

**Project:** SmartGrade  
**Organization:** CodeAlpha  
**Category:** Java Desktop Application  
**Build System:** Apache Maven  
**Testing Framework:** JUnit 5

---

Developed as part of the CodeAlpha internship project.
