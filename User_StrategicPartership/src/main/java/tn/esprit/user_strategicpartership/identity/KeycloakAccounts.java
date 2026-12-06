package tn.esprit.user_strategicpartership.identity;

import java.util.Optional;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.FindAndModifyOptions;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.index.Index;
import org.springframework.data.mongodb.core.index.PartialIndexFilter;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import tn.esprit.user_strategicpartership.entity.Role;
import tn.esprit.user_strategicpartership.entity.User;
import tn.esprit.user_strategicpartership.repository.UserRepository;

/**
 * Relie une identité Keycloak à un compte de ce service, à la première visite ("just-in-time provisioning").
 *
 * <p>Ordre de résolution : compte déjà relié (sub) → compte existant de même e-mail, seulement si Keycloak
 * certifie l'adresse (sinon, s'inscrire avec l'e-mail d'un autre suffirait à prendre son compte) → nouveau compte.
 */
@Slf4j
@Service
public class KeycloakAccounts {

    private final UserRepository users;
    private final MongoTemplate mongo;

    public KeycloakAccounts(UserRepository users, MongoTemplate mongo) {
        this.users = users;
        this.mongo = mongo;
    }

    /** Un sub ne peut désigner qu'un compte : l'index unique tranche entre deux premières visites simultanées. */
    @EventListener(ApplicationReadyEvent.class)
    void ensureIndex() {
        mongo.indexOps(User.class).ensureIndex(new Index("keycloakId", Sort.Direction.ASC).unique()
                .named("keycloakId_unique")
                .partial(PartialIndexFilter.of(Criteria.where("keycloakId").exists(true))));
    }

    public User resolve(Jwt jwt) {
        String subject = jwt.getSubject();
        return users.findByKeycloakId(subject)
                .or(() -> linkVerifiedEmail(jwt))
                .orElseGet(() -> create(jwt));
    }

    private Optional<User> linkVerifiedEmail(Jwt jwt) {
        String email = jwt.getClaimAsString("email");
        if (email == null || !Boolean.TRUE.equals(jwt.getClaimAsBoolean("email_verified"))) {
            return Optional.empty();
        }
        // Mise à jour conditionnelle et atomique : on ne relie qu'un compte qui ne l'est pas encore.
        Query unlinked = Query.query(Criteria.where("email").is(email).and("keycloakId").exists(false));
        User linked = mongo.findAndModify(unlinked, new Update().set("keycloakId", jwt.getSubject()),
                FindAndModifyOptions.options().returnNew(true), User.class);
        if (linked == null && users.findByEmail(email).isPresent()) {
            // L'adresse appartient déjà à une autre identité Keycloak : on ne fusionne pas deux personnes.
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Adresse e-mail déjà reliée à un autre compte");
        }
        if (linked != null) {
            log.info("Compte existant relié à Keycloak (id={})", linked.getId());
        }
        return Optional.ofNullable(linked);
    }

    private User create(Jwt jwt) {
        User user = new User();
        user.setKeycloakId(jwt.getSubject());
        user.setName(displayName(jwt));
        user.setEmail(jwt.getClaimAsString("email"));
        user.setRole(Role.EMPLOYEE);
        user.setProvider("keycloak");
        try {
            User created = users.insert(user);
            log.info("Compte créé depuis Keycloak (id={})", created.getId());
            return created;
        } catch (DuplicateKeyException concurrentFirstVisit) {
            return users.findByKeycloakId(jwt.getSubject()).orElseThrow();
        }
    }

    private static String displayName(Jwt jwt) {
        String name = jwt.getClaimAsString("name");
        return name != null && !name.isBlank() ? name : jwt.getClaimAsString("preferred_username");
    }
}
