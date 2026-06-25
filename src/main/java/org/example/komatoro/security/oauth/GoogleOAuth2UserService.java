package org.example.komatoro.security.oauth;

import lombok.RequiredArgsConstructor;
import org.example.komatoro.model.AuthProvider;
import org.example.komatoro.model.Role;
import org.example.komatoro.model.User;
import org.example.komatoro.repository.IUserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@RequiredArgsConstructor
@Transactional
@Service
public class GoogleOAuth2UserService {
    private final IUserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public User findOrCreate(OidcUser oidcUser){
        String google_sub = oidcUser.getSubject();
        String email = oidcUser.getEmail();
        String name = oidcUser.getFullName();

        Optional<User> optionalUser = userRepository.findByGoogleSub(google_sub);
        if (optionalUser.isPresent()){
            return optionalUser.get();
        }

        Optional<User> optionalUser2 = userRepository.findByEmail(email);
        if (optionalUser2.isPresent()){
            User user = optionalUser2.get();
            user.setGoogleSub(google_sub);
            user.setProvider(AuthProvider.GOOGLE);
            return userRepository.save(user);
        }

        User user = new User(
                name,
                email,
                passwordEncoder.encode(oidcUser.getSubject()),
                Role.USER,
                oidcUser.getEmailVerified(),
                google_sub,
                AuthProvider.GOOGLE);

        return userRepository.save(user);
    }
}
