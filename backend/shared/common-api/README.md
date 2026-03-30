# Common API

Shared API models and exception handling for all services.

## Components

- **ApiResponse\<T\>**: Standard success response wrapper
- **ErrorResponse**: Structured error response with field-level validation errors
- **PlatformException**: Base business exception with HTTP status mapping
- **ResourceNotFoundException**: 404 exception for missing resources
- **GlobalExceptionHandler**: `@RestControllerAdvice` translating exceptions to ErrorResponse
