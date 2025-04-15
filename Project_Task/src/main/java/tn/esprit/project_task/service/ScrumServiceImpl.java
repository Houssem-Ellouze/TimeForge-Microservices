package tn.esprit.project_task.service;

import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;
import tn.esprit.project_task.client.User;
import tn.esprit.project_task.client.UserClient;
import tn.esprit.project_task.entity.Project;
import tn.esprit.project_task.entity.Sprint;
import tn.esprit.project_task.repository.ProjectRepository;
import tn.esprit.project_task.repository.SprintRepository;

import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
@AllArgsConstructor
public class ScrumServiceImpl implements IScrumService {

    private SprintRepository sprintRepository;
    private UserClient userClient;
    private ProjectRepository projectRepository;
//
//
//
//
//
//    public void assignProjectToDeveloper(String projectId, String devId) {
//        User developer = userClient.getUserById(String.valueOf(devId));
//        if (developer == null || !developer.isEmployee()) {
//            throw new RuntimeException("Invalid developer or role.");
//        }
//
//        Project project = projectRepository.findById(projectId)
//                .orElseThrow(() -> new RuntimeException("Project not found"));
//
//        developer.getProjects().add(project);
//        userClient.updateUser(developer.getId(), developer); // Call PUT method in user-service
//    }
//
//    public void assignProjectToScrumMaster(String projectId, String name) {
//        List<User> allUsers = userClient.getAllUsers();
//        Optional<User> scrumMasterOpt = allUsers.stream()
//                .filter(user -> user.isManager()
//                        && user.getName().equalsIgnoreCase(name + " " ))
//                .findFirst();
//
//        if (scrumMasterOpt.isEmpty()) {
//            throw new RuntimeException("Scrum Master not found.");
//        }
//
//        User scrumMaster = scrumMasterOpt.get();
//        Project project = projectRepository.findById(projectId)
//                .orElseThrow(() -> new RuntimeException("Project not found"));
//
//        scrumMaster.getProjects().add(project);
//        userClient.updateUser(scrumMaster.getId(), scrumMaster);
//    }
//
//    public List<Project> getProjectsByScrumMaster(String name) {
//        List<User> allUsers = userClient.getAllUsers();
//        return allUsers.stream()
//                .filter(user -> user.isManager()
//                        && user.getName().equalsIgnoreCase(name + " " ))
//                .findFirst()
//                .map(User::getProjects)
//                .orElse(Collections.emptyList());
//    }

//    public void addSprintAndAssignToProject(Sprint sprint, String idProject) {
//        Project project = projectRepository.findById(idProject)
//                .orElseThrow(() -> new RuntimeException("Project not found"));
//
//        sprint.setP(project);
//        sprintRepository.save(sprint);
//
//        project.getSprints().add(sprint);
//        projectRepository.save(project);
//    }

//    public void getProjectsCurrentSprints() {
//        List<Project> allProjects = projectRepository.findAll();
//        for (Project project : allProjects) {
//            List<Sprint> currentSprints = project.getSprints().stream()
//                    .filter(Sprint::isCurrent) // suppose méthode isCurrent dans Sprint
//                    .collect(Collectors.toList());
//
//            System.out.println("Project: " + project.getTitle());
//            currentSprints.forEach(sprint -> System.out.println(" - Sprint: " + sprint.getName()));
//        }
//    }
//}

}
