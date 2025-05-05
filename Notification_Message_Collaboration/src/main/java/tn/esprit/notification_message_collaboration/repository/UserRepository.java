package tn.esprit.notification_message_collaboration.repository;

import org.springframework.data.mongodb.repository.MongoRepository;
import tn.esprit.notification_message_collaboration.model.User;

public interface UserRepository extends MongoRepository<User, String> {
    User findByName(String name);
}
