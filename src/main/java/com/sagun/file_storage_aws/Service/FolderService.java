package com.sagun.file_storage_aws.Service;

import com.sagun.file_storage_aws.dto.request.FolderRequestDto;
import com.sagun.file_storage_aws.dto.request.FolderUpdateRequestDto;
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
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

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

    @Transactional
    public FolderResponseDto updateFolder(UserPrincipal principal, UUID folderId, FolderUpdateRequestDto request){

        UUID userId = principal.getId();
        User owner = loadOwner(userId);
        boolean moveToRoot = Boolean.TRUE.equals(request.moveToRoot());

        Folder folder = folderRepository.findByIdAndOwner(folderId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Folder not found"));

        if(moveToRoot && request.parentFolderId() != null){
            throw new IllegalArgumentException("Specify either parentFolderId or moveToRoot, not both");
        }

        String finalName = folder.getName();
        if(request.name() != null){
            String trimmed = request.name().trim();
            if(trimmed.isEmpty()){
                throw new IllegalArgumentException("Folder name cannot be blank");
            }
            finalName = trimmed;
        }

        Folder finalParent = folder.getParentFolder();
        boolean parentChanged = false;

        if(moveToRoot){
            parentChanged = true;
            finalParent = null;
        } else if (request.parentFolderId() != null) {
            UUID newParentId = request.parentFolderId();
            if(newParentId.equals(folder.getFolderId())){
                throw new IllegalArgumentException("Cannot move a folder into itself");
            }
            Folder newParent = folderRepository.findByIdAndOwner(newParentId,userId)
                    .orElseThrow(()-> new ResourceNotFoundException("Parent folder not found"));
            if(isDescendantOf(newParent,folder)){
                throw new IllegalArgumentException("Cannot move a folder into its own subfolder");
            }
            finalParent = newParent;
            parentChanged = true;
        }

        boolean nameChanged =!finalName.equalsIgnoreCase(folder.getName());
        boolean parentActuallyChanged = parentChanged && !sameParent(folder.getParentFolder(), finalParent);

        if(!nameChanged && !parentActuallyChanged){
            return FolderResponseDto.from(folder);
        }

        boolean exists = (finalParent == null)
                ? folderRepository.existsByNameIgnoreCaseAndOwnerAndParentFolderIsNull(finalName, owner)
                : folderRepository.existsByNameIgnoreCaseAndOwnerAndParentFolder(finalName, owner, finalParent);

       if(exists){
           throw new DuplicateFolderException("Folder name already taken in this directory");
       }
       folder.setName(finalName);
       folder.setParentFolder(finalParent);
        try {
            Folder saved = folderRepository.saveAndFlush(folder);
            return FolderResponseDto.from(saved);
        } catch (DataIntegrityViolationException e){
            throw new DuplicateFolderException("Folder name is already taken in this directory");
        }

    }

    @Transactional
    public ResponseEntity<Void> delete(UserPrincipal principal, UUID folderId){
        UUID ownerId = getOwnerId(principal);
        Folder folder = folderRepository.findByFolderIdAndOwnerUserIdAndIsTrashedFalse(folderId, ownerId).orElseThrow(() -> new ResourceNotFoundException("Folder does not exists"));
        if(!ownerId.equals(folder.getOwner().getUserId())){
            throw new ForbiddenAccessException("Invalid Access");
        }
        folder.setIsTrashed(true);
        folder.setTrashedAt(Instant.now());
        return ResponseEntity.noContent().build();
    }

    @Transactional
    public ResponseEntity<Void> restore(UserPrincipal principal, UUID folderId) {
        UUID ownerId = getOwnerId(principal);
        Folder folder = folderRepository.findByIdAndOwnerAll(folderId, ownerId).orElseThrow(() -> new ResourceNotFoundException("Folder does not exists"));
        if (!folder.getIsTrashed().equals(Boolean.TRUE)) {
            throw new IllegalStateException("folder is already restored");
        }
        folder.setIsTrashed(false);
        folder.setTrashedAt(null);
        return ResponseEntity.ok().build();
    }

    private UUID getOwnerId(UserPrincipal principal){
        if(principal == null || principal.getId() == null){
            throw new BadCredentialsException("Invalid Request");
        }

        return principal.getId();
    }



    private User loadOwner(UUID userId){
        return userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }

    private boolean isDescendantOf(Folder candidate, Folder ancestor){
        Folder current = candidate;
        while (current != null){
            if(current.getFolderId().equals(ancestor.getFolderId())){
                return true;
            }
            current = current.getParentFolder();
        }
        return false;
    }

    private boolean sameParent(Folder a , Folder b ){
        if(a==null && b == null) return true;
        if(a==null || b == null) return false;
        return a.getFolderId().equals(b.getFolderId());
    }



}
