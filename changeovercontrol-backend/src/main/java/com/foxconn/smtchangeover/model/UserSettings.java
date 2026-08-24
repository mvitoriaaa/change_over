package com.foxconn.smtchangeover.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.*;
import org.hibernate.validator.constraints.Length;

@Entity
@Table(name = "user_settings")
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@EqualsAndHashCode(of = "registrationNumber")
public class UserSettings {

    @Id
    @Column(name = "registration_number")
    @NotBlank(message = "Registration number cannot be blank")
    @Length(min = 3, message = "Registration number must be at least 3 characters")
    private String registrationNumber;

    @OneToOne(fetch = FetchType.LAZY)
    @MapsId
    @JoinColumn(name = "registration_number")
    @ToString.Exclude
    private User user;

    @Column(name = "default_language")
    private String defaultLanguage;
}
