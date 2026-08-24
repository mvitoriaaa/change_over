package com.foxconn.smtchangeover.mapper;

import com.foxconn.smtchangeover.dto.DepartmentDTO;
import com.foxconn.smtchangeover.dto.flow.FlowCreateWithItemsRequestDTO;
import com.foxconn.smtchangeover.dto.flow.FlowDTO;
import com.foxconn.smtchangeover.dto.flow.FlowUpdateWithItemsRequestDTO;
import com.foxconn.smtchangeover.dto.flow.FlowWithDepartmentsAndItemsResponseDTO;
import com.foxconn.smtchangeover.model.Flow;
import com.foxconn.smtchangeover.model.UserRegistration;
import com.foxconn.smtchangeover.utils.DepartmentMapperHelper;
import org.mapstruct.*;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Mapper(
    componentModel = "spring",
    uses = {
        UserRegistrationMapper.class
    }
)
public abstract class FlowMapper {
    @Mapping(target = "title", source = "title")
    @Mapping(target = "sequential", source = "sequential", nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    @Mapping(target = "useTo", source = "useTo")
    @Mapping(target = "enabled", source = "enabled", nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    @Mapping(target = "sendWhatsapp", source = "sendWhatsapp", nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    @Mapping(target = "sendEmail", source = "sendEmail", nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    @Mapping(target = "whatsappGroupId", source = "whatsappGroupId")
    public abstract Flow toEntity(FlowCreateWithItemsRequestDTO request);

    @Mapping(target = "id", source = "id")
    @Mapping(target = "title", source = "title")
    @Mapping(target = "sequential", source = "sequential")
    @Mapping(target = "useTo", source = "useTo")
    @Mapping(target = "enabled", source = "enabled")
    @Mapping(target = "sendWhatsapp", source = "sendWhatsapp")
    @Mapping(target = "sendEmail", source = "sendEmail")
    @Mapping(target = "whatsappGroupId", source = "whatsappGroupId")
    @Mapping(target = "createdBy", source = "createdBy")
    @Mapping(target = "createdAt", source = "createdAt")
    @Mapping(target = "updatedBy", source = "updatedBy")
    @Mapping(target = "updatedAt", source = "updatedAt")
    public abstract FlowDTO.Response toResponseDTO(Flow entity);

    @Mapping(target = "id", source = "id")
    @Mapping(target = "title", source = "title")
    @Mapping(target = "sequential", source = "sequential")
    @Mapping(target = "useTo", source = "useTo")
    @Mapping(target = "enabled", source = "enabled")
    @Mapping(target = "sendWhatsapp", source = "sendWhatsapp")
    @Mapping(target = "sendEmail", source = "sendEmail")
    @Mapping(target = "whatsappGroupId", source = "whatsappGroupId")
    @Mapping(target = "createdBy", source = "createdBy")
    @Mapping(target = "createdAt", source = "createdAt")
    @Mapping(target = "updatedBy", source = "updatedBy")
    @Mapping(target = "updatedAt", source = "updatedAt")
    @Mapping(target = "departments", source = "entity", qualifiedByName = "getDepartments")
    @Mapping(target = "registration", source = "registration")
    public abstract FlowWithDepartmentsAndItemsResponseDTO toResponseWithDepartmentsDTO(Flow entity);

    @Mapping(target = "id", source = "id")
    @Mapping(target = "title", source = "title")
    @Mapping(target = "sequential", source = "sequential")
    @Mapping(target = "useTo", source = "useTo")
    @Mapping(target = "enabled", source = "enabled")
    @Mapping(target = "sendWhatsapp", source = "sendWhatsapp")
    @Mapping(target = "sendEmail", source = "sendEmail")
    @Mapping(target = "whatsappGroupId", source = "whatsappGroupId")
    @Mapping(target = "createdBy", source = "createdBy")
    @Mapping(target = "createdAt", source = "createdAt")
    @Mapping(target = "updatedBy", source = "updatedBy")
    @Mapping(target = "updatedAt", source = "updatedAt")
    @Mapping(target = "registration", source = "registration")
    public abstract FlowDTO.ResponseWithItems toResponseWithItemsDTO(Flow entity);

    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "registration", ignore = true)
    @Mapping(target = "createdBy", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedBy", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "sendWhatsapp", source = "sendWhatsapp")
    @Mapping(target = "sendEmail", source = "sendEmail")
    @Mapping(target = "whatsappGroupId", source = "whatsappGroupId")
    public abstract void updateEntityFromDto(
            FlowUpdateWithItemsRequestDTO dto,
            @MappingTarget Flow entity
    );

    @Autowired
    private DepartmentMapperHelper departmentMapperHelper;

    @Named("getDepartments")
    public List<DepartmentDTO> getDepartments(Flow entity) {
        Map<Long, DepartmentDTO> departments = new HashMap<>();

        for (UserRegistration registration : entity.getRegistration()) {
            var employee = registration.getUser().getEmployee();
            List<DepartmentDTO> employeeDepartments = departmentMapperHelper.mapActiveDepartments(employee);

            for (DepartmentDTO dept : employeeDepartments) {
                departments.put(dept.getId(), dept);
            }
        }

        return departments.values().stream().toList();
    }
}
