# Online Shop — Spring Boot Microservices

An academic Java project for HELB, built around two REST APIs. The catalogue service manages categories, products and available stock. The order service manages clients, orders and order lines, and calls the catalogue service to read product prices and adjust stock.

The applications run independently and use separate PostgreSQL databases. There is no frontend: Swagger UI provides an interactive interface for exploring and trying the endpoints.

## Services

| Application | Port | Responsibilities | Swagger UI |
| --- | --- | --- | --- |
| Catalogue Service | 8081 | Categories, products, stock | [Open catalogue Swagger](http://localhost:8081/swagger-ui.html) |
| Order Service | 8082 | Clients, orders, order lines | [Open order Swagger](http://localhost:8082/swagger-ui.html) |

Each API exposes its OpenAPI JSON at `/v3/api-docs` on its own port. Catalogue documentation declares version `1.0`; order documentation declares `1.2`. These are documentation labels, not enforced request versions.

## Documentation

Start with the [documentation index](doc/README.md).

- [Project report](doc/PROJECT_REPORT.md): scope, architecture, design choices and current progress.
- [API and Swagger guide](doc/API_GUIDE.md): every exposed business endpoint and a complete manual scenario.
- [Dependencies](doc/DEPENDENCIES.md): Maven libraries, build plugins and their roles.
- [Service communication](doc/SERVICE_COMMUNICATION.md): HTTP calls, stock changes and failure handling.
- [Flow and sequence diagrams](doc/DIAGRAMS.md): architecture, lifecycle and request sequences.
- [Database guide](doc/DATABASE.md): database setup, tables, relationships and constraints.
- [PostgreSQL with Docker](doc/DOCKER_POSTGRES.md): start PostgreSQL and create the databases manually.
- [Testing guide](doc/TESTING.md): existing tests, commands and remaining work.

## Requirements

- JDK 21; both Maven projects compile for Java 21.
- Maven, or the Maven wrapper included in each service.
- A running PostgreSQL server reachable at `localhost:5432`.
- Two separate application databases and a PostgreSQL account allowed to access them.

Check the Java version used by Maven before building:

```bash
java -version
mvn -version
```

On macOS, if Maven uses an older installed JDK:

```bash
export JAVA_HOME=$(/usr/libexec/java_home -v 21)
export PATH="$JAVA_HOME/bin:$PATH"
```
