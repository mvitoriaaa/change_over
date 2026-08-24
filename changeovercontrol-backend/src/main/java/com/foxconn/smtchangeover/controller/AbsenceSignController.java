package com.foxconn.smtchangeover.controller;

import com.foxconn.smtchangeover.controller.interfaces.IAbsenceSignController;
import com.foxconn.smtchangeover.dto.Absence.AbsenceSignRequestWithRegistrationsDTO;
import com.foxconn.smtchangeover.dto.Absence.AbsenceSignResponseWithRegistrationsDTO;
import com.foxconn.smtchangeover.dto.AbsenceSignDTO;
import com.foxconn.smtchangeover.service.AbsenceSignService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.util.MultiValueMap;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/absence")
@RequiredArgsConstructor
@Slf4j
public class AbsenceSignController implements IAbsenceSignController {
    private final AbsenceSignService absenceSignService;

    @PreAuthorize("hasAnyAuthority('ADMIN', 'COORDINATOR_AUTO_ESCALATION', 'MANAGER_AUTO_ESCALATION', 'COORDINATOR_CHECKLIST_MANAGEMENT', 'MANAGER_CHECKLIST_MANAGEMENT')")
    @GetMapping
    public ResponseEntity<Page<AbsenceSignResponseWithRegistrationsDTO>> getAllAbsenceSigns(
            @RequestParam(required = true) MultiValueMap<String, String> filters,
            @RequestParam(required = false, name = "keyword") String keyword,
            @RequestParam(required = true, name = "registrationId") Long registrationId,
            Pageable pageable
    ) {
        Page<AbsenceSignResponseWithRegistrationsDTO> absences = absenceSignService
                .getAllAbsenceSignByUserRegistration(
                        registrationId,
                        keyword,
                        filters,
                        pageable
                );

        return ResponseEntity.ok(absences);
    }

    @PreAuthorize("hasAnyAuthority('ADMIN', 'COORDINATOR_AUTO_ESCALATION', 'MANAGER_AUTO_ESCALATION', 'COORDINATOR_CHECKLIST_MANAGEMENT', 'MANAGER_CHECKLIST_MANAGEMENT')")
    @GetMapping("/{id}")
    public ResponseEntity<AbsenceSignResponseWithRegistrationsDTO> getAbsenceSignById(
            @PathVariable(name = "id") Long id
    ) {
        AbsenceSignResponseWithRegistrationsDTO absence = absenceSignService.getAbsenceSignById(id);
        return ResponseEntity.ok(absence);
    }

    @PreAuthorize("hasAnyAuthority('ADMIN', 'COORDINATOR_AUTO_ESCALATION', 'MANAGER_AUTO_ESCALATION', 'COORDINATOR_CHECKLIST_MANAGEMENT', 'MANAGER_CHECKLIST_MANAGEMENT')")
    @PostMapping
    public ResponseEntity<AbsenceSignResponseWithRegistrationsDTO> createAbsenceSign(
            @RequestBody AbsenceSignRequestWithRegistrationsDTO request
    ) {
        AbsenceSignResponseWithRegistrationsDTO absence = absenceSignService.createAbsenceSign(request);
        return ResponseEntity.ok(absence);
    }

    @PreAuthorize("hasAnyAuthority('ADMIN', 'COORDINATOR_AUTO_ESCALATION', 'MANAGER_AUTO_ESCALATION', 'COORDINATOR_CHECKLIST_MANAGEMENT', 'MANAGER_CHECKLIST_MANAGEMENT')")
    @PutMapping("/{id}")
    public ResponseEntity<AbsenceSignResponseWithRegistrationsDTO> updateAbsenceSign(
            @PathVariable(name = "id") Long id,
            @RequestBody AbsenceSignDTO.UpdateWithRegistrations updateRequest
    ) {
        AbsenceSignResponseWithRegistrationsDTO absence = absenceSignService.updateAbsenceSign(updateRequest, id);
        return ResponseEntity.ok(absence);
    }

    @PreAuthorize("hasAnyAuthority('ADMIN', 'COORDINATOR_AUTO_ESCALATION', 'MANAGER_AUTO_ESCALATION', 'COORDINATOR_CHECKLIST_MANAGEMENT', 'MANAGER_CHECKLIST_MANAGEMENT')")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteAbsenceSign(@PathVariable(name = "id") Long id) {
        absenceSignService.deleteAbsenceSign(id);
        return ResponseEntity.noContent().build();
    }
}