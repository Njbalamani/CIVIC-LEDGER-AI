package gov.civicledger.web;

import gov.civicledger.dto.AnalyticsDtos;
import gov.civicledger.dto.ProjectDtos;
import gov.civicledger.dto.PublicDtos;
import gov.civicledger.service.PublicService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/public")
public class PublicController {

    private final PublicService service;

    public PublicController(PublicService service) {
        this.service = service;
    }

    @GetMapping("/overview")
    public PublicDtos.PublicOverview overview(@RequestParam(required = false) Integer year) {
        return service.overview(year);
    }

    @GetMapping("/projects")
    public List<ProjectDtos.ProjectView> projects() {
        return service.projects();
    }

    @GetMapping("/projects/{id}")
    public ProjectDtos.ProjectDetail project(@PathVariable Long id) {
        return service.project(id);
    }

    @GetMapping("/reports")
    public List<PublicDtos.PublicReportView> reports() {
        return service.publicReports();
    }

    @GetMapping("/procurement")
    public List<PublicDtos.PublicTender> procurement(@RequestParam(required = false) String q) {
        return service.procurement(q);
    }

    @GetMapping("/departments")
    public List<AnalyticsDtos.DepartmentSpendRow> departments(@RequestParam(required = false) Integer year) {
        return service.departmentSpendingPublic(year);
    }
}
