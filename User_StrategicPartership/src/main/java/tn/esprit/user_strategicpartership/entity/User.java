package tn.esprit.user_strategicpartership.entity;

import java.time.LocalDateTime;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.*;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;

@Document(collection = "users")
@CompoundIndex(name = "search_idx", def = "{'name': 1, 'email': 1}")
@Data
@AllArgsConstructor
@NoArgsConstructor
public class User{
    @Id
    private String id;
    private String photoBase64;  // Stores Base64-encoded image
    private String photoContentType;
    private String name;
    private String email;
    // Lu à l'inscription, jamais renvoyé : même haché, un mot de passe ne sort pas de l'API.
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private String password;
    private String workspaceId;
    private String collaborationId;
    private String goalId;
    private String projectId;
    private Role role;
    // Jeton de réinitialisation : le renvoyer permettrait à n'importe qui de changer le mot de passe.
    @JsonIgnore
    private String resetToken;
    @JsonIgnore
    private LocalDateTime resetTokenExpiration;
    private String provider;
    private String providerId;
    // Identifiant Keycloak (claim "sub") : la même personne dans tous les services de la plateforme.
    private String keycloakId;
    private boolean isManager() {
        return this.role == Role.MANAGER;
    }
    private boolean isEmployee() {
        return this.role == Role.EMPLOYEE;
    }
    private boolean isAdmin() {
        return this.role == Role.ADMIN;
    }
}
