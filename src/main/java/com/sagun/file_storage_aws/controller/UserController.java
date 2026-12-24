package com.sagun.file_storage_aws.controller;

import com.sagun.file_storage_aws.Service.UserService;
import com.sagun.file_storage_aws.dto.request.LoginRequestDTO;
import com.sagun.file_storage_aws.dto.request.UpdateProfileRequestDTO;
import com.sagun.file_storage_aws.dto.request.UserRequestDTO;
import com.sagun.file_storage_aws.dto.response.LoginResponseDTO;
import com.sagun.file_storage_aws.dto.response.MeResponseDto;
import com.sagun.file_storage_aws.dto.response.UpdateProfileResponseDTO;
import com.sagun.file_storage_aws.dto.response.UserResponseDTO;
import com.sagun.file_storage_aws.principal.UserPrincipal;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/auth/user")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    @PostMapping("/register")
    public UserResponseDTO register(@Valid @RequestBody UserRequestDTO requestDTO){
        return userService.register(requestDTO);
    }

    @PostMapping("/login")
    public LoginResponseDTO login(@Valid @RequestBody LoginRequestDTO requestDTO){
        return userService.login(requestDTO);
    }

    @PostMapping("/update")
    public UpdateProfileResponseDTO update(@AuthenticationPrincipal UserPrincipal principal,
                                           @Valid @RequestBody UpdateProfileRequestDTO requestDTO){
        return userService.updateProfile(principal, requestDTO);
    }

    @GetMapping("/me")
    public MeResponseDto me(@AuthenticationPrincipal UserPrincipal principal){
        return userService.me(principal);
    }


}
