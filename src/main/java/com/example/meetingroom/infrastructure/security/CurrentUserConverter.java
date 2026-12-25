package com.example.meetingroom.infrastructure.security;

import com.example.meetingroom.application.security.CurrentUser;
import com.example.meetingroom.domain.entity.User;
import com.example.meetingroom.domain.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.InvalidBearerTokenException;
import org.springframework.stereotype.Component;

/**
 * Loads the user of a verified token on every request, so a role change takes effect immediately
 * instead of when the token expires.
 */
@Component
@RequiredArgsConstructor
public class CurrentUserConverter implements Converter<Jwt, AbstractAuthenticationToken> {

    private final UserRepository userRepository;

    @Override
    public AbstractAuthenticationToken convert(Jwt jwt) {
        User user = userRepository.findById(Long.valueOf(jwt.getSubject()))
                .orElseThrow(() -> new InvalidBearerTokenException("User no longer exists"));

        CurrentUser currentUser = new CurrentUser(
                user.getId(), user.getEmail(), user.getFullName(), user.getRole());
        return UsernamePasswordAuthenticationToken.authenticated(
                currentUser, jwt, AuthorityUtils.createAuthorityList("ROLE_" + user.getRole()));
    }
}
