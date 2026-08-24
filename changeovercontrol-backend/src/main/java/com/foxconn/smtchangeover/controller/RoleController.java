package com.foxconn.smtchangeover.controller;

import com.foxconn.smtchangeover.controller.interfaces.IRoleController;
import com.foxconn.smtchangeover.dto.RoleDTO;
import com.foxconn.smtchangeover.service.RoleService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/roles")
@RequiredArgsConstructor
public class RoleController implements IRoleController {

    private final RoleService roleService;

    @GetMapping
    public ResponseEntity<List<RoleDTO.RoleResumeDTO>> findAll() {
        return ResponseEntity.ok(roleService.findAll());
    }
}
