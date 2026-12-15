package com.weblens.controller;

import com.weblens.dto.AnalysisRequest;
import com.weblens.dto.AnalysisResponse;
import com.weblens.dto.AnalysisSummaryResponse;
import com.weblens.dto.ComparisonResponse;
import com.weblens.dto.FindingResponse;
import com.weblens.enums.Category;
import com.weblens.enums.Severity;
import com.weblens.service.AnalysisService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * REST API controller exposing website quality analysis operations.
 */
@RestController
@RequestMapping("/api/analyses")
@Tag(name = "Website Analyses", description = "Web sitesi analizlerini başlatma, listeleme, karşılaştırma ve silme uç noktaları")
public class AnalysisController {

    private final AnalysisService analysisService;

    public AnalysisController(AnalysisService analysisService) {
        this.analysisService = analysisService;
    }

    @PostMapping
    @Operation(summary = "Yeni analiz başlatır", description = "Verilen URL'yi inceler, puanları hesaplar ve veritabanına kaydeder.")
    public ResponseEntity<AnalysisResponse> createAnalysis(@Valid @RequestBody AnalysisRequest request) {
        AnalysisResponse response = analysisService.analyzeUrl(request.getUrl());
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping
    @Operation(summary = "Analiz geçmişini getirir")
    public ResponseEntity<List<AnalysisSummaryResponse>> listAnalyses(
            @RequestParam(required = false) String query) {
        return ResponseEntity.ok(analysisService.getAllAnalyses(query));
    }

    @GetMapping("/compare")
    @Operation(summary = "İki analizi karşılaştırır")
    public ResponseEntity<ComparisonResponse> compareAnalyses(
            @RequestParam Long firstId,
            @RequestParam Long secondId) {
        return ResponseEntity.ok(analysisService.compareAnalyses(firstId, secondId));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Analiz detayını getirir")
    public ResponseEntity<AnalysisResponse> getAnalysis(@PathVariable Long id) {
        return ResponseEntity.ok(analysisService.getAnalysisById(id));
    }

    @GetMapping("/{id}/findings")
    @Operation(summary = "Analiz bulgularını listeler")
    public ResponseEntity<List<FindingResponse>> getAnalysisFindings(
            @PathVariable Long id,
            @RequestParam(required = false) Category category,
            @RequestParam(required = false) Severity severity) {
        return ResponseEntity.ok(analysisService.getFindings(id, category, severity));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Analizi siler")
    public ResponseEntity<Void> deleteAnalysis(@PathVariable Long id) {
        analysisService.deleteAnalysis(id);
        return ResponseEntity.noContent().build();
    }
}
