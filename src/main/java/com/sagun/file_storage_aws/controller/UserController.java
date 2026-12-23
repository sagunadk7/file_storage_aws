package com.sagun.file_storage_aws.controller;

import com.sagun.file_storage_aws.Service.UserService;
import com.sagun.file_storage_aws.dto.*;
import com.sagun.file_storage_aws.principal.UserPrincipal;
import jakarta.validation.Valid;
import jdk.swing.interop.SwingInterOpUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/user")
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


}
