package com.foxconn.smtchangeover.mapper;

import com.foxconn.smtchangeover.dto.NotificationDeliveryDTO;
import com.foxconn.smtchangeover.model.NotificationDelivey;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public abstract class NotificationDeliveryMapper {

    public abstract NotificationDeliveryDTO.Response toResponseDTO(NotificationDelivey entity);
}
