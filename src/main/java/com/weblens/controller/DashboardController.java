package com.weblens.controller;

import com.weblens.dto.AnalysisRequest;
import com.weblens.dto.AnalysisResponse;
import com.weblens.dto.AnalysisSummaryResponse;
import com.weblens.dto.ComparisonResponse;
import com.weblens.enums.Category;
import com.weblens.enums.Severity;
import com.weblens.exception.InvalidUrlException;
import com.weblens.exception.ResourceNotFoundException;
import com.weblens.exception.WebsiteFetchException;
import com.weblens.service.AnalysisService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

/**
 * Spring MVC controller rendering Thymeleaf views for the WebLens web interface.
 */
@Controller
public class DashboardController {

    private final AnalysisService analysisService;

    public DashboardController(AnalysisService analysisService) {
        this.analysisService = analysisService;
    }

    @GetMapping("/")
    public String home(Model model) {
        List<AnalysisSummaryResponse> recentAnalyses = analysisService.getAllAnalyses(null);
        if (!model.containsAttribute("analysisRequest")) {
            model.addAttribute("analysisRequest", new AnalysisRequest());
        }
        model.addAttribute("recentAnalyses", recentAnalyses.stream().limit(6).toList());
        model.addAttribute("totalAnalyses", recentAnalyses.size());
        model.addAttribute("averageScore", computeAverageScore(recentAnalyses));
        model.addAttribute("categories", Category.values());
        return "index";
    }

    @PostMapping("/analyze")
    public String runAnalysis(
            @Valid @ModelAttribute("analysisRequest") AnalysisRequest analysisRequest,
            BindingResult bindingResult,
            Model model,
            RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            return homeWithRecentData(model);
        }

        try {
            AnalysisResponse response = analysisService.analyzeUrl(analysisRequest.getUrl());
            redirectAttributes.addFlashAttribute("successMessage",
                    "Analiz tamamlandı: " + response.url());
            return "redirect:/analyses/" + response.id();
        } catch (InvalidUrlException | WebsiteFetchException ex) {
            model.addAttribute("errorMessage", ex.getMessage());
            return homeWithRecentData(model);
        }
    }

    @GetMapping("/analyses/{id}")
    public String analysisDetail(
            @PathVariable Long id,
            @RequestParam(required = false) Category category,
            @RequestParam(required = false) Severity severity,
            Model model,
            RedirectAttributes redirectAttributes) {
        try {
            AnalysisResponse analysis = analysisService.getAnalysisById(id);
            model.addAttribute("analysis", analysis);
            model.addAttribute("findings", analysisService.getFindings(id, category, severity));
            model.addAttribute("selectedCategory", category);
            model.addAttribute("selectedSeverity", severity);
            model.addAttribute("categories", Category.values());
            model.addAttribute("severities", Severity.values());
            model.addAttribute("allAnalyses", analysisService.getAllAnalyses(null));
            return "analysis-detail";
        } catch (ResourceNotFoundException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
            return "redirect:/history";
        }
    }

    @GetMapping("/history")
    public String history(@RequestParam(required = false) String query, Model model) {
        List<AnalysisSummaryResponse> analyses = analysisService.getAllAnalyses(query);
        model.addAttribute("analyses", analyses);
        model.addAttribute("query", query);
        return "history";
    }

    @PostMapping("/analyses/{id}/delete")
    public String deleteAnalysis(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            analysisService.deleteAnalysis(id);
            redirectAttributes.addFlashAttribute("successMessage", "Analiz kaydı silindi (#" + id + ").");
        } catch (ResourceNotFoundException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/history";
    }

    @GetMapping("/compare")
    public String compare(
            @RequestParam(required = false) Long firstId,
            @RequestParam(required = false) Long secondId,
            Model model) {
        List<AnalysisSummaryResponse> analyses = analysisService.getAllAnalyses(null);
        model.addAttribute("analyses", analyses);
        model.addAttribute("firstId", firstId);
        model.addAttribute("secondId", secondId);
        model.addAttribute("categories", Category.values());

        if (firstId != null && secondId != null) {
            try {
                ComparisonResponse comparison = analysisService.compareAnalyses(firstId, secondId);
                model.addAttribute("comparison", comparison);
            } catch (ResourceNotFoundException | InvalidUrlException ex) {
                model.addAttribute("errorMessage", ex.getMessage());
            }
        }
        return "compare";
    }

    private String homeWithRecentData(Model model) {
        List<AnalysisSummaryResponse> recentAnalyses = analysisService.getAllAnalyses(null);
        model.addAttribute("recentAnalyses", recentAnalyses.stream().limit(6).toList());
        model.addAttribute("totalAnalyses", recentAnalyses.size());
        model.addAttribute("averageScore", computeAverageScore(recentAnalyses));
        model.addAttribute("categories", Category.values());
        return "index";
    }

    private double computeAverageScore(List<AnalysisSummaryResponse> analyses) {
        if (analyses.isEmpty()) {
            return 0.0;
        }
        double avg = analyses.stream()
                .mapToDouble(a -> a.overallScore() != null ? a.overallScore() : 0.0)
                .average()
                .orElse(0.0);
        return Math.round(avg * 10.0) / 10.0;
    }
}
