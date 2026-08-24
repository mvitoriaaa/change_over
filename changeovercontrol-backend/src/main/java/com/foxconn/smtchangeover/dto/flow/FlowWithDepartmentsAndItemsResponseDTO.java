package com.foxconn.smtchangeover.dto.flow;

import com.foxconn.smtchangeover.dto.DepartmentDTO;
import com.foxconn.smtchangeover.dto.UserRegistrationDTO;
import com.foxconn.smtchangeover.enums.UseToEnum;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FlowWithDepartmentsAndItemsResponseDTO {
    private Long id;
    private String title;
    private Boolean sequential;
    private UseToEnum useTo;
    private Boolean enabled;
    private Boolean sendWhatsapp;
    private Boolean sendEmail;
    private String whatsappGroupId;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private String createdBy;
    private String updatedBy;
    private List<DepartmentDTO> departments;
    private List<UserRegistrationDTO.Response> registration;
}