package com.sentinelcd.manifest.controller;

import com.sentinelcd.common.api.response.ApiResponse;
import com.sentinelcd.manifest.dto.AnalyzeManifestsRequest;
import com.sentinelcd.manifest.dto.ManifestAnalyzeResponse;
import com.sentinelcd.manifest.service.K8sManifestAnalysisService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/manifests")
public class ManifestAnalyzeController {

  private final K8sManifestAnalysisService analysisService;

  public ManifestAnalyzeController(K8sManifestAnalysisService analysisService) {
    this.analysisService = analysisService;
  }

  @PostMapping("/analyze")
  public ResponseEntity<ApiResponse<ManifestAnalyzeResponse>> analyze(
      @Valid @RequestBody AnalyzeManifestsRequest body) {
    return ResponseEntity.ok(ApiResponse.success(analysisService.analyze(body)));
  }
}
