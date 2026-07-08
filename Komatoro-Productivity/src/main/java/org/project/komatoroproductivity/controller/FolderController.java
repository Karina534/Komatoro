package org.project.komatoroproductivity.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.project.komatoroproductivity.dto.request.folder.CreateFolder;
import org.project.komatoroproductivity.dto.request.folder.UpdateFolder;
import org.project.komatoroproductivity.dto.response.folder.FolderDto;
import org.project.komatoroproductivity.dto.response.folder.FolderWithTasks;
import org.project.komatoroproductivity.service.IFolderService;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@Validated
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/folders")
public class FolderController {
    private final IFolderService folderService;
    @PostMapping
    public ResponseEntity<?> createFolder(
            @AuthenticationPrincipal UserDetails userDetails,
            @Valid @RequestBody CreateFolder folder) {
        FolderDto folderDtoResp = folderService.createFolder(userDetails, folder);
        return ResponseEntity.status(HttpStatus.CREATED)
                .contentType(MediaType.APPLICATION_JSON)
                .body(folderDtoResp);
    }

    @PutMapping("/{id}")
    public ResponseEntity<?> updateFolder(
            @AuthenticationPrincipal UserDetails userDetails,
            @PathVariable Long id,
            @Valid @RequestBody UpdateFolder folder) {
        FolderDto folderDtoResp = folderService.updateFolder(userDetails, folder, id);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_JSON)
                .body(folderDtoResp);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteFolder(
            @AuthenticationPrincipal UserDetails userDetails,
            @PathVariable Long id) {
        folderService.deleteFolder(userDetails, id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{id}")
    public ResponseEntity<?> getFolderWithTasks(
            @AuthenticationPrincipal UserDetails userDetails,
            @PathVariable Long id) {
        FolderWithTasks folderWithTasks = folderService.getFolderWithTasks(userDetails, id);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_JSON)
                .body(folderWithTasks);
    }
}
