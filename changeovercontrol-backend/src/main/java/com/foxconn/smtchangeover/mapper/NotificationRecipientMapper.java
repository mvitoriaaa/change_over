package com.foxconn.smtchangeover.mapper;

import com.foxconn.smtchangeover.dto.NotificationRecipientDTO;
import com.foxconn.smtchangeover.dto.NotificationRecipientMessageDTO;
import com.foxconn.smtchangeover.model.NotificationRecipient;
import com.foxconn.smtchangeover.model.NotificationRecipientMessage;
import org.mapstruct.*;

@Mapper(componentModel = "spring", uses = { NotificationDeliveryMapper.class })
public abstract class NotificationRecipientMapper {

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "employee", ignore = true)
    @Mapping(target = "notification", ignore = true)
    @Mapping(target = "status", ignore = true)
    @Mapping(target = "nextRetryAt", ignore = true)
    @Mapping(target = "lastSentAt", ignore = true)
    @Mapping(target = "retryCount", ignore = true)
    @Mapping(target = "responseAt", ignore = true)
    @Mapping(target = "responseType", ignore = true)
    @Mapping(target = "readAt", ignore = true)
    @Mapping(target = "messages", ignore = true)
    @Mapping(target = "deliveries", ignore = true)
    @Mapping(target = "actionLinks", ignore = true)
    public abstract NotificationRecipient toEntity(NotificationRecipientDTO.Request request);

    @Mapping(target = "employeeId", source = "employee.registrationNumber")
    @Mapping(target = "deliveries", source = "deliveries")
    @Mapping(target = "messages", source = "messages")
    public abstract NotificationRecipientDTO.Response toResponseDTO(NotificationRecipient entity);

    public abstract NotificationRecipientMessageDTO.Response toMessageResponseDTO(NotificationRecipientMessage entity);
}
