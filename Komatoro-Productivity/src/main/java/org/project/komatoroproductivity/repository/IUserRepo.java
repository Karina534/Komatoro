package org.project.komatoroproductivity.repository;

import org.project.komatoroproductivity.model.User;
import org.springframework.data.jpa.repository.JpaRepository;

public interface IUserRepo extends JpaRepository<User, Long> {
}
