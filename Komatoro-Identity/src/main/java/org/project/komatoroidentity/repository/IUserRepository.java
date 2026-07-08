package org.project.komatoroidentity.repository;

import org.project.komatoroidentity.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface IUserRepository extends JpaRepository<User, Long> {
    Optional<User> findByEmail(String email);
    boolean existsByEmail(String email);
    boolean existsByOverrideEmail(String overrideEmail);
    Optional<User> findByGoogleSub(String googleSub);
}
