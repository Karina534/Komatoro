package org.project.komatoroproductivity.service;

import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.project.komatoroproductivity.dto.request.folder.CreateFolder;
import org.project.komatoroproductivity.dto.request.folder.UpdateFolder;
import org.project.komatoroproductivity.dto.response.folder.FolderDto;
import org.project.komatoroproductivity.dto.response.folder.FolderWithTasks;
import org.project.komatoroproductivity.exception.NotFoundException;
import org.project.komatoroproductivity.exception.OwningDeniedException;
import org.project.komatoroproductivity.mapper.TaskMapper;
import org.project.komatoroproductivity.model.Folder;
import org.project.komatoroproductivity.model.Task;
import org.project.komatoroproductivity.model.User;
import org.project.komatoroproductivity.repository.IFolderRepo;
import org.project.komatoroproductivity.repository.ITaskRepository;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;

import java.util.List;

@Transactional
@Service
@RequiredArgsConstructor
public class FolderService implements IFolderService {
    private final IFolderRepo folderRepo;
    private final ITaskRepository taskRepository;
    private final TaskMapper taskMapper;
    private final IUserService userService;

    @Override
    public FolderDto createFolder(UserDetails userDetails, CreateFolder folderRequest) {
        User user = userService.getUserFromUserDetails(userDetails);

        Folder folder = new Folder(user, folderRequest.title());
        if (folderRequest.color() != null) {
            folder.setColor(folderRequest.color());
        }

        Folder saved = folderRepo.save(folder);
        return toFolderResponse(saved);
    }

    @Override
    public FolderDto updateFolder(UserDetails userDetails, UpdateFolder folderRequest, Long id) {
        User user = userService.getUserFromUserDetails(userDetails);
        Folder folder = getOwnedFolder(id, user);

        if (folderRequest.title() != null) {
            folder.setTitle(folderRequest.title());
        }
        if (folderRequest.color() != null) {
            folder.setColor(folderRequest.color());
        }

        Folder saved = folderRepo.save(folder);
        return toFolderResponse(saved);
    }

    @Override
    public void deleteFolder(UserDetails userDetails, Long id) {
        User user = userService.getUserFromUserDetails(userDetails);
        Folder folder = getOwnedFolder(id, user);
        folderRepo.delete(folder);
    }

    @Override
    public FolderWithTasks getFolderWithTasks(UserDetails userDetails, Long id) {
        User user = userService.getUserFromUserDetails(userDetails);
        Folder folder = getOwnedFolder(id, user);

        List<Task> tasks = taskRepository.findByFolder_Id(folder.getId());
        return new FolderWithTasks(
                folder.getTitle(),
                folder.getColor(),
                folder.getTaskLimit(),
                folder.getCreatedAt(),
                folder.getUpdatedAt(),
                taskMapper.toListResponse(tasks)
        );
    }

    protected FolderDto toFolderResponse(Folder folder){
        return new FolderDto(
                folder.getId(),
                folder.getTitle(),
                folder.getColor(),
                folder.getTaskLimit(),
                folder.getCreatedAt(),
                folder.getUpdatedAt()
        );
    }

    private Folder getOwnedFolder(Long folderId, User user) {
        Folder folder = folderRepo.findById(folderId)
                .orElseThrow(() -> new NotFoundException(folderId, Folder.class));

        if (!folder.getUser().equals(user)) {
            throw new OwningDeniedException();
        }

        return folder;
    }
}
