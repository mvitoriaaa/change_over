package com.foxconn.smtchangeover.utils;

import com.foxconn.smtchangeover.dto.DepartmentDTO;
import com.foxconn.smtchangeover.model.Department;
import com.foxconn.smtchangeover.model.Employee;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Helper class for mapping departments from employees.
 * Extracts active departments (without end date) from employee job assignments.
 */
@Component
public class DepartmentMapperHelper {

    /**
     * Extracts and maps active departments from an employee's job assignments.
     * Only includes departments from job assignments that don't have an end date.
     *
     * @param employee the employee to extract departments from
     * @return list of unique department DTOs
     */
    public List<DepartmentDTO> mapActiveDepartments(Employee employee) {
        Map<Long, DepartmentDTO> departments = new HashMap<>();
        
        if (employee == null || employee.getJobAssignments() == null) {
            return List.of();
        }

        for (var jobAssignment : employee.getJobAssignments()) {
            if (jobAssignment.getEndDate() != null) continue;

            Department department = jobAssignment.getDepartment();
            if (department == null) continue;
            
            departments.put(department.getId(),
                    DepartmentDTO.builder()
                            .id(department.getId())
                            .name(department.getName())
                            .description(department.getDescription())
                            .build()
            );
        }

        return departments.values().stream().toList();
    }
}
