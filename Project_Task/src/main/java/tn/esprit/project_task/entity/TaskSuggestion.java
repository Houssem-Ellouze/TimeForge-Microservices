package tn.esprit.project_task.entity;

import lombok.*;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class TaskSuggestion {
    private String taskName;
    private String description;
    private int estimatedHours;
}
