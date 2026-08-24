package com.foxconn.smtchangeover.mapper;

import com.foxconn.smtchangeover.dto.Absence.AbsenceSignRequestWithRegistrationsDTO;
import com.foxconn.smtchangeover.dto.Absence.AbsenceSignResponseWithRegistrationsDTO;
import com.foxconn.smtchangeover.dto.AbsenceSignDTO;
import com.foxconn.smtchangeover.model.AbsenceSign;
import org.mapstruct.*;

@Mapper(
        componentModel = "spring",
        uses = {
            TemporaryRegistrationMapper.class,
            UserMapper.class
        }
)
public abstract class AbsenceSignMapper {

    @Mapping(target = "startDate", source = "startDate")
    @Mapping(target = "endDate", source = "endDate")
    @Mapping(target = "temporaryRegistrations", ignore = true)
    public abstract AbsenceSign toEntity(AbsenceSignRequestWithRegistrationsDTO request);

    @Mapping(target = "id", source = "id")
    @Mapping(target = "startDate", source = "startDate")
    @Mapping(target = "endDate", source = "endDate")
    @Mapping(target = "temporaryRegistrations", ignore = true)
    public abstract AbsenceSign toEntity(AbsenceSignDTO.Update request);

    @Mapping(target = "id", source = "id")
    @Mapping(target = "startDate", source = "startDate")
    @Mapping(target = "endDate", source = "endDate")
    @Mapping(target = "createdBy", source = "createdBy")
    @Mapping(target = "createdAt", source = "createdAt")
    @Mapping(target = "updatedBy", source = "updatedBy")
    @Mapping(target = "updatedAt", source = "updatedAt")
    public abstract AbsenceSignDTO.Response toResponseDTO(AbsenceSign entity);

    @Mapping(target = "id", source = "id")
    @Mapping(target = "startDate", source = "startDate")
    @Mapping(target = "endDate", source = "endDate")
    @Mapping(target = "createdBy", source = "createdBy")
    @Mapping(target = "createdAt", source = "createdAt")
    @Mapping(target = "updatedBy", source = "updatedBy")
    @Mapping(target = "updatedAt", source = "updatedAt")
    @Mapping(target = "temporaryRegistrations", source = "temporaryRegistrations")
    public abstract AbsenceSignResponseWithRegistrationsDTO toResponseWithRegistrationsDTO(AbsenceSign entity);

    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "temporaryRegistrations", ignore = true)
    @Mapping(target = "userRegistration", ignore = true)
    @Mapping(target = "createdBy", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedBy", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    public abstract void updateEntityFromDto(
            AbsenceSignDTO.Update dto,
            @MappingTarget AbsenceSign entity
    );
}
