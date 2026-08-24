package com.foxconn.smtchangeover.controller;

import com.foxconn.smtchangeover.controller.interfaces.IChangeOverModuleController;
import com.foxconn.smtchangeover.dto.ChangeOverModuleDTO;
import com.foxconn.smtchangeover.service.ChangeOverModuleService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/modules")
@RequiredArgsConstructor
public class ChangeOverModuleController implements IChangeOverModuleController {

    private final ChangeOverModuleService moduleService;

    @GetMapping
    public ResponseEntity<List<ChangeOverModuleDTO>> findAll() {
        return ResponseEntity.ok(moduleService.findAll());
    }
}
