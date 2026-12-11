package gov.civicledger.web;

import gov.civicledger.dto.ProjectDtos;
import gov.civicledger.security.CurrentUser;
import gov.civicledger.service.ProjectService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/projects")
@PreAuthorize("hasAnyRole('FINANCE_ADMIN','DEPARTMENT_OFFICER','PROCUREMENT_OFFICER','AUDITOR')")
public class ProjectController {

    private final ProjectService service;
    private final CurrentUser currentUser;

    public ProjectController(ProjectService service, CurrentUser currentUser) {
        this.service = service;
        this.currentUser = currentUser;
    }

    @GetMapping
    public List<ProjectDtos.ProjectView> list() {
        return service.list();
    }

    @GetMapping("/{id}")
    public ProjectDtos.ProjectDetail detail(@PathVariable Long id) {
        return service.detail(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('FINANCE_ADMIN','DEPARTMENT_OFFICER')")
    public ProjectDtos.ProjectView create(@Valid @RequestBody ProjectDtos.CreateProjectRequest req) {
        return service.create(req, currentUser.username());
    }

    @PatchMapping("/{id}/progress")
    @PreAuthorize("hasAnyRole('FINANCE_ADMIN','DEPARTMENT_OFFICER')")
    public ProjectDtos.ProjectView updateProgress(@PathVariable Long id,
                                                  @Valid @RequestBody ProjectDtos.UpdateProgressRequest req) {
        return service.updateProgress(id, req, currentUser.username());
    }

    @PostMapping("/{id}/milestones")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('FINANCE_ADMIN','DEPARTMENT_OFFICER')")
    public ProjectDtos.MilestoneView addMilestone(@PathVariable Long id,
                                                  @Valid @RequestBody ProjectDtos.CreateMilestoneRequest req) {
        return service.addMilestone(id, req, currentUser.username());
    }

    @PostMapping("/milestones/{milestoneId}/complete")
    @PreAuthorize("hasAnyRole('FINANCE_ADMIN','DEPARTMENT_OFFICER')")
    public ProjectDtos.MilestoneView completeMilestone(@PathVariable Long milestoneId) {
        return service.completeMilestone(milestoneId, currentUser.username());
    }
}
