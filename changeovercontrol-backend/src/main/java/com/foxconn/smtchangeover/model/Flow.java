package com.foxconn.smtchangeover.model;

import com.fasterxml.jackson.annotation.JsonManagedReference;
import com.foxconn.smtchangeover.enums.UseToEnum;
import jakarta.persistence.*;
import jakarta.validation.constraints.Size;
import lombok.*;
import org.hibernate.envers.Audited;
import org.hibernate.envers.NotAudited;
import org.springframework.data.annotation.CreatedBy;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "flow")
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Audited(withModifiedFlag = true)
@EqualsAndHashCode(of = "id", callSuper = false)
public class Flow extends PersistenceMetadata {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "title", unique = false, nullable = false, length = 20)
    @Size(max = 20, message = "Title can not be longer than 20 characters")
    @Audited(modifiedColumnName = "title_mod")
    private String title;

    @Column(name = "sequential", nullable = false)
    @Audited(modifiedColumnName = "sequential_mod")
    private Boolean sequential = false;

    @Column(name = "enabled", nullable = false)
    @Audited(modifiedColumnName = "enabled_mod")
    private Boolean enabled = true;

    @Enumerated(EnumType.STRING)
    @Column(name = "use_to", nullable = false)
    @Audited(modifiedColumnName = "use_to_mod")
    private UseToEnum useTo;

    @Column(name = "send_whatsapp", nullable = false)
    @Audited(modifiedColumnName = "send_whatsapp_mod")
    private Boolean sendWhatsapp = false;

    @Column(name = "send_email", nullable = false)
    @Audited(modifiedColumnName = "send_email_mod")
    private Boolean sendEmail = true;

    @Column(name = "whatsapp_group_id")
    @Audited(modifiedColumnName = "whatsapp_group_id_mod")
    private String whatsappGroupId;

    @OneToMany(
            mappedBy = "flow",
            cascade = CascadeType.ALL,
            orphanRemoval = true,
            fetch = FetchType.LAZY
    )
    @ToString.Exclude
    @JsonManagedReference
    @Builder.Default
    @NotAudited
    private List<UserRegistration> registration = new ArrayList<>();

    @CreatedBy
    @Column(name = "created_by", nullable = false, updatable = false)
    @Audited(modifiedColumnName = "created_by_mod")
    private String createdBy;

    @Column(name = "created_at", nullable = false, updatable = false)
    @Audited(modifiedColumnName = "created_at_mod")
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();

        if (enabled == null) {
            enabled = true;
        }
        if (sequential == null) {
            sequential = false;
        }
        if (sendWhatsapp == null) {
            sendWhatsapp = false;
        }
        if (sendEmail == null) {
            sendEmail = true;
        }
    }

}