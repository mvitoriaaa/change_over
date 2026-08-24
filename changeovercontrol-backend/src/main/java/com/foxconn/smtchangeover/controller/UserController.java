package com.foxconn.smtchangeover.controller;

import com.foxconn.smtchangeover.controller.interfaces.IUserController;
import com.foxconn.smtchangeover.dto.DepartmentDTO;
import com.foxconn.smtchangeover.dto.UserDTO;
import com.foxconn.smtchangeover.service.PasswordService;
import com.foxconn.smtchangeover.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.util.MultiValueMap;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController implements IUserController {

    private final UserService userService;
    private final PasswordService passwordService;

    @PreAuthorize(value = "hasAnyAuthority('ADMIN')")
    @PostMapping
    public ResponseEntity<UserDTO.Response> create(@Valid @RequestBody UserDTO.Request request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(userService.create(request));
    }

    @PreAuthorize("hasAnyAuthority('ADMIN', 'TECHNICIAN_CHECKLIST_MANAGEMENT', 'COORDINATOR_CHECKLIST_MANAGEMENT', 'MANAGER_CHECKLIST_MANAGEMENT', 'OPERATOR_CHECKLIST_OPERATOR', 'TECHNICIAN_CHECKLIST_OPERATOR', 'COORDINATOR_CHECKLIST_OPERATOR', 'MANAGER_CHECKLIST_OPERATOR', 'COORDINATOR_AUTO_ESCALATION', 'MANAGER_AUTO_ESCALATION')")
    @GetMapping
    public ResponseEntity<Page<UserDTO.Response>> findAll(
            @RequestParam(required = true) MultiValueMap<String, String> filters,
            @RequestParam(required = false, name = "keyword") String keyword,
            Pageable pageable
    ) {
        return ResponseEntity.ok(userService.findAll(keyword, pageable, filters));
    }

    @PreAuthorize("hasAnyAuthority('ADMIN', 'COORDINATOR_AUTO_ESCALATION', 'MANAGER_AUTO_ESCALATION', 'COORDINATOR_CHECKLIST_MANAGEMENT', 'MANAGER_CHECKLIST_MANAGEMENT', 'COORDINATOR_RESOURCE_MANAGEMENT', 'MANAGER_RESOURCE_MANAGEMENT')")
    @GetMapping("/{registrationNumber}")
    public ResponseEntity<UserDTO.Response> findById(@PathVariable String registrationNumber) {
        return ResponseEntity.ok(userService.findByRegistrationNumber(registrationNumber));
    }

    @GetMapping("/self")
    public ResponseEntity<UserDTO.Response> findSelfUser() {
        return ResponseEntity.ok(userService.findSelfUser());
    }



    @PatchMapping("/self")
    public ResponseEntity<Object> updateSelfLanguage(@RequestBody UserService.LanguageDTO langDto) {
        this.userService.updateSelfLang(langDto);
        return ResponseEntity.ok(null);
    }

    @PreAuthorize(value = "hasAnyAuthority('ADMIN')")
    @PutMapping("/{registrationNumber}")
    public ResponseEntity<UserDTO.Response> update(@PathVariable String registrationNumber, @Valid @RequestBody UserDTO.Update request) {
        return ResponseEntity.ok(userService.update(registrationNumber, request));
    }

    @PreAuthorize(value = "hasAnyAuthority('ADMIN')")
    @PatchMapping("/{registrationNumber}/status")
    public ResponseEntity<UserDTO.Response> updateStatus(@PathVariable String registrationNumber, @RequestBody UserDTO.UpdateStatus request) {
        return ResponseEntity.ok(userService.updateStatus(registrationNumber, request));
    }

    @PreAuthorize(value = "hasAnyAuthority('ADMIN')")
    @GetMapping("/departments")
    public ResponseEntity<List<DepartmentDTO>> getDepartmentsWithUsers() {
        return ResponseEntity.ok(userService.getDepartmentsWithUsers());
    }

    @PreAuthorize(value = "hasAnyAuthority('ADMIN')")
    @PostMapping("/{registrationNumber}/send-registration-email")
    public ResponseEntity<Void> sendRegistrationEmail(@PathVariable String registrationNumber) {
        passwordService.resendRegistrationEmail(registrationNumber);
        return ResponseEntity.ok().build();
    }

    @PreAuthorize(value = "hasAnyAuthority('ADMIN')")
    @GetMapping("/{registrationNumber}/notification-modules")
    public ResponseEntity<List<Long>> getNotificationModules(@PathVariable String registrationNumber) {
        return ResponseEntity.ok(userService.getUserNotificationModuleIds(registrationNumber));
    }
}
