package com.sentinelcd.manifest.dto;

/** A parse or normalization warning tied to a source file. */
public record ManifestWarningDto(String sourcePath, String message, String severity) {}
