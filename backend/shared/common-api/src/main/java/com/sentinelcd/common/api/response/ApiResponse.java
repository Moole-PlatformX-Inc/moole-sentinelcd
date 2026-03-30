package com.sentinelcd.common.api.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.time.Instant;
import java.util.List;

/**
 * Standard success response wrapper for all API responses.
 *
 * @param <T> the type of the response data payload
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ApiResponse<T> {

  private final boolean success;
  private final T data;
  private final String message;
  private final Instant timestamp;
  private final String traceId;

  private ApiResponse(boolean success, T data, String message, String traceId) {
    this.success = success;
    this.data = data;
    this.message = message;
    this.timestamp = Instant.now();
    this.traceId = traceId;
  }

  /**
   * Creates a success response with data.
   *
   * @param data the response payload
   * @param <T> the type of the payload
   * @return an ApiResponse wrapping the data
   */
  public static <T> ApiResponse<T> success(T data) {
    return new ApiResponse<>(true, data, null, null);
  }

  /**
   * Creates a success response with data and a message.
   *
   * @param data the response payload
   * @param message a human-readable message
   * @param <T> the type of the payload
   * @return an ApiResponse wrapping the data and message
   */
  public static <T> ApiResponse<T> success(T data, String message) {
    return new ApiResponse<>(true, data, message, null);
  }

  /**
   * Creates a success response with data, message, and trace ID.
   *
   * @param data the response payload
   * @param message a human-readable message
   * @param traceId the distributed trace ID
   * @param <T> the type of the payload
   * @return an ApiResponse wrapping all fields
   */
  public static <T> ApiResponse<T> success(T data, String message, String traceId) {
    return new ApiResponse<>(true, data, message, traceId);
  }

  public boolean isSuccess() {
    return success;
  }

  public T getData() {
    return data;
  }

  public String getMessage() {
    return message;
  }

  public Instant getTimestamp() {
    return timestamp;
  }

  public String getTraceId() {
    return traceId;
  }
}
