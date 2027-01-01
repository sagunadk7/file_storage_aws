package com.sagun.file_storage_aws.controller;

import com.sagun.file_storage_aws.Service.FolderService;
import com.sagun.file_storage_aws.dto.request.FolderRequestDto;
import com.sagun.file_storage_aws.dto.request.FolderUpdateRequestDto;
import com.sagun.file_storage_aws.dto.response.FolderDetailResponseDto;
import com.sagun.file_storage_aws.dto.response.FolderResponseDto;
import com.sagun.file_storage_aws.principal.UserPrincipal;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/folders")
@RequiredArgsConstructor
public class FolderController {

    private final FolderService folderService;

    @PostMapping
    public FolderResponseDto createFolder(@AuthenticationPrincipal UserPrincipal principal,
                                          @Valid @RequestBody FolderRequestDto requestDto){
        return folderService.createFolder(principal, requestDto);
    }

    @GetMapping("/root")
    public FolderDetailResponseDto getRoot(@AuthenticationPrincipal UserPrincipal principal){
        return folderService.getRootFolders(principal);
    }

    @GetMapping("/{folderId}")
    public FolderDetailResponseDto getFolder(@AuthenticationPrincipal UserPrincipal principal,
                                             @PathVariable UUID folderId){
        return folderService.getFolder(principal, folderId);
    }

    @PatchMapping("/{folderId}")
    public ResponseEntity<FolderResponseDto> updateFolder(@AuthenticationPrincipal UserPrincipal principal,
                                                          @PathVariable UUID folderId,
                                                          @Valid @RequestBody FolderUpdateRequestDto request){
        return ResponseEntity.ok(folderService.updateFolder(principal,folderId,request));
    }

    @DeleteMapping("/{folderId}/trash")
    public ResponseEntity<Void> deleteFolder(@AuthenticationPrincipal UserPrincipal principal,
                                                          @PathVariable UUID folderId){
        return folderService.delete(principal,folderId);
    }


    @PatchMapping("/{folderId}/restore")
    public ResponseEntity<Void> restoreFolder(@AuthenticationPrincipal UserPrincipal principal,
                                             @PathVariable UUID folderId){
        return folderService.restore(principal,folderId);
    }


}
