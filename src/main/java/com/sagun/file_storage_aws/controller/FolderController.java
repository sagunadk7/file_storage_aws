package com.sagun.file_storage_aws.controller;

import com.sagun.file_storage_aws.Service.FolderService;
import com.sagun.file_storage_aws.dto.request.FolderRequestDto;
import com.sagun.file_storage_aws.dto.response.FolderResponseDto;
import com.sagun.file_storage_aws.principal.UserPrincipal;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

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

}
