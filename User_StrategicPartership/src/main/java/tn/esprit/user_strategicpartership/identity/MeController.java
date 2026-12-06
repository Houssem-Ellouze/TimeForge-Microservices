package tn.esprit.user_strategicpartership.identity;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import tn.esprit.user_strategicpartership.entity.Role;
import tn.esprit.user_strategicpartership.entity.User;

/** Compte de l'utilisateur connecté via Keycloak, créé ou relié à la première visite. */
@RestController
public class MeController {

    private final KeycloakAccounts accounts;

    public MeController(KeycloakAccounts accounts) {
        this.accounts = accounts;
    }

    @GetMapping("/users/me")
    public Me me(@AuthenticationPrincipal Jwt jwt) {
        User user = accounts.resolve(jwt);
        return new Me(user.getId(), user.getKeycloakId(), user.getName(), user.getEmail(), user.getRole());
    }

    /** Vue explicite : on choisit ce qui sort, au lieu de renvoyer l'entité entière. */
    public record Me(String id, String keycloakId, String name, String email, Role role) {
    }
}
