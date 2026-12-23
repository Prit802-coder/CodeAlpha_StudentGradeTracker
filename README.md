# SmartGrade — Student Grade Management System

SmartGrade is a Java-based desktop application designed to simplify student academic management, examination records, grading, performance analysis, and academic reporting.

The application provides an integrated interface for managing students, subjects, examinations, marks, results, rankings, and academic performance through a centralized grade management system.

## Features

### 1. Dashboard
- Centralized academic overview.
- Student and examination summaries.
- Quick access to major application modules.

### 2. Student Management
- Add and manage student records.
- Maintain student academic information.
- Organize student data efficiently.

### 3. Academic Catalog
- Subject management.
- Examination management.
- Configurable grading scales.
- Customizable passing rules and maximum marks.

### 4. Gradebook
- Enter and manage student marks.
- Validate mark entries.
- Maintain academic records.
- Support different mark statuses.

### 5. Results and Rankings
- Automatic result calculation.
- Percentage and grade calculation.
- Student ranking.
- Academic result summaries.

### 6. Analytics
- Academic performance analysis.
- Subject-wise statistics.
- Performance trends.
- Comparative academic insights.

### 7. Early Warning System
- Identify students requiring academic attention.
- Absence-related warnings.
- Performance-based warning indicators.
- Academic monitoring.

### 8. Reports
- Academic performance reports.
- Student result summaries.
- Structured reporting.

### 9. Data Management
- CSV import and export.
- Data backup and restoration.
- Import history tracking.
- Persistent data storage.

### 10. Application Settings
- Configurable grading scales.
- Passing rules.
- Application preferences.

## Application Screenshots

### Dashboard
![Dashboard](screenshots/dashboard.png)

### Student Management
![Students](screenshots/students.png)

### Academic Management

**Subjects**

![Subjects](screenshots/subjects.png)

**Examinations**

![Examinations](screenshots/examinaton.png)

**Grading Scale**

![Grading Scale](screenshots/grading_scale.png)

**Passing Rules**

![Passing Rules](screenshots/passing_rules.png)

### Gradebook
![Gradebook](screenshots/gradebook.png)

### Results and Rankings
![Results](screenshots/results.png)

### Analytics
![Analytics](screenshots/analystics.png)

### Early Warning System

**Early Warnings**

![Early Warnings](screenshots/early_warning.png)

**Absence Warnings**

![Absence Warnings](screenshots/absence_warning.png)

### Reports
![Reports](screenshots/reports.png)

### Data Management

**CSV Import**

![CSV Import](screenshots/csv_import.png)

**Backup and Restoration**

![Backup](screenshots/backup.png)

**Import History**

![History](screenshots/history.png)

**Subject Maximum Marks**

![Subject Maximum Marks](screenshots/subject_maximum_marks.png)

## Technology Stack

| Technology | Purpose |
|---|---|
| Java | Core application development |
| Java Swing | Desktop graphical user interface |
| Maven | Build and dependency management |
| JUnit | Automated testing |
| CSV | Data import and export |
| Git | Version control |
| GitHub | Source code hosting |

## Project Structure

```text
CodeAlpha_StudentGradeTracker/
│
├── src/
│   ├── main/
│   │   └── java/
│   │       └── com/codealpha/smartgrade/
│   │           ├── domain/
│   │           ├── repository/
│   │           ├── service/
│   │           ├── ui/
│   │           └── App.java
│   │
│   └── test/
│       └── java/
│           └── com/codealpha/smartgrade/
│
├── screenshots/
├── pom.xml
├── README.md
├── PROGRESS.md
└── .gitignore
```

## Installation and Execution

### Prerequisites
- Java Development Kit (JDK)
- Apache Maven
- Git (optional, for cloning)

### Clone the Repository

```bash
git clone https://github.com/Prit802-coder/CodeAlpha_StudentGradeTracker.git
```

Navigate into the project:

```bash
cd CodeAlpha_StudentGradeTracker
```

### Build the Application

```bash
mvn clean package
```

### Run the Application

```bash
java -jar target/smartgrade-1.0.0-SNAPSHOT.jar
```

## Testing

The project includes automated unit and integration-oriented tests covering:

- Domain model validation.
- CSV encoding and decoding.
- Data repository operations.
- Academic service functionality.
- Grading calculations.
- Mark validation.
- Result processing.
- Statistics calculations.
- Weighted result calculations.
- Main application window behavior.

Run tests using:

```bash
mvn test
```

## Project Information

**Project:** SmartGrade — Student Grade Management System

**Organization:** CodeAlpha

**Category:** Java Development Internship Project

**Repository:** [GitHub - CodeAlpha Student Grade Tracker](https://github.com/Prit802-coder/CodeAlpha_StudentGradeTracker)

## Author

**Prit Trivedi**

GitHub: [@Prit802-coder](https://github.com/Prit802-coder)

---

SmartGrade — Making academic management simpler, smarter, and more organized.
