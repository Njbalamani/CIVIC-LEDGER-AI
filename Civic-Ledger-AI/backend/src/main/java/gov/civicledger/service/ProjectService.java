package gov.civicledger.service;

import gov.civicledger.domain.*;
import gov.civicledger.dto.ProjectDtos;
import gov.civicledger.exception.NotFoundException;
import gov.civicledger.repo.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Service
public class ProjectService {

    private final PublicProjectRepository projects;
    private final GovernmentDepartmentRepository departments;
    private final ProjectMilestoneRepository milestones;
    private final ExpenditureRepository expenditures;
    private final ExpenditureService expenditureService;
    private final AuditTrailService audit;

    public ProjectService(PublicProjectRepository projects, GovernmentDepartmentRepository departments,
                          ProjectMilestoneRepository milestones, ExpenditureRepository expenditures,
                          ExpenditureService expenditureService, AuditTrailService audit) {
        this.projects = projects;
        this.departments = departments;
        this.milestones = milestones;
        this.expenditures = expenditures;
        this.expenditureService = expenditureService;
        this.audit = audit;
    }

    @Transactional(readOnly = true)
    public List<ProjectDtos.ProjectView> list() {
        return projects.findAllByOrderByPlannedEndAsc().stream().map(this::view).toList();
    }

    @Transactional(readOnly = true)
    public ProjectDtos.ProjectDetail detail(Long id) {
        PublicProject p = require(id);
        return new ProjectDtos.ProjectDetail(view(p), milestones(p), expenditures(p));
    }

    @Transactional(readOnly = true)
    public ProjectDtos.ProjectDetail publicDetail(Long id) {
        PublicProject p = require(id);
        if (!p.isPublicVisible()) {
            throw new NotFoundException("Project not found");
        }
        return new ProjectDtos.ProjectDetail(view(p), milestones(p), List.of());
    }

    @Transactional
    public ProjectDtos.ProjectView create(ProjectDtos.CreateProjectRequest req, String actor) {
        if (req.plannedStart() != null && req.plannedEnd() != null && req.plannedStart().isAfter(req.plannedEnd())) {
            throw new IllegalArgumentException("Planned start must be before planned end");
        }
        GovernmentDepartment dept = departments.findById(req.departmentId())
                .orElseThrow(() -> new NotFoundException("Department not found"));
        PublicProject p = new PublicProject();
        p.setCode(req.code());
        p.setName(req.name());
        p.setDepartment(dept);
        p.setDescription(req.description());
        p.setStatus(DomainEnums.ProjectStatus.PLANNED);
        p.setPlannedStart(req.plannedStart());
        p.setPlannedEnd(req.plannedEnd());
        p.setApprovedBudget(Money.amount(req.approvedBudget()));
        p.setLocation(req.location());
        p.setPublicVisible(!Boolean.FALSE.equals(req.publicVisible()));
        projects.save(p);
        audit.record(actor, "CREATE", "PublicProject", p.getId(),
                "Created project " + p.getCode() + " budget " + p.getApprovedBudget());
        return view(p);
    }

    @Transactional
    public ProjectDtos.ProjectView updateProgress(Long id, ProjectDtos.UpdateProgressRequest req, String actor) {
        PublicProject p = require(id);
        if (req.progressPercent().compareTo(BigDecimal.valueOf(100)) > 0) {
            throw new IllegalArgumentException("Progress cannot exceed 100 percent");
        }
        p.setProgressPercent(req.progressPercent());
        if (req.status() != null) {
            p.setStatus(req.status());
            if (req.status() == DomainEnums.ProjectStatus.COMPLETED) {
                p.setProgressPercent(BigDecimal.valueOf(100));
                p.setActualEnd(LocalDate.now());
            }
        }
        audit.record(actor, "UPDATE_PROGRESS", "PublicProject", id,
                "Progress set to " + p.getProgressPercent() + "%");
        return view(p);
    }

    @Transactional
    public ProjectDtos.MilestoneView addMilestone(Long projectId, ProjectDtos.CreateMilestoneRequest req, String actor) {
        PublicProject p = require(projectId);
        ProjectMilestone m = new ProjectMilestone();
        m.setProject(p);
        m.setTitle(req.title());
        m.setPlannedDate(req.plannedDate());
        m.setBudgetAmount(req.budgetAmount() == null ? null : Money.amount(req.budgetAmount()));
        m.setNotes(req.notes());
        m.setStatus(DomainEnums.MilestoneStatus.PENDING);
        milestones.save(m);
        audit.record(actor, "CREATE", "ProjectMilestone", m.getId(),
                "Added milestone " + m.getTitle() + " to project " + p.getCode());
        return view(m);
    }

    @Transactional
    public ProjectDtos.MilestoneView completeMilestone(Long id, String actor) {
        ProjectMilestone m = milestones.findById(id)
                .orElseThrow(() -> new NotFoundException("Milestone not found"));
        m.setStatus(DomainEnums.MilestoneStatus.COMPLETED);
        m.setActualDate(LocalDate.now());
        audit.record(actor, "COMPLETE", "ProjectMilestone", id, "Completed milestone " + m.getTitle());
        return view(m);
    }

    private PublicProject require(Long id) {
        return projects.findById(id).orElseThrow(() -> new NotFoundException("Project not found"));
    }

    private List<ProjectDtos.MilestoneView> milestones(PublicProject p) {
        return milestones.findByProjectIdOrderByPlannedDateAsc(p.getId()).stream().map(this::view).toList();
    }

    private List<gov.civicledger.dto.FinanceDtos.ExpenditureView> expenditures(PublicProject p) {
        return expenditureService.list(null, null, p.getId());
    }

    public ProjectDtos.ProjectView view(PublicProject p) {
        BigDecimal spent = Money.amount(expenditures.sumForProject(p.getId()));
        BigDecimal budget = Money.amount(p.getApprovedBudget());
        BigDecimal variance = budget.subtract(spent);
        return new ProjectDtos.ProjectView(p.getId(), p.getCode(), p.getName(),
                p.getDepartment().getId(), p.getDepartment().getName(), p.getDescription(),
                p.getStatus().name(), p.getPlannedStart(), p.getPlannedEnd(),
                p.getActualStart(), p.getActualEnd(), budget, spent, variance,
                Money.percent(spent, budget), p.getLocation(), p.getProgressPercent(),
                p.isPublicVisible(), p.getCreatedAt());
    }

    private ProjectDtos.MilestoneView view(ProjectMilestone m) {
        return new ProjectDtos.MilestoneView(m.getId(), m.getProject().getId(), m.getTitle(),
                m.getPlannedDate(), m.getActualDate(), m.getStatus().name(),
                m.getBudgetAmount(), m.getSpentAmount(), m.getNotes());
    }
}
