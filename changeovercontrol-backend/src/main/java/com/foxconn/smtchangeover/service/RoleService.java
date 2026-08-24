package com.foxconn.smtchangeover.service;

import com.foxconn.smtchangeover.dto.RoleDTO;
import com.foxconn.smtchangeover.mapper.UserMapper;
import com.foxconn.smtchangeover.repository.UserRoleRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class RoleService {

    private final UserRoleRepository userRoleRepository;
    private final UserMapper userMapper;

    // TODO update to call enum whem implementing endpoint authorities
    private static final List<String> ROLE_ORDER = List.of(
            "OPERATOR",
            "TECHNICIAN",
            "COORDINATOR",
            "MANAGER",
            "ROLE_ADMIN"
    );

    public List<RoleDTO.RoleResumeDTO> findAll() {
        return userRoleRepository.findAllWithPermissions()
                .stream()
                .filter(profile -> !profile.getInternalValue().equals("ADMIN"))
                .map(userMapper::toRoleResumeDTO)
                .sorted(Comparator.comparingInt(role -> {
                    int index = ROLE_ORDER.indexOf(role.getInternalValue());
                    return index == -1 ? Integer.MAX_VALUE : index;
                }))
                .toList();
    }
}
