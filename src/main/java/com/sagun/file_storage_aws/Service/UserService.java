package com.sagun.file_storage_aws.Service;

import com.sagun.file_storage_aws.dto.request.LoginRequestDTO;
import com.sagun.file_storage_aws.dto.request.UpdateProfileRequestDTO;
import com.sagun.file_storage_aws.dto.request.UserRequestDTO;
import com.sagun.file_storage_aws.dto.response.LoginResponseDTO;
import com.sagun.file_storage_aws.dto.response.MeResponseDto;
import com.sagun.file_storage_aws.dto.response.UpdateProfileResponseDTO;
import com.sagun.file_storage_aws.dto.response.UserResponseDTO;
import com.sagun.file_storage_aws.entity.User;
import com.sagun.file_storage_aws.principal.UserPrincipal;
import com.sagun.file_storage_aws.repository.UserRepository;
import com.sagun.file_storage_aws.utils.JwtUtils;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

@Service
@RequiredArgsConstructor
@Transactional
public class UserService {
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtils jwtUtils;
    private final AuthenticationManager authenticationManager;


    public UserResponseDTO register(UserRequestDTO request){
        if(!request.password().equals(request.confirmPassword())){
            throw new IllegalArgumentException("Confirm Password does not match");
        }
        String username = request.username().toLowerCase(Locale.ROOT).trim();
        String email = request.email().toLowerCase(Locale.ROOT).trim();
        String password = request.password().trim();
        if(userRepository.existsByUsername(username)){
            throw new IllegalArgumentException("Username is already taken");
        }
        if(userRepository.existsByEmail(email)){
            throw new IllegalArgumentException("Email is already registered");
        }
        User user = new User();
        user.setUsername(username);
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(password));
        User savedUser = userRepository.save(user);
        String accessToken = jwtUtils.generateToken(savedUser.getUsername());
        Instant expiresAt = Instant.now().plusMillis(jwtUtils.getExpiration());
        return UserResponseDTO.from(savedUser,accessToken, "Bearer", expiresAt);
    }

    @Transactional(readOnly = true)
    public LoginResponseDTO login(LoginRequestDTO request) {
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        String password = request.password();
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                        email,
                        password
                )
        );
        Object authenticationPrincipal = authentication.getPrincipal();
        if(!(authenticationPrincipal instanceof UserPrincipal principal)){
            throw new BadCredentialsException("Invalid Credentials");
        }
        String username = Objects.requireNonNull(
                principal.getUsername(),
                "Authenticated username cannot be null"
        );

        String accessToken = jwtUtils.generateToken(username);
            Instant expiresAt = Instant.now().plusMillis(jwtUtils.getExpiration());
            return LoginResponseDTO.from(
                    principal,
                    accessToken,
                    expiresAt
            );
    }

    public UpdateProfileResponseDTO updateProfile(UserPrincipal principal, UpdateProfileRequestDTO request){
        String username = principal.getUsername();
        User user = userRepository.findByUsername(username).orElseThrow(
                () -> new EntityNotFoundException("User not found")
        );
        boolean isSensitiveChange = request.updateEmail() || request.updatePassword();

        if(isSensitiveChange){
            if(request.currentPassword() == null ||
                    !passwordEncoder.matches(request.currentPassword(), user.getPasswordHash())){
                throw new BadCredentialsException("Current password is incorrect");
            }
        }
        List<String> messages = new ArrayList<>();
        boolean isModified = false;

        if(request.updateUsername() && !request.username().equals(user.getUsername())){
            if(userRepository.existsByUsername(request.username())){
                throw new IllegalArgumentException("Username is already taken");
            }
            user.setUsername(request.username());
            messages.add("Username updated successfully");
            isModified = true;
        }

        if(request.updateEmail() && !request.email().equals(user.getEmail())){
            if(userRepository.existsByEmail(request.email())){
                throw new IllegalArgumentException("Email is already registered");
            }
            user.setEmail(request.email());
            messages.add("Email updated successfully");
            isModified =true;
        }

        if(request.updatePassword()){
            if(passwordEncoder.matches(request.newPassword(), user.getPasswordHash())){
                throw new IllegalArgumentException("New password must be different");
            }
            user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
            messages.add("Password updated successfully");
            isModified = true;
        }

        if(isModified){
            try {
                user = userRepository.saveAndFlush(user);
            } catch (DataIntegrityViolationException ex){
                throw new IllegalArgumentException("Username of email is already in use");
            }
        } else {
            messages.add("No changes were made");
        }
        return UpdateProfileResponseDTO.from(user, messages);
    }

    public MeResponseDto me(UserPrincipal userPrincipal){
        User user = userRepository.findByUsername(userPrincipal.getUsername()).orElseThrow(() -> new IllegalArgumentException("Bad Credentials"));
        return MeResponseDto.from(user);
    }

}
