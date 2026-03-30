# Common Test

Shared test infrastructure for integration tests.

## Components

- **BaseIntegrationTest**: Abstract base class providing a Testcontainers PostgreSQL 16 container with automatic Spring datasource configuration.

## Usage

```java
@SpringBootTest
class MyIntegrationTest extends BaseIntegrationTest {
    @Test
    void shouldWork() {
        // PostgreSQL is automatically available
    }
}
```
