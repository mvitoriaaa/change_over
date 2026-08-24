package com.foxconn.smtchangeover.controller;

import com.foxconn.smtchangeover.dto.userReviewChecklist.UserReviewChecklistRejectDTO;
import com.foxconn.smtchangeover.dto.userReviewChecklist.UserReviewChecklistResponseDTO;
import com.foxconn.smtchangeover.service.UserReviewsChecklistTemplateService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/approvals-users")
@RequiredArgsConstructor
@Slf4j
public class UserReviewChecklistController {
    private final UserReviewsChecklistTemplateService usuarioAvaliaChecklistTemplateService;

    @PreAuthorize("hasAnyAuthority('ADMIN', 'COORDINATOR_CHECKLIST_MANAGEMENT', 'MANAGER_CHECKLIST_MANAGEMENT')")
    @PatchMapping("/approve/{checklistId}")
    public ResponseEntity<Void> approve(
            @PathVariable(name = "checklistId") Long checklistId
    ) {
        usuarioAvaliaChecklistTemplateService.executeApprove(checklistId);
        return ResponseEntity.noContent().build();
    }


    @PreAuthorize("hasAnyAuthority('ADMIN', 'COORDINATOR_CHECKLIST_MANAGEMENT', 'MANAGER_CHECKLIST_MANAGEMENT')")
    @PostMapping("/reject")
    public ResponseEntity<Void> reject(
            @RequestBody @Valid UserReviewChecklistRejectDTO userReviewChecklistRejectDTO
    ) {
        usuarioAvaliaChecklistTemplateService.executeReject(userReviewChecklistRejectDTO);
        return ResponseEntity.noContent().build();
    }

    @PreAuthorize("hasAnyAuthority('ADMIN', 'TECHNICIAN_CHECKLIST_MANAGEMENT', 'COORDINATOR_CHECKLIST_MANAGEMENT', 'MANAGER_CHECKLIST_MANAGEMENT')")
    @GetMapping("/{checklistId}")
    public ResponseEntity<List<UserReviewChecklistResponseDTO>> getApprovalUsers(
            @PathVariable(name = "checklistId") Long checklistId) {

        List<UserReviewChecklistResponseDTO> approvals = usuarioAvaliaChecklistTemplateService
                .getAllUsersReviewChecklist(checklistId);
        return ResponseEntity.ok(approvals);
    }
}