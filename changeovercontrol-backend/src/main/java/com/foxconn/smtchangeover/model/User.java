package com.foxconn.smtchangeover.model;

import com.foxconn.smtchangeover.enums.UserStatus;
import io.swagger.v3.oas.annotations.Hidden;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.*;
import org.hibernate.envers.Audited;
import org.hibernate.envers.NotAudited;
import org.hibernate.envers.RelationTargetAuditMode;
import org.hibernate.validator.constraints.Length;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Entity
@Table(name = "users")
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Audited(withModifiedFlag = true)
@EqualsAndHashCode(of = "registrationNumber", callSuper = false)
public class User extends PersistenceMetadata implements UserDetails {
    @Id
    @Column(name = "registration_number")
    @NotBlank(message = "Registration number cannot be blank")
    @Length(min = 3, message = "Registration number must be at least 3 characters")
    private String registrationNumber;

    @Column(name = "password_hash", nullable = true)
    @Audited(modifiedColumnName = "password_hash_mod")
    private String passwordHash;

    @Enumerated(EnumType.STRING)
    @Column(name = "status")
    @Audited(modifiedColumnName = "status_mod")
    private UserStatus status;

    @Column(name = "last_login_at")
    @Audited(modifiedColumnName = "last_login_at_mod")
    private LocalDateTime lastLoginAt;

    @Column(name = "failed_login_attempts", nullable = false)
    @Audited(modifiedColumnName = "failed_login_attempts_mod")
    @Builder.Default
    private int failedLoginAttempts = 0;

    @OneToMany(mappedBy = "user", fetch = FetchType.LAZY)
    @ToString.Exclude
    @Audited(modifiedColumnName = "roles_mod")
    private List<UserRole> roles;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "registration_number", insertable = false, updatable = false)
    @NotAudited
    @ToString.Exclude
    private Employee employee;

    @OneToOne(mappedBy = "user", cascade = CascadeType.ALL)
    @Audited(targetAuditMode = RelationTargetAuditMode.NOT_AUDITED)
    @ToString.Exclude
    private UserSettings userSettings;

    @OneToMany(mappedBy = "user", cascade = CascadeType.ALL, orphanRemoval = true)
    @ToString.Exclude
    @Audited(modifiedColumnName = "user_notification_module_mod")
    private List<UserNotificationModule> userNotificationModules;

    @Transient
    private List<String> userRoles;

    @PostLoad
    public void loadTranscient() {
        userRoles = this.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .distinct()
                .collect(Collectors.toList());
    }


    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        Set<GrantedAuthority> authorities = new HashSet<>();

        if (this.roles == null || this.roles.isEmpty()) {
            authorities.add(new SimpleGrantedAuthority("USER"));
            return authorities;
        }

        for (UserRole userRole : this.roles) {
            if (userRole.getRole() != null && userRole.getModule() != null) {
                if ("ADMIN".equals(userRole.getRole().getInternalValue())) {
                    authorities.add(new SimpleGrantedAuthority(userRole.getRole().getInternalValue()));
                } else {
                    String authority = userRole.getRole().getInternalValue() + "_" + userRole.getModule().getInternalValue();
                    authorities.add(new SimpleGrantedAuthority(authority));
                }
            }
        }

        if (!authorities.contains(new SimpleGrantedAuthority("ADMIN"))) {
            authorities.add(new SimpleGrantedAuthority("USER"));
        }

        return authorities;
    }

    @Override
    public String getPassword() {
        return passwordHash;
    }

    @Override
    public String getUsername() {
        return registrationNumber;
    }

    /**
     * Retorna o usuário logado a partir do SecurityContext.
     */
    @Hidden
    public static User getLoggedUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null) return null;
        Object principal = authentication.getPrincipal();
        if (principal instanceof User) return (User) principal;
        return null;
    }

    @Hidden
    public static String getCurrentUserId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof User user) {
            return user.getRegistrationNumber();
        }
        return null;
    }
}
