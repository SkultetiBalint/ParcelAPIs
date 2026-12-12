package org.example.service;

import org.example.exception.InvalidCredentialsException;
import org.example.models.dto.LoginDTO;
import org.example.models.dto.LoginResponseDTO;
import org.example.models.entity.AppUser;
import org.example.models.enums.UserRoleEnum;
import org.example.models.repository.AppUserRepository;
import org.example.security.IssuedToken;
import org.example.security.JwtService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.example.support.TestFixtures.NOW;
import static org.example.support.TestFixtures.client;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock private AppUserRepository appUserRepository;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private JwtService jwtService;

    @InjectMocks private AuthService authService;

    private static AppUser user(boolean enabled) {
        AppUser user = new AppUser();
        user.setId(5L);
        user.setUsername("anna");
        user.setPasswordHash("$2a$10$hash");
        user.setRole(UserRoleEnum.CLIENT);
        user.setClient(client(1L, "anna.nagy@example.hu"));
        user.setEnabled(enabled);
        return user;
    }

    @Test
    void successfulLoginReturnsTokenAndRole() {
        when(appUserRepository.findByUsername("anna")).thenReturn(Optional.of(user(true)));
        when(passwordEncoder.matches("Client123!", "$2a$10$hash")).thenReturn(true);
        when(jwtService.issue("anna", UserRoleEnum.CLIENT)).thenReturn(new IssuedToken("jwt", NOW));

        LoginResponseDTO response = authService.login(new LoginDTO(" anna ", "Client123!"));

        assertThat(response.getToken()).isEqualTo("jwt");
        assertThat(response.getTokenType()).isEqualTo("Bearer");
        assertThat(response.getRole()).isEqualTo("CLIENT");
        assertThat(response.getClientId()).isEqualTo(1L);
        assertThat(response.getExpiresAt()).isEqualTo(NOW);
    }

    @Test
    void wrongPasswordIsRejected() {
        when(appUserRepository.findByUsername("anna")).thenReturn(Optional.of(user(true)));
        when(passwordEncoder.matches(anyString(), anyString())).thenReturn(false);

        assertThatThrownBy(() -> authService.login(new LoginDTO("anna", "rossz"))).isInstanceOf(
                InvalidCredentialsException.class);
        verify(jwtService, never()).issue(any(), any());
    }

    @Test
    void unknownUserStillRunsPasswordCheck_toEqualiseTiming() {
        when(appUserRepository.findByUsername("nincs")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.login(new LoginDTO("nincs", "barmi123")))
                .isInstanceOf(InvalidCredentialsException.class)
                .hasMessage("Hibás felhasználónév vagy jelszó");
        verify(passwordEncoder).matches(eq("barmi123"), anyString());
    }

    @Test
    void disabledUserGetsTheSameError() {
        when(appUserRepository.findByUsername("anna")).thenReturn(Optional.of(user(false)));
        when(passwordEncoder.matches(anyString(), anyString())).thenReturn(true);

        assertThatThrownBy(() -> authService.login(new LoginDTO("anna", "Client123!")))
                .isInstanceOf(InvalidCredentialsException.class)
                .hasMessage("Hibás felhasználónév vagy jelszó");
    }
}
