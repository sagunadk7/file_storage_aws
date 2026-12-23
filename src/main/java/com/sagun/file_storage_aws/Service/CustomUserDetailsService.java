package com.sagun.file_storage_aws.Service;

import com.sagun.file_storage_aws.entity.User;
import com.sagun.file_storage_aws.principal.UserPrincipal;
import com.sagun.file_storage_aws.repository.UserRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.Locale;

@Service
@RequiredArgsConstructor
public class CustomUserDetailsService implements UserDetailsService {

    private final UserRepository userRepository;

    @Override
    public UserPrincipal loadUserByUsername(String identifier) throws UsernameNotFoundException {
        identifier = identifier.toLowerCase(Locale.ROOT).trim();
        User user = identifier.contains("@")?userRepository.findByEmail(identifier)
                .orElseThrow(() -> new BadCredentialsException("Invalid user"))
                : userRepository.findByUsername(identifier)
                .orElseThrow(() -> new BadCredentialsException("Invalid user"));
        return UserPrincipal.from(user);
    }
}
