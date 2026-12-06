package tn.esprit.project_task.controller;

import lombok.AllArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tn.esprit.project_task.dto.EstimateResult;
import tn.esprit.project_task.entity.Project;
import tn.esprit.project_task.dto.ProjectEstimationRequest;
import tn.esprit.project_task.entity.Task;
import tn.esprit.project_task.repository.ProjectRepository;
import tn.esprit.project_task.service.ProjectEstimationService;
import tn.esprit.project_task.service.ProjectImpl;
import tn.esprit.project_task.integration.ProjectMembership;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/projects")
//http://localhost:8400/timeforge/swagger-ui/index.html#/
@AllArgsConstructor
public class ProjectController {

    private final ProjectImpl projectService;
    private final ProjectEstimationService estimationService;
    private final ProjectMembership membership;
    private ProjectRepository projectRepository;

    @GetMapping
    public List<Project> getAllProjects() {
        return projectService.getAllProjects();
    }

    @GetMapping("/{id}")
    public Optional<Project> getProjectById(@PathVariable String id) {
        return projectService.getProjectById(id);
    }

    /** Avec un jeton Keycloak, l'appelant devient propriétaire et un canal de discussion est créé. */
    @PostMapping("/create")
    public Project createProject(@RequestBody Project project, @AuthenticationPrincipal Jwt caller) {
        return membership.create(project, callerId(caller));
    }

    @DeleteMapping("/{id}")
    public void deleteProject(@PathVariable String id, @AuthenticationPrincipal Jwt caller) {
        membership.delete(id, callerId(caller));
    }

    /** Membres par identifiant Keycloak (sub), réservé au propriétaire ; le canal du projet suit. */
    @PostMapping("/{id}/members/{userId}")
    public Project addMember(@PathVariable String id, @PathVariable String userId, @AuthenticationPrincipal Jwt caller) {
        return membership.addMember(id, userId, callerId(caller));
    }

    @DeleteMapping("/{id}/members/{userId}")
    public Project removeMember(@PathVariable String id, @PathVariable String userId, @AuthenticationPrincipal Jwt caller) {
        return membership.removeMember(id, userId, callerId(caller));
    }

    private static String callerId(Jwt caller) {
        return caller == null ? null : caller.getSubject();
    }

    @PutMapping("/update")
    public Project updateProject(@RequestBody Project project) {
        return membership.update(project);
    }
    @GetMapping("/dashboard-stats")
    public ResponseEntity<Map<String, Object>> getDashboardStats() {
        return ResponseEntity.ok(projectService.getDashboardStats());
    }


    @GetMapping("/{id}/tasks")
    public List<Task> getTasksByProject(@PathVariable String id) {
        return projectService.getTaskProjects(id);
    }

    @PostMapping("/estimate")
    public EstimateResult estimateProject(@RequestBody ProjectEstimationRequest request) {
        return estimationService.estimateProject(request);
    }

    @GetMapping("/{id}/estimate")
    public EstimateResult estimateExistingProject(@PathVariable String id) {
        Project project = projectService.getProjectById(id).orElseThrow();
        ProjectEstimationRequest request = new ProjectEstimationRequest();
        request.setDescription(project.getDescription());
        request.setStartDate(project.getStartDate());
        request.setEndDate(project.getEndDate());
        request.setCategory(project.getCategorytitle());
        return estimationService.estimateProject(request);
    }

    @GetMapping("/getProjectsNotInBoard")
    public List<Project> getProjectsNotInBoard() {
        return projectService.getProjectsNotInBoard();
    }





    }