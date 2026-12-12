package org.example.security;

import lombok.Getter;
import org.example.models.entity.AppUser;
import org.example.models.enums.UserRoleEnum;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.List;

/**
 * A bejelentkezett felhasználó a SecurityContextben. A controllerek
 * {@code @AuthenticationPrincipal}-lal kapják meg, és ezt adják tovább a
 * service rétegnek "végrehajtóként" (audit napló, adathozzáférés szűrése).
 */
@Getter
public class AppUserPrincipal implements UserDetails {

    private final Long id;
    private final String username;
    private final String passwordHash;
    private final UserRoleEnum role;
    private final Long clientId;
    private final String clientName;
    private final boolean enabled;

    public AppUserPrincipal(Long id, String username, String passwordHash, UserRoleEnum role,
                            Long clientId, String clientName, boolean enabled) {
        this.id = id;
        this.username = username;
        this.passwordHash = passwordHash;
        this.role = role;
        this.clientId = clientId;
        this.clientName = clientName;
        this.enabled = enabled;
    }

    public static AppUserPrincipal from(AppUser user) {
        Long clientId = user.getClient() != null ? user.getClient().getId() : null;
        String clientName = user.getClient() != null ? user.getClient().getClientName() : null;
        return new AppUserPrincipal(user.getId(), user.getUsername(), user.getPasswordHash(),
                user.getRole(), clientId, clientName, user.isEnabled());
    }

    public boolean isClient() {
        return role == UserRoleEnum.CLIENT;
    }

    public boolean isStaff() {
        return role == UserRoleEnum.ADMIN || role == UserRoleEnum.OPERATOR;
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority(role.authority()));
    }

    @Override
    public String getPassword() {
        return passwordHash;
    }

    @Override
    public String getUsername() {
        return username;
    }

    @Override
    public boolean isAccountNonExpired() {
        return true;
    }

    @Override
    public boolean isAccountNonLocked() {
        return true;
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }

    @Override
    public boolean isEnabled() {
        return enabled;
    }
}
