package tn.esprit.project_task.integration;

import java.util.Set;

/**
 * Contrat publié par ce service (v1). Les consommateurs, dont le service de collaboration qui en fait des
 * canaux de discussion, le vérifient dans leurs tests : un champ ne change pas de sens sans nouvelle version.
 */
public final class ProjectEvents {

    public static final String CREATED = "project.created.v1";
    public static final String MEMBER_ADDED = "project.member-added.v1";
    public static final String MEMBER_REMOVED = "project.member-removed.v1";
    public static final String DELETED = "project.deleted.v1";

    private ProjectEvents() {
    }

    public record ProjectCreated(String projectId, String title, String ownerId, Set<String> memberIds) {
    }

    public record MemberChanged(String projectId, String userId) {
    }

    public record ProjectDeleted(String projectId) {
    }
}
