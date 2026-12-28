package com.sagun.file_storage_aws.controller;

import com.sagun.file_storage_aws.Service.FileService;
import com.sagun.file_storage_aws.dto.request.FileRequestDto;
import com.sagun.file_storage_aws.dto.response.FileResponseDto;
import com.sagun.file_storage_aws.dto.response.PresignedUploadResponseDto;
import com.sagun.file_storage_aws.principal.UserPrincipal;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.net.URL;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/files/uploads")
@RequiredArgsConstructor
public class FileController {

    private final FileService fileService;

    @PostMapping
    public ResponseEntity<PresignedUploadResponseDto> upload(@AuthenticationPrincipal UserPrincipal userPrincipal,
                                                             @RequestBody FileRequestDto fileRequestDto){
        return ResponseEntity.ok(fileService.upload(userPrincipal,fileRequestDto));
    }

    @PostMapping("/{fileId}/success")
    public ResponseEntity<Void> success(@AuthenticationPrincipal UserPrincipal userPrincipal,
                                                             @PathVariable UUID fileId){
        return fileService.success(userPrincipal,fileId);
    }

    @PostMapping("/{fileId}/failed")
    public ResponseEntity<Void> failed(@AuthenticationPrincipal UserPrincipal userPrincipal,
                                        @PathVariable UUID fileId){
        System.out.println("here 1");
        return fileService.failed(userPrincipal,fileId);
    }

    @GetMapping("/download")
    public URL download(){
        return fileService.downloadUrl();
    }

}
