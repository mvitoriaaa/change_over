package com.foxconn.smtchangeover.bom;

import com.foxconn.smtchangeover.audit.AuditingDateTimeProvider;
import com.foxconn.smtchangeover.model.Bom;
import com.foxconn.smtchangeover.repository.BomRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.testcontainers.containers.MSSQLServerContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@Testcontainers
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("test")
@Import(AuditingDateTimeProvider.class)
public class BomRepositoryTest {

    @Container
    static MSSQLServerContainer<?> sqlServerContainer =
            new MSSQLServerContainer<>("mcr.microsoft.com/mssql/server:2019-latest").acceptLicense();

    @DynamicPropertySource
    static void setProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", sqlServerContainer::getJdbcUrl);
        registry.add("spring.datasource.username", sqlServerContainer::getUsername);
        registry.add("spring.datasource.password", sqlServerContainer::getPassword);
    }

    @Autowired
    private BomRepository bomRepository;

    private Bom bom1, bom2, bom3;

    @BeforeEach
    void setUp() {
        LocalDateTime now = LocalDateTime.now();
        
        // BOM 1 - PN-ABC, REV-A, LINHA-01
        bom1 = Bom.builder()
                .externalIdBom(100L)
                .partNumber("PN-ABC")
                .boardRevision("REV-A")
                .bomRevision("BOM-001")
                .fileName("file1.xlsx")
                .fileExtension(".xlsx")
                .createUser("user.test1")
                .uploadedAt(now)
                .build();

        // BOM 2 - PN-DEF, REV-B, LINHA-02
        bom2 = Bom.builder()
                .externalIdBom(200L)
                .partNumber("PN-DEF")
                .boardRevision("REV-B")
                .bomRevision("BOM-002")
                .fileName("file2.xlsx")
                .fileExtension(".xlsx")
                .createUser("user.test2")
                .uploadedAt(now)
                .build();

        // BOM 3 - PN-ABC (Duplicata de Part Number), REV-C, LINHA-01
        bom3 = Bom.builder()
                .externalIdBom(300L)
                .partNumber("PN-ABC")
                .boardRevision("REV-C")
                .bomRevision("BOM-003")
                .fileName("file3.xlsx")
                .fileExtension(".xlsx")
                .createUser("user.test3")
                .uploadedAt(now)
                .build();

        bomRepository.saveAll(Arrays.asList(bom1, bom2, bom3));
    }

    @Test
    @DisplayName("Verificar se o contexto da aplicação está sendo carregado")
    void testDeContexto() {
        System.out.println("Contexto de teste carregado com sucesso!");
    }

    @Test
    @DisplayName("Deve encontrar uma BOM pelo External ID quando ela existir")
    void findByExternalIdBom_deveEncontrarBom_quandoExistir() {
        // ACT
        Optional<Bom> found = bomRepository.findByExternalIdBom(100L);

        // ASSERT
        assertThat(found).isPresent();
        assertThat(found.get().getExternalIdBom()).isEqualTo(100L);
        assertThat(found.get().getPartNumber()).isEqualTo("PN-ABC");
    }

    @Test
    @DisplayName("Deve retornar vazio ao procurar por um External ID que não existe")
    void findByExternalIdBom_deveRetornarVazio_quandoNaoExistir() {
        // ACT
        Optional<Bom> found = bomRepository.findByExternalIdBom(999L);

        // ASSERT
        assertThat(found).isNotPresent();
    }

    @Test
    @DisplayName("Deve encontrar todas as BOMs por Part Number")
    void findByPartNumber_deveEncontrarTodasBOMs_paraPartNumberComum() {
        // ACT
        List<Bom> found = bomRepository.findByPartNumber("PN-ABC");

        // ASSERT
        assertThat(found).hasSize(2);
        assertThat(found).containsExactlyInAnyOrder(bom1, bom3);
    }

    @Test
    @DisplayName("Deve retornar lista vazia ao procurar por um Part Number que não existe")
    void findByPartNumber_deveRetornarVazio_quandoNaoExistir() {
        // ACT
        List<Bom> found = bomRepository.findByPartNumber("PN-NON-EXISTENT");

        // ASSERT
        assertThat(found).isEmpty();
    }

    @Test
    @DisplayName("Deve retornar Part Numbers distintos e ordenados alfabeticamente")
    void findDistinctPartNumbers_deveRetornarListaCorreta() {
        // ACT
        List<String> partNumbers = bomRepository.findDistinctPartNumbers();

        // ASSERT
        assertThat(partNumbers).hasSize(2).containsExactly("PN-ABC", "PN-DEF");
    }
}