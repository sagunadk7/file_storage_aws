package com.sagun.file_storage_aws.Service;

import com.sagun.file_storage_aws.dto.request.FolderRequestDto;
import com.sagun.file_storage_aws.dto.response.FolderResponseDto;
import com.sagun.file_storage_aws.entity.Folder;
import com.sagun.file_storage_aws.entity.User;
import com.sagun.file_storage_aws.exception.DuplicateFolderException;
import com.sagun.file_storage_aws.exception.ForbiddenAccessException;
import com.sagun.file_storage_aws.exception.ResourceNotFoundException;
import com.sagun.file_storage_aws.principal.UserPrincipal;
import com.sagun.file_storage_aws.repository.FolderRepository;
import com.sagun.file_storage_aws.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.lang.module.ResolutionException;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional
public class FolderService {

    private final FolderRepository folderRepository;
    private final UserRepository userRepository;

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
                ? folderRepository.existsByNameAndOwnerAndParentFolderIsNull(folderName,owner)
                : folderRepository.existsByNameAndOwnerAndParentFolder(folderName,owner,parentFolder);

        if(exists){
            throw new DuplicateFolderException("Folder name is already taken in this directory");
        }

        Folder newFolder = new Folder();
        newFolder.setName(folderName);
        newFolder.setOwner(owner);
        newFolder.setParentFolder(parentFolder);

        try {
            Folder saved = folderRepository.saveAndFlush(newFolder);
            return FolderResponseDto.from(saved);
        } catch (DataIntegrityViolationException exception){
            throw new DuplicateFolderException("Folder name is already taken in this directory");
        }
    }
}
