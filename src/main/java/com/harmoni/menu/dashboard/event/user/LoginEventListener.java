package com.harmoni.menu.dashboard.event.user;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.harmoni.menu.dashboard.dto.AssignmentDto;
import com.harmoni.menu.dashboard.dto.AuthoritiesDto;
import com.harmoni.menu.dashboard.dto.JwtDto;
import com.harmoni.menu.dashboard.dto.LoginDto;
import com.harmoni.menu.dashboard.dto.UserDto;
import com.harmoni.menu.dashboard.layout.DashboardView;
import com.harmoni.menu.dashboard.layout.LoginView;
import com.harmoni.menu.dashboard.service.AuthorizationService;
import com.harmoni.menu.dashboard.service.data.rest.RestAPIResponse;
import com.harmoni.menu.dashboard.service.data.rest.RestClientLoginService;
import com.harmoni.menu.dashboard.service.data.rest.RestClientRbacService;
import com.harmoni.menu.dashboard.util.Messages;
import com.harmoni.menu.dashboard.util.ObjectUtil;
import com.harmoni.menu.dashboard.util.VaadinSessionUtil;
import com.vaadin.flow.component.ClickEvent;
import com.vaadin.flow.component.ComponentEventListener;
import com.vaadin.flow.component.button.Button;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.ObjectUtils;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Handles the sign-in click: authenticates against the auth service, then
 * loads the user's authorities and profile as best-effort extras. The session
 * is only written once the whole chain succeeds, on the UI thread, so a failed
 * auxiliary lookup cannot leave a half-initialised session behind.
 */
@Slf4j
@RequiredArgsConstructor
public class LoginEventListener implements ComponentEventListener<ClickEvent<Button>> {

    /** Cap on the best-effort profile lookups so a slow service cannot block sign-in. */
    private static final Duration PROFILE_TIMEOUT = Duration.ofSeconds(3);

    private static final ObjectMapper objectMapper = new ObjectMapper();

    private final RestClientLoginService restClientLoginService;
    private final RestClientRbacService restClientRbacService;
    private final AuthorizationService authorizationService;
    private final LoginView loginView;

    @Override
    public void onComponentEvent(ClickEvent<Button> event) {
        LoginDto credentials = loginView.getLoginDto();
        if (ObjectUtils.isEmpty(credentials.getUsername()) || ObjectUtils.isEmpty(credentials.getPassword())) {
            loginView.showError(Messages.get("validation.login.required"));
            return;
        }

        loginView.clearError();
        loginView.setBusy(true);
        log.debug("Login requested username={}", credentials.getUsername());

        restClientLoginService.login(credentials)
                .flatMap(jwt -> loadProfile(jwt, credentials.getUsername()))
                .subscribe(
                        result -> runOnUi(() -> onSuccess(result)),
                        error -> runOnUi(() -> onFailure(error)));
    }

    /**
     * Loads the authorities and user detail in parallel. Both are optional: a
     * failure in either one must not block the sign-in, because the auth
     * service already accepted the credentials.
     *
     * @param jwt      the token pair returned by the auth service
     * @param username the username being signed in
     * @return a {@link Mono} that always emits a {@link LoginResult}
     */
    private Mono<LoginResult> loadProfile(JwtDto jwt, String username) {
        if (jwt == null || ObjectUtils.isEmpty(jwt.getAccessToken())) {
            return Mono.error(new IllegalStateException("Login response did not contain an access token"));
        }

        Mono<Optional<AuthoritiesDto>> authorities = restClientRbacService
                .getMyAuthorities(jwt.getAccessToken())
                .map(this::toAuthorities)
                .defaultIfEmpty(Optional.empty())
                .timeout(PROFILE_TIMEOUT)
                .onErrorResume(error -> {
                    log.warn("Could not load authorities for {}", username, error);
                    return Mono.just(Optional.empty());
                });

        Mono<Optional<UserDto>> user = restClientLoginService
                .getUser(username, jwt.getAccessToken())
                .map(this::toUser)
                .defaultIfEmpty(Optional.empty())
                .timeout(PROFILE_TIMEOUT)
                .onErrorResume(error -> {
                    log.warn("Could not load user detail for {}", username, error);
                    return Mono.just(Optional.empty());
                });

        return Mono.zip(authorities, user)
                .map(tuple -> new LoginResult(jwt, tuple.getT1().orElse(null), tuple.getT2().orElse(null)));
    }

    private Optional<AuthoritiesDto> toAuthorities(RestAPIResponse response) {
        if (response == null || ObjectUtils.isEmpty(response.getData())) {
            return Optional.empty();
        }
        return Optional.ofNullable(ObjectUtil.convertValueToObject(response.getData(), AuthoritiesDto.class));
    }

