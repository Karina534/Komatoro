package org.example.komatoro.repository;

import org.example.komatoro.dto.TemporaryEntityDTO.UserDTO;
import org.example.komatoro.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface IUserRepository extends JpaRepository<User, Long> {
    Optional<User> findByEmail(String email);
    boolean existsByEmail(String email);
    boolean existsByOverrideEmail(String overrideEmail);
    Optional<User> findByGoogleSub(String googleSub);
}
