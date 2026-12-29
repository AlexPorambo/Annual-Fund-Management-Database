# Beta University Annual Fund Management System

A relational database management system designed to streamline university fundraising operations through an interactive Java desktop application connected to an Oracle SQL database.

Developed as part of the CS-360 Database Management course at DeSales University, this project demonstrates the complete database development process, from physical database design to application implementation.

## Overview

The Annual Fund Management System provides a centralized platform for managing donor information, financial contributions, fundraising events, corporate matching gifts, and university outreach.

The application allows users to interact with the database without manually writing SQL queries through a graphical user interface built using Java Swing.

## Features

- **Donor Management** — Create, retrieve, update, and delete donor records.
- **Donor Circles** — Organize donors into contribution-based giving circles.
- **Pledge and Payment Tracking** — Manage financial commitments, recorded payments, and outstanding balances.
- **Financial Reporting** — Generate annual donor reports, monthly fundraising summaries, and overdue payment reports.
- **Event Management** — Create fundraising events and track donor attendance.
- **Corporate Matching Gifts** — Manage corporate contributions associated with donor pledges.
- **Contact Management** — Maintain donor communications, volunteer information, and class representative records.
- **Interactive Queries** — Search, filter, group, and aggregate database records.
- **Split-Screen Interface** — Display and compare two independent database sections simultaneously.
- **Report Exporting** — Export query results and reports to text files.
- **Gift Entry Form** — Record pledges, payments, and matching gifts through a centralized form.

## Technologies Used

| Technology | Purpose |
|---|---|
| Java | Application development |
| Java Swing | Graphical user interface |
| Oracle Database 11g XE | Relational database management |
| SQL | Database creation, manipulation, and querying |
| JDBC | Java-to-database connectivity |
| Oracle SQL Developer | Database development and administration |
| Microsoft Excel | Physical database design documentation |
| Visual Studio Code | Application development |

## System Architecture

The system consists of three primary layers:

**Presentation Layer**

A Java Swing desktop interface containing 15 functional tabs, interactive forms, dropdown menus, and split-screen capabilities.

**Application Layer**

Java handles user input, query execution, record manipulation, input validation, transaction management, and report generation.

**Database Layer**

Oracle Database stores and manages relational data using primary keys, foreign keys, composite keys, unique constraints, and check constraints.

## Database Design

The relational database consists of 12 tables:

| Table | Description |
|---|---|
| DONOR | Donor information |
| DONOR_CIRCLE | Contribution-based giving circles |
| DONOR_CATEGORY | Donor category reference data |
| PLEDGE | Donor financial commitments |
| PAYMENT | Recorded and outstanding payments |
| CORPORATION | Corporate information |
| MATCHING_GIFT | Corporate matching contributions |
| FUNDRAISING_EVENT | Fundraising event information |
| EVENT_ATTENDANCE | Donor participation in events |
| CONTACT | Donor communication history |
| CLASS_REPRESENTATIVE | Class representative information |
| PHONOTHON_VOLUNTEER | Volunteer contact information |

The database uses relational constraints to maintain data integrity and includes sample records for demonstrating application functionality.

## Repository Structure

- `AnnualDatabase.java` — Java Swing application and JDBC implementation.
- `Annual_Fund.sql` — Oracle database schema, constraints, relationships, and sample data.
- `Doyle_Porambo_Physical_Design.xlsx` — Physical database design documentation.
- `README.md` — Project documentation.

## Installation and Setup

### Prerequisites

- Java Development Kit (JDK)
- Oracle Database 11g Express Edition
- Oracle SQL Developer
- Oracle JDBC driver (`ojdbc8.jar` or a compatible version)

### Database Setup

1. Install and configure Oracle Database.
2. Create a database user with the necessary privileges.
3. Open Oracle SQL Developer and connect to the database.
4. Execute `Annual_Fund.sql` to create the database tables and populate the sample records.
5. Commit the inserted records.

**Note:** The SQL script contains DROP TABLE statements. Execute it only in a dedicated project schema, as running it against an existing project database will remove its existing tables and records.

### Application Setup

1. Clone or download the repository.
2. Ensure the Java source file is named `AnnualDatabase.java`.
3. Add the Oracle JDBC driver to the Java project.
4. Configure the database connection information in `AnnualDatabase.java`.

Default connection settings:

- Database URL: `jdbc:oracle:thin:@localhost:1521:XE`
- Database username: `annualfund_project`

5. Compile and run the Java application.
6. Enter your Oracle database password when prompted.

## Database Operations

The application supports CRUD operations across its editable database sections:

| Operation | Functionality |
|---|---|
| SELECT | Retrieve, filter, and aggregate records |
| INSERT | Add new database records |
| UPDATE | Modify existing records |
| DELETE | Remove database records |
| EXPORT | Save query results to a text file |

Parameterized SQL queries and prepared statements are used for user-supplied values, while transaction management supports coordinated gift entry operations.

## Concepts Demonstrated

- Relational database design
- Entity-relationship modeling
- Database normalization
- Primary, foreign, and composite keys
- Referential integrity
- SQL joins and subqueries
- Aggregate functions and grouping
- CRUD operations
- Prepared statements and result sets
- JDBC connectivity
- Transaction management
- Graphical user interface development
- Object-oriented programming

## Future Improvements

- User authentication and role-based access control
- Automated primary key generation
- Donor category integration
- Interactive financial dashboards
- CSV and PDF report exporting
- Enhanced database search functionality
- Modernized graphical user interface

## Contributors

**Alex Porambo** — Computer Science, DeSales University

**Liam Doyle** — Project collaborator

## Academic Information

- **University:** DeSales University
- **Course:** CS-360 Database Management
- **Semester:** Fall 2026
- **Project:** Beta University Annual Fund Management System

---

Developed to demonstrate the practical application of relational database design, SQL programming, and software development in a university fundraising environment.
