package tn.esprit.project_task.service;


import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;
import tn.esprit.project_task.FullProjectResponse;
import tn.esprit.project_task.client.UserClient;
import tn.esprit.project_task.entity.Board;
import tn.esprit.project_task.entity.Project;
import tn.esprit.project_task.entity.Task;
import tn.esprit.project_task.repository.BoardRepository;
import tn.esprit.project_task.repository.ProjectRepository;
import tn.esprit.project_task.repository.TaskRepository;
import java.util.*;
import java.util.stream.Collectors;


@Service
@AllArgsConstructor
public class ProjectImpl implements IService{

    private final BoardRepository boardRepository;
    private final TaskRepository taskRepository;
    private ProjectRepository projectRepository;
    private UserClient userClient;


    public List<Project> getAllProjects() {
        return projectRepository.findAll();
    }

    public Optional<Project> getProjectById(String id) {

        return projectRepository.findById(id);
    }

    public Project createProject(Project project) {
        return projectRepository.save(project);
    }

    public void deleteProject(String id) {
        projectRepository.deleteById(id);
    }
    public Project update(Project project) {

        return projectRepository.save(project);
    }



    @Override
    public List<Task> getTaskProjects(String id) {
        Project project = getProjectById(id).get();
        return project.getTasks();
    }

    @Override
    public List<Project> getProjectsNotInBoard() {

        List<Project> projects = projectRepository.findAll();
        List<Board> boradList =boardRepository.findAll();
        List<String> idBorjectsInBorad = new ArrayList<>();
        if(!boradList.isEmpty() && boradList!=null){
            boradList.forEach(board -> {
                idBorjectsInBorad.add(board.getProject().getProject_id());
            });
        }


        return projects.stream()
                .filter(project -> !idBorjectsInBorad.contains(project.getProject_id()))
                .collect(Collectors.toList());
    }


    public FullProjectResponse findProjectsWithUsers(String projet_id) {
        var project = projectRepository.findById(projet_id)
                .orElse(Project.builder()
                        .title ( "" )
                        .description ( "" )
                        .build());

        var users = userClient.fundAllUsersByProjects(projet_id); // Corrigé ici

        return FullProjectResponse.builder()
                .title (project.getTitle ())
                .description ( project.getDescription () )
                .users ( users )
                .build ();
    }

}