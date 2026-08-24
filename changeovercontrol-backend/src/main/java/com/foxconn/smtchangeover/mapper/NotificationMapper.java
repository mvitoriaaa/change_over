package com.foxconn.smtchangeover.mapper;

import com.foxconn.smtchangeover.dto.NotificationDTO;
import com.foxconn.smtchangeover.model.Notification;
import org.mapstruct.*;

@Mapper(componentModel = "spring", uses = { NotificationRecipientMapper.class })
public abstract class NotificationMapper {

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "type", ignore = true)
    @Mapping(target = "triggeredByEmployee", ignore = true)
    @Mapping(target = "recipients", ignore = true)
    @Mapping(target = "sendEmail", source = "sendEmail")
    @Mapping(target = "sendInApp", source = "sendInApp")
    public abstract Notification toEntity(NotificationDTO.Request request);

    @Mapping(target = "typeId", source = "type.id")
    @Mapping(target = "triggeredByEmployeeId", source = "triggeredByEmployee.registrationNumber")
    public abstract NotificationDTO.Response toResponseDTO(Notification entity);

    @Mapping(target = "typeId", source = "type.id")
    @Mapping(target = "triggeredByEmployeeId", source = "triggeredByEmployee.registrationNumber")
    @Mapping(target = "recipients", source = "recipients")
    public abstract NotificationDTO.ResponseWithRecipients toResponseWithRecipientsDTO(Notification entity);
}
