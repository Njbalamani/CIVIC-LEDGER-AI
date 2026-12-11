package gov.civicledger.web;

import com.fasterxml.jackson.databind.JsonNode;
import gov.civicledger.dto.AnalyticsDtos;
import gov.civicledger.service.AnalyticsService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/analytics")
@PreAuthorize("hasAnyRole('FINANCE_ADMIN','DEPARTMENT_OFFICER','PROCUREMENT_OFFICER','AUDITOR')")
public class AnalyticsController {

    private final AnalyticsService service;

    public AnalyticsController(AnalyticsService service) {
        this.service = service;
    }

    @GetMapping("/overview")
    public AnalyticsDtos.ExecutiveOverview overview(@RequestParam(required = false) Integer year) {
        return service.executiveOverview(year);
    }

    @GetMapping("/departments/{id}")
    public AnalyticsDtos.DepartmentDetail department(@PathVariable Long id,
                                                     @RequestParam(required = false) Integer year) {
        return service.departmentDetail(id, year);
    }

    @PostMapping("/forecast")
    public AnalyticsDtos.BudgetForecast forecast(@RequestParam(required = false) Integer year) {
        return service.forecast(year);
    }

    @PostMapping("/procurement-analysis")
    @PreAuthorize("hasAnyRole('FINANCE_ADMIN','PROCUREMENT_OFFICER','AUDITOR')")
    public JsonNode procurementAnalysis() {
        return service.procurementAnalysis();
    }

    @PostMapping("/project-risk/{id}")
    @PreAuthorize("hasAnyRole('FINANCE_ADMIN','AUDITOR','DEPARTMENT_OFFICER')")
    public JsonNode projectRisk(@PathVariable Long id) {
        return service.projectRisk(id);
    }

    @PostMapping("/summarize")
    public JsonNode summarize(@RequestParam(required = false) Integer year) {
        return service.summarize(year);
    }
}
