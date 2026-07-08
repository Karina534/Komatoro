package org.project.komatoroproductivity.repository;

import org.project.komatoroproductivity.model.Task;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ITaskRepository extends JpaRepository<Task, Long> {
    List<Task> findByUser_Id(Long userId);
    List<Task> findByFolder_Id(Long folderId);
    Optional<Task> findByIdAndUser_Id(Long taskId, Long userId);
    long countByFolder_Id(Long folderId);
}

