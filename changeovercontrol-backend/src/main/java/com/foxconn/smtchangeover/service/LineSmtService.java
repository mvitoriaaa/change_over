package com.foxconn.smtchangeover.service;

import com.foxconn.smtchangeover.dto.register.lineSmt.LineSmtRequestDTO;
import com.foxconn.smtchangeover.exceptions.EntityNotFoundException;
import com.foxconn.smtchangeover.model.LineSmt;
import com.foxconn.smtchangeover.repository.LineSmtRepository;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class LineSmtService {
    private final LineSmtRepository lineSmtRepository;

    public LineSmt getLineSmtById(Long id) {
        return lineSmtRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Line SMT não encontrado com ID: " + id));
    }

    public LineSmt getLineSmtByName(String smtLineName) {
        return lineSmtRepository.findByName(smtLineName)
                .orElseThrow(() -> new EntityNotFoundException("Line SMT não encontrado com o nome: " + smtLineName));
    }

    @Transactional
    public LineSmt createSmtLine(
            @NotNull LineSmtRequestDTO lineSmtRequestDTO
    ) {
        LineSmt lineSmt = lineSmtRequestDTO.toEntity();

        boolean existsByName = lineSmtRepository.existsByName(lineSmt.getName());

        if (existsByName) {
            log.info("Line SMT já existe com o nome: {},", lineSmt.getName());
            return getLineSmtByName(lineSmt.getName());
        }

        return lineSmtRepository.save(lineSmt);
    }

    @Transactional
    public LineSmt findOrCreateLineSmtByName(String smtLineName) {
        LineSmt lineSmt = getLineSmtByName(smtLineName);

        if (lineSmt == null) {
            log.info("Linha SMT não encontrada, criando nova: {}", smtLineName);
            lineSmt = createSmtLine(
                    LineSmtRequestDTO.builder()
                            .name(smtLineName)
                            .description("Linha SMT criada automaticamente")
                            .build()
            );
        }

        return lineSmt;
    }

    public List<LineSmt> getAllLineSmt() {
        return lineSmtRepository.findAll();
    }
}