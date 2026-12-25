package com.sagun.file_storage_aws.Service;

import com.sagun.file_storage_aws.dto.request.FolderRequestDto;
import com.sagun.file_storage_aws.dto.response.FileResponseDto;
import com.sagun.file_storage_aws.dto.response.FolderDetailResponseDto;
import com.sagun.file_storage_aws.dto.response.FolderResponseDto;
import com.sagun.file_storage_aws.dto.response.SubFolderDto;
import com.sagun.file_storage_aws.entity.File;
import com.sagun.file_storage_aws.entity.Folder;
import com.sagun.file_storage_aws.entity.User;
import com.sagun.file_storage_aws.exception.DuplicateFolderException;
import com.sagun.file_storage_aws.exception.ForbiddenAccessException;
import com.sagun.file_storage_aws.exception.ResourceNotFoundException;
import com.sagun.file_storage_aws.principal.UserPrincipal;
import com.sagun.file_storage_aws.repository.FileRepository;
import com.sagun.file_storage_aws.repository.FolderRepository;
import com.sagun.file_storage_aws.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.awt.print.Pageable;
import java.lang.module.ResolutionException;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Service
@RequiredArgsConstructor
@Transactional
public class FolderService {

    private final FolderRepository folderRepository;
    private final UserRepository userRepository;
    private final FileRepository fileRepository;

    public FolderResponseDto createFolder(UserPrincipal principal, FolderRequestDto request){
        UUID userId = principal.getId();
        User owner = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Invalid user"));

        String folderName = request.folderName();
        Folder parentFolder = null;

        if(request.parentFolderId() != null){
            parentFolder = folderRepository.findByIdAndOwner(request.parentFolderId(), userId)
                    .orElseThrow(()-> new ResourceNotFoundException("Parent folder not found"));

            if (!parentFolder.getOwner().getUserId().equals(userId)) {
                throw new ForbiddenAccessException("You don't have access to this parent folder");
            }
        }

        boolean exists = (parentFolder == null)
                ? folderRepository.existsByNameIgnoreCaseAndOwnerAndParentFolderIsNull(folderName,owner)
                : folderRepository.existsByNameIgnoreCaseAndOwnerAndParentFolder(folderName,owner,parentFolder);

        if(exists){
            throw new DuplicateFolderException("Folder name is already taken in this directory");
        }

        Folder newFolder = new Folder();
        newFolder.setName(folderName.trim());
        newFolder.setOwner(owner);
        newFolder.setParentFolder(parentFolder);

        try {
            Folder saved = folderRepository.saveAndFlush(newFolder);
            return FolderResponseDto.from(saved);
        } catch (DataIntegrityViolationException exception){
            throw new DuplicateFolderException("Folder name is already taken in this directory");
        }

    }

    @Transactional(readOnly = true)
    public FolderDetailResponseDto getRootFolders(UserPrincipal principal){

        UUID userId = principal.getId();
        User owner = loadOwner(userId);
        List<SubFolderDto> subFolders = folderRepository
                .findByAndParentFolderIsNullAndOwnerAndIsTrashedFalseOrderByNameAsc(owner)
                .stream()
                .map(SubFolderDto::from)
                .toList();
        return FolderDetailResponseDto.root(userId, subFolders);
    }

    @Transactional(readOnly = true)
    public FolderDetailResponseDto getFolder(UserPrincipal principal, UUID folderId){
        UUID userId = principal.getId();
        User owner = loadOwner(userId);

        Folder folder = folderRepository.findByIdAndOwner(folderId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Folder not found"));

        List<SubFolderDto> subfolders = folderRepository
                .findByParentFolderAndOwnerAndIsTrashedFalseOrderByNameAsc(folder,owner)
                .stream()
                .map(SubFolderDto::from)
                .toList();

        List<FileResponseDto> files = fileRepository.findByFolderAndOwnerAndIsTrashedFalseOrderByCreatedAtDesc(folder, owner)
                .stream()
                .map(file -> FileResponseDto.from(file, "Not yet", Instant.now()))
                .toList();

        return FolderDetailResponseDto.from(folder,files,subfolders);
    }

    private User loadOwner(UUID userId){
        return userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }

}
