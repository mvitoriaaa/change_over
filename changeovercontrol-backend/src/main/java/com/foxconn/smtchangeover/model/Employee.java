package com.foxconn.smtchangeover.model;

import com.foxconn.smtchangeover.annotations.DomainEmail;
import jakarta.persistence.*;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.*;
import org.hibernate.envers.Audited;
import org.hibernate.validator.constraints.Length;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

@Entity
@Table(name = "employees")
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Audited(withModifiedFlag = true)
@EqualsAndHashCode(of = "registrationNumber", callSuper = false)
public class Employee extends PersistenceMetadata {

    @Id
    @Column(name = "registration_number")
    @NotBlank(message = "Registration number cannot be blank")
    @Length(min = 3, message = "Registration number must be at least 3 characters")
    private String registrationNumber;

    @NotBlank(message = "Full name cannot be blank")
    @Column(name = "full_name", nullable = false)
    @Size(min = 3, max = 100, message = "Full name must be between 3 and 100 characters")
    @Audited(modifiedColumnName = "full_name_mod")
    private String fullName;

    @Column(name = "corporate_phone_number")
    @Size(min = 10, max = 11, message = "Phone number must be between 10 and 11 characters")
    @Audited(modifiedColumnName = "corporate_phone_number_mod")
    private String corporatePhoneNumber;

    @NotBlank(message = "Email cannot be blank")
    @Column(name = "corporate_email", nullable = false)
    @Email(message = "Invalid email address")
    @DomainEmail(domain = "foxconn.com", message = "Email must be from foxconn.com domain")
    @Audited(modifiedColumnName = "corporate_email_mod")
    private String corporateEmail;

    @OneToOne(mappedBy = "employee")
    @ToString.Exclude
    private User user;

    @OneToMany(mappedBy = "employee", fetch = FetchType.LAZY)
    @ToString.Exclude
    private List<JobAssignment> jobAssignments;

    public List<Department> getCurrentDepartments() {
        if (jobAssignments == null) return List.of();

        LocalDate today = LocalDate.now();
        return jobAssignments.stream()
                .filter(assignment -> assignment.getStartDate() != null && !assignment.getStartDate().isAfter(today))
                .filter(assignment -> assignment.getEndDate() == null || !assignment.getEndDate().isBefore(today))
                .map(JobAssignment::getDepartment)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
    }

    public List<Long> getCurrentDepartmentsIds() {
        return getCurrentDepartments().stream()
                .map(Department::getId)
                .toList();
    }

}
