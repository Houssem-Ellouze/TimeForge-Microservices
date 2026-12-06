package tn.esprit.project_task.integration;

import java.util.LinkedHashSet;
import java.util.Set;

import lombok.extern.slf4j.Slf4j;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.server.ResponseStatusException;
import tn.esprit.project_task.entity.Project;
import tn.esprit.project_task.repository.ProjectRepository;

/**
 * Cycle de vie d'un projet et de ses membres, et les événements qui le décrivent. Chaque changement et son
 * événement sont écrits dans la même transaction (outbox) : jamais de canal de discussion pour un projet qui
 * n'existe pas, ni de projet sans canal.
 *
 * <p>Un projet créé avec un jeton Keycloak a un propriétaire ; lui seul gère les membres et la suppression.
 * Un projet créé par l'ancien login (déprécié) n'a pas d'identité commune : pas d'événement, donc pas de canal.
 */
@Slf4j
@Service
public class ProjectMembership {

    /** Même plafond que les canaux de discussion : au-delà, le groupe ne serait plus utilisable. */
    static final int MAX_MEMBERS = 200;

    private final ProjectRepository projects;
    private final MongoTemplate mongo;
    private final TransactionTemplate transaction;
    private final Outbox outbox;

    public ProjectMembership(ProjectRepository projects, MongoTemplate mongo, TransactionTemplate transaction,
                             Outbox outbox) {
        this.projects = projects;
        this.mongo = mongo;
        this.transaction = transaction;
        this.outbox = outbox;
    }

    public Project create(Project project, String callerId) {
        project.setOwnerId(callerId);
        project.setMemberIds(callerId == null ? new LinkedHashSet<>() : new LinkedHashSet<>(Set.of(callerId)));
        return transaction.execute(status -> {
            Project saved = projects.save(project);
            if (callerId != null) {
                outbox.add(ProjectEvents.CREATED,
                        new ProjectEvents.ProjectCreated(saved.getProject_id(), saved.getTitle(), callerId, Set.of()));
            }
            return saved;
        });
    }

    /** Modification du contenu : propriétaire et membres ne changent que par les routes dédiées. */
    public Project update(Project changes) {
        Project existing = require(changes.getProject_id());
        changes.setOwnerId(existing.getOwnerId());
        changes.setMemberIds(existing.getMemberIds());
        return projects.save(changes);
    }

    public void delete(String projectId, String callerId) {
        Project project = require(projectId);
        requireOwner(project, callerId);
        transaction.executeWithoutResult(status -> {
            projects.deleteById(projectId);
            if (project.getOwnerId() != null) {
                outbox.add(ProjectEvents.DELETED, new ProjectEvents.ProjectDeleted(projectId));
            }
        });
    }

    public Project addMember(String projectId, String userId, String callerId) {
        Project project = require(projectId);
        requireOwner(project, callerId);
        requireIdentity(project);
        if (project.getMemberIds().size() >= MAX_MEMBERS) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Projet complet (" + MAX_MEMBERS + " membres)");
        }
        transaction.executeWithoutResult(status -> {
            // Condition dans la requête : deux ajouts simultanés du même membre ne publient qu'un événement.
            Query notMember = Query.query(Criteria.where("_id").is(projectId).and("memberIds").ne(userId));
            if (mongo.updateFirst(notMember, new Update().addToSet("memberIds", userId), Project.class)
                    .getModifiedCount() == 1) {
                outbox.add(ProjectEvents.MEMBER_ADDED, new ProjectEvents.MemberChanged(projectId, userId));
            }
        });
        return require(projectId);
    }

    public Project removeMember(String projectId, String userId, String callerId) {
        Project project = require(projectId);
        requireOwner(project, callerId);
        requireIdentity(project);
        if (userId.equals(project.getOwnerId())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Le propriétaire ne peut pas être retiré");
        }
        transaction.executeWithoutResult(status -> {
            Query member = Query.query(Criteria.where("_id").is(projectId).and("memberIds").is(userId));
            if (mongo.updateFirst(member, new Update().pull("memberIds", userId), Project.class)
                    .getModifiedCount() == 1) {
                outbox.add(ProjectEvents.MEMBER_REMOVED, new ProjectEvents.MemberChanged(projectId, userId));
            }
        });
        return require(projectId);
    }

    private Project require(String projectId) {
        return projects.findById(projectId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Projet introuvable"));
    }

    private static void requireOwner(Project project, String callerId) {
        if (project.getOwnerId() != null && !project.getOwnerId().equals(callerId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Réservé au propriétaire du projet");
        }
    }

    private static void requireIdentity(Project project) {
        if (project.getOwnerId() == null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Projet créé avec l'ancien login : membres gérés par identifiant Keycloak uniquement");
        }
    }
}
