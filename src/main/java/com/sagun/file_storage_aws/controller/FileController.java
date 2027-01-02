package com.sagun.file_storage_aws.controller;

import com.sagun.file_storage_aws.Service.FileService;
import com.sagun.file_storage_aws.dto.request.FilePatchRequestDto;
import com.sagun.file_storage_aws.dto.request.FileRequestDto;
import com.sagun.file_storage_aws.dto.response.FileDownloadResponseDto;
import com.sagun.file_storage_aws.dto.response.PresignedUploadResponseDto;
import com.sagun.file_storage_aws.principal.UserPrincipal;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/files")
@RequiredArgsConstructor
public class FileController {

    private final FileService fileService;

    @PostMapping("/uploads")
    public ResponseEntity<PresignedUploadResponseDto> upload(@AuthenticationPrincipal UserPrincipal userPrincipal,
                                                             @RequestBody FileRequestDto fileRequestDto){
        return ResponseEntity.ok(fileService.upload(userPrincipal,fileRequestDto));
    }

    @PostMapping("/uploads/{fileId}/success")
    public ResponseEntity<Void> success(@AuthenticationPrincipal UserPrincipal userPrincipal,
                                                             @PathVariable UUID fileId){
        return fileService.success(userPrincipal,fileId);
    }

    @PostMapping("/uploads/{fileId}/failed")
    public ResponseEntity<Void> failed(@AuthenticationPrincipal UserPrincipal userPrincipal,
                                        @PathVariable UUID fileId){
        return fileService.failed(userPrincipal,fileId);
    }

    @GetMapping("/{folderId}/{fileId}/download")
    public ResponseEntity<FileDownloadResponseDto>  download(@AuthenticationPrincipal UserPrincipal principal,
                                                             @PathVariable UUID folderId,
                                                             @PathVariable UUID fileId){
        return fileService.downloadUrl(principal, folderId,fileId);
    }

    @PatchMapping("/{fileId}")
    public ResponseEntity<Map<String, Object>>  patch(@AuthenticationPrincipal UserPrincipal principal,
                                                      @PathVariable UUID fileId,
                                                      @RequestBody FilePatchRequestDto request){
        return ResponseEntity.ok(fileService.patchFile(principal,fileId, request));
    }

    @DeleteMapping("/{fileId}/trash")
    public ResponseEntity<Void> deleteFolder(@AuthenticationPrincipal UserPrincipal principal,
                                             @PathVariable UUID fileId){
        return fileService.delete(principal,fileId);
    }

    @PatchMapping("/{fileId}/restore")
    public ResponseEntity<Void> restoreFile(@AuthenticationPrincipal UserPrincipal principal,
                                            @PathVariable UUID fileId){
        return fileService.restore(principal,fileId);
    }

    @DeleteMapping("/{fileId}/permanent")
    public ResponseEntity<Void> permanentDelete(@AuthenticationPrincipal UserPrincipal principal,
                                                @PathVariable UUID fileId){
        return fileService.permanentDelete(principal,fileId);
    }

}
