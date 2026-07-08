package org.project.komatoroproductivity.repository;

import org.project.komatoroproductivity.model.Folder;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface IFolderRepo extends JpaRepository<Folder, Long> {
    List<Folder> findByUser_Id(Long userId);
    Optional<Folder> findByIdAndUser_Id(Long id, Long userId);
}
