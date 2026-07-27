package com.placementradar.controller;

import java.util.Map;

import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.placementradar.model.UserProfile;
import com.placementradar.repository.UserProfileRepository;
import com.placementradar.security.JwtService;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final JwtService jwtService;
    private final UserProfileRepository userProfileRepository;

    public AuthController(
            JwtService jwtService,
            UserProfileRepository userProfileRepository) {
        this.jwtService = jwtService;
        this.userProfileRepository = userProfileRepository;
    }

    @GetMapping("/oauth-success")
    public Map<String, String> oauthSuccess(OAuth2User oauth2User) {

        String email = oauth2User.getAttribute("email");

        UserProfile profile = userProfileRepository.findByEmail(email)
                .orElseGet(() -> {
                    UserProfile p = new UserProfile();
                    p.setEmail(email);
                    return userProfileRepository.save(p);
                });

        String token = jwtService.issueToken(profile.getId(), email);

        return Map.of("token", token);
    }
}