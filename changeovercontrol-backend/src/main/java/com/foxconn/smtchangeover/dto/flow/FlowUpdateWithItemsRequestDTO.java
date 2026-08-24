package com.foxconn.smtchangeover.dto.flow;

import com.foxconn.smtchangeover.dto.UserRegistrationDTO;
import com.foxconn.smtchangeover.enums.UseToEnum;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FlowUpdateWithItemsRequestDTO {
    private Long id;
    private String title;
    private Boolean sequential;
    private UseToEnum useTo;
    private Boolean enabled;
    private Boolean sendWhatsapp;
    private Boolean sendEmail;
    private String whatsappGroupId;
    private List<UserRegistrationDTO.Update> registration;
}