package org.project.komatoroproductivity.service;

import org.project.komatoroproductivity.dto.request.folder.CreateFolder;
import org.project.komatoroproductivity.dto.request.folder.UpdateFolder;
import org.project.komatoroproductivity.dto.response.folder.FolderDto;
import org.project.komatoroproductivity.dto.response.folder.FolderWithTasks;
import org.springframework.security.core.userdetails.UserDetails;

public interface IFolderService {
    FolderDto createFolder(UserDetails userDetails, CreateFolder folder);
    FolderDto updateFolder(UserDetails userDetails, UpdateFolder folder, Long id);
    void deleteFolder(UserDetails userDetails, Long id);
    FolderWithTasks getFolderWithTasks(UserDetails userDetails, Long id);
}
