# Common Audit

Audit trail framework for all services.

## Components

- **AuditEvent**: Immutable event capturing action, actor, resource, and metadata
- **AuditPublisher**: Interface for publishing audit events
- **LoggingAuditPublisher**: Default implementation logging to SLF4J
- **AuditInterceptor**: HTTP interceptor publishing audit events for every request
- **AuditAutoConfiguration**: Auto-configuration registering the interceptor on `/api/**`