    private Optional<UserDto> toUser(RestAPIResponse response) {
        if (response == null || ObjectUtils.isEmpty(response.getData())) {
            return Optional.empty();
        }
        return Optional.ofNullable(ObjectUtil.convertValueToObject(response.getData(), UserDto.class));
    }

    private void onSuccess(LoginResult result) {
        VaadinSessionUtil.setAttribute(VaadinSessionUtil.JWT_TOKEN, result.jwt().getAccessToken());
        VaadinSessionUtil.setAttribute(VaadinSessionUtil.REFRESH_TOKEN, result.jwt().getRefreshToken());
        AuthoritiesDto authorities = result.authorities();
        if (authorities == null || authorities.getPermissions().isEmpty()) {
            // The authorities endpoint can fail independently of sign-in; the token
            // already carries the same roles/permissions/scopes, so keep the session
            // usable instead of denying every page.
            AuthoritiesDto fromToken = authoritiesFromToken(result.jwt().getAccessToken());
            if (fromToken != null) {
                authorities = fromToken;
                log.warn("Authorities lookup failed for {}; using token claims", fromToken.getUsername());
            }
        }
        if (authorities != null) {
            authorizationService.store(authorities);
        }
        if (result.user() != null) {
            VaadinSessionUtil.setAttribute(VaadinSessionUtil.USER_DETAIL, result.user());
        }
        loginView.setBusy(false);
        loginView.getUI().ifPresent(ui -> ui.navigate(DashboardView.class));
    }

    private AuthoritiesDto authoritiesFromToken(String token) {
        if (ObjectUtils.isEmpty(token)) {
            return null;
        }
        try {
            String[] parts = token.split("\\.");
            if (parts.length < 2) {
                return null;
            }
            byte[] payload = Base64.getUrlDecoder().decode(parts[1]);
            Map<String, Object> claims = objectMapper.readValue(payload, new TypeReference<>() {
            });

            Set<String> roles = new LinkedHashSet<>();
            Set<String> roleCodes = new LinkedHashSet<>();
            if (claims.get("roles") instanceof Collection<?> rawRoles) {
                for (Object item : rawRoles) {
                    if (item instanceof Map<?, ?> role) {
                        addIfText(roles, role.get("name"));
                        addIfText(roleCodes, role.get("code"));
                    }
                }
            }

            List<AssignmentDto> scopes = new ArrayList<>();
            if (claims.get("scopes") instanceof Collection<?> rawScopes) {
                for (Object item : rawScopes) {
                    if (item instanceof Map<?, ?> scope) {
                        scopes.add(AssignmentDto.builder()
                                .id(toLong(scope.get("id")))
                                .roleId(toLong(scope.get("roleId")))
                                .roleName(text(scope.get("roleName")))
                                .scopeType(text(scope.get("scopeType")))
                                .scopeId(toLong(scope.get("scopeId")))
                                .build());
                    }
                }
            }

            return AuthoritiesDto.builder()
                    .userId(toInteger(claims.get("userId")))
                    .username(text(claims.get("sub")))
                    .roles(roles)
                    .roleCodes(roleCodes)
                    .permissions(textSet(claims.get("permissions")))
                    .scopes(scopes)
                    .build();
        } catch (Exception exception) {
            log.warn("Could not derive authorities from the access token", exception);
            return null;
        }
    }

    private static Set<String> textSet(Object value) {
        Set<String> result = new LinkedHashSet<>();
        if (value instanceof Collection<?> collection) {
            for (Object item : collection) {
                if (item != null) {
                    result.add(String.valueOf(item));
                }
            }
        }
        return result;
    }

    private static void addIfText(Set<String> target, Object value) {
        String text = text(value);
        if (text != null && !text.isBlank()) {
            target.add(text);
        }
    }

    private static String text(Object value) {
        return value == null ? null : String.valueOf(value);
    }

    private static Long toLong(Object value) {
        if (value instanceof Number number) {
            return number.longValue();
        }
        try {
            return value == null ? null : Long.valueOf(String.valueOf(value));
        } catch (NumberFormatException exception) {
            return null;
        }
    }

    private static Integer toInteger(Object value) {
        Long number = toLong(value);
        return number == null ? null : number.intValue();
    }

    private void onFailure(Throwable error) {
        log.warn("Login failed", error);
        loginView.setBusy(false);
        loginView.showError(Messages.get(Messages.Keys.NOTIFICATION_LOGIN_FAILED));
    }

    private void runOnUi(Runnable action) {
        loginView.getUI().ifPresent(ui -> ui.access(action::run));
    }

    private record LoginResult(JwtDto jwt, AuthoritiesDto authorities, UserDto user) {
    }
}
