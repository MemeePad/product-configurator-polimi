# Product Configurator - Informatic Technologies for the Web Project 2025-26

[![Java](https://img.shields.io/badge/Java-21-ED8B00)](https://openjdk.org/projects/jdk/21/) [![Jakarta Servlet](https://img.shields.io/badge/Jakarta_Servlet-6.0-F8981D)](https://jakarta.ee/specifications/servlet/6.0/) [![Tomcat](https://img.shields.io/badge/Tomcat-10.1-D22128)](https://tomcat.apache.org/) [![MySQL](https://img.shields.io/badge/MySQL-8-4479A1)](https://www.mysql.com/) [![License: MIT](https://img.shields.io/badge/License-MIT-yellow)](LICENSE) [![Politecnico di Milano](https://img.shields.io/badge/Politecnico_di_Milano-TIW_2025--26-1D3C6E)](https://www.polimi.it/)

Final project for **Informatic Technologies for the Web** (Tecnologie Informatiche per il Web, TIW) at Politecnico di Milano, academic year 2025-26.

Professor: Piero Fraternali

**Grade**: 30/30

## Overview

A web application for configuring composite products, such as a custom PC. Suppliers define products as a hierarchy of composite and simple parts and assign SKUs to each simple part. Clients start from a composite product, pick one SKU for every simple part, and save, edit, clone or delete their configurations.

As required by the specification, the project is delivered as two separate web applications that share the same backend:

- **html-app**: pure HTML version, with every interaction handled through server-rendered pages.
- **js-app**: JavaScript version, a single-page client per role that talks to the server through a JSON API.

Input is validated on both the client and the server, and every write that touches multiple tables runs inside a transaction.

## Documents

- [Project specification](documents/SpecificaTIWPROJ2.pdf) (project n.2, "Configuratore di prodotto")
- [Project documentation](documents/DocumentazioneProgettoTIW_2025-26.pdf)
- [Database schema and demo data](db_progetto.sql)

## Project structure

```text
Eclipse/
  pom.xml      Maven parent project
  core/        shared code: model, DAOs (JDBC), services, connection management
  html-app/    pure HTML web application (servlets and HTML templates)
  js-app/      JavaScript web application (JSON API, JSP shells, client scripts)
db_progetto.sql
documents/
```

## Running the project

Requirements: JDK 21, Apache Tomcat 10.1, MySQL 8, Maven.

1. Run `db_progetto.sql` in MySQL. It creates the `tiw_configurator` database with the schema and demo data.
2. Set your MySQL username and password in `META-INF/context.xml` of both `html-app` and `js-app`. The defaults are `root` / `root`.
3. Copy `mysql-connector-j` into Tomcat's `lib` folder, since the connection pool is managed by Tomcat.
4. Build from the `Eclipse` folder with `mvn package`, or import the folder into Eclipse as existing Maven projects.
5. Deploy `html-app` and `js-app` to Tomcat and open either app in the browser.

Demo users included in the database:

| Role     | Username  | Password    |
|----------|-----------|-------------|
| Supplier | `supplier` | `supplier123` |
| Client   | `client`   | `client123`   |
| Client   | `client2`  | `client123`   |

## Tools

| Description | Tool |
|-------------|------|
| Language    | Java 21, JavaScript |
| Server      | Apache Tomcat 10.1 (Jakarta Servlet 6.0) |
| Database    | MySQL 8 |
| Build       | Maven |
| IDE         | Eclipse |

## License

Distributed under the [MIT License](LICENSE).
