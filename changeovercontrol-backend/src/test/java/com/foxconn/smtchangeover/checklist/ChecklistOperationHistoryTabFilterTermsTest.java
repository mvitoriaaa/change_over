package com.foxconn.smtchangeover.checklist;

import com.foxconn.smtchangeover.filterTerms.ChecklistOperationHistoryTabFilterTerms;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ChecklistOperationHistoryTabFilterTermsTest {

    @Test
    @DisplayName("Deve criar FilterTerms com todos os campos nulos")
    void deveCriarFilterTermsComTodosCamposNulos() {
        // Act
        ChecklistOperationHistoryTabFilterTerms filters = new ChecklistOperationHistoryTabFilterTerms(
                null, null, null
        );

        // Assert
        assertThat(filters).isNotNull();
        assertThat(filters.partNumbers()).isNull();
        assertThat(filters.smtLines()).isNull();
        assertThat(filters.keyword()).isNull();
    }

    @Test
    @DisplayName("Deve criar FilterTerms com partNumbers")
    void deveCriarFilterTermsComPartNumbers() {
        // Arrange
        List<String> partNumbers = Arrays.asList("PN-12345", "PN-67890");

        // Act
        ChecklistOperationHistoryTabFilterTerms filters = new ChecklistOperationHistoryTabFilterTerms(
                partNumbers, null, null
        );

        // Assert
        assertThat(filters.partNumbers()).isNotNull();
        assertThat(filters.partNumbers()).hasSize(2);
        assertThat(filters.partNumbers()).containsExactly("PN-12345", "PN-67890");
    }

    @Test
    @DisplayName("Deve criar FilterTerms com smtLines")
    void deveCriarFilterTermsComSmtLines() {
        // Arrange
        List<String> smtLines = Arrays.asList("SMT-LINE-01", "SMT-LINE-02");

        // Act
        ChecklistOperationHistoryTabFilterTerms filters = new ChecklistOperationHistoryTabFilterTerms(
                null, smtLines, null
        );

        // Assert
        assertThat(filters.smtLines()).isNotNull();
        assertThat(filters.smtLines()).hasSize(2);
        assertThat(filters.smtLines()).containsExactly("SMT-LINE-01", "SMT-LINE-02");
    }

    @Test
    @DisplayName("Deve criar FilterTerms com keyword")
    void deveCriarFilterTermsComKeyword() {
        // Act
        ChecklistOperationHistoryTabFilterTerms filters = new ChecklistOperationHistoryTabFilterTerms(
                null, null, "WO-001"
        );

        // Assert
        assertThat(filters.keyword()).isNotNull();
        assertThat(filters.keyword()).isEqualTo("WO-001");
    }

    @Test
    @DisplayName("Deve criar FilterTerms com todos os campos preenchidos")
    void deveCriarFilterTermsComTodosCamposPreenchidos() {
        // Arrange
        List<String> partNumbers = Arrays.asList("PN-12345", "PN-67890");
        List<String> smtLines = Arrays.asList("SMT-LINE-01", "SMT-LINE-02");
        String keyword = "WO-001";

        // Act
        ChecklistOperationHistoryTabFilterTerms filters = new ChecklistOperationHistoryTabFilterTerms(
                partNumbers, smtLines, keyword
        );

        // Assert
        assertThat(filters.partNumbers()).isEqualTo(partNumbers);
        assertThat(filters.smtLines()).isEqualTo(smtLines);
        assertThat(filters.keyword()).isEqualTo(keyword);
    }

    @Test
    @DisplayName("Deve comparar igualdade entre objetos FilterTerms iguais")
    void deveCompararIgualdadeEntreObjetosIguais() {
        // Arrange
        List<String> partNumbers = List.of("PN-12345");
        List<String> smtLines = List.of("SMT-LINE-01");
        String keyword = "WO-001";

        ChecklistOperationHistoryTabFilterTerms filters1 = new ChecklistOperationHistoryTabFilterTerms(
                partNumbers, smtLines, keyword
        );
        ChecklistOperationHistoryTabFilterTerms filters2 = new ChecklistOperationHistoryTabFilterTerms(
                partNumbers, smtLines, keyword
        );

        // Act & Assert
        assertThat(filters1).isEqualTo(filters2);
        assertThat(filters1.hashCode()).isEqualTo(filters2.hashCode());
    }

    @Test
    @DisplayName("Deve comparar diferença entre objetos FilterTerms diferentes")
    void deveCompararDiferencaEntreObjetosDiferentes() {
        // Arrange
        ChecklistOperationHistoryTabFilterTerms filters1 = new ChecklistOperationHistoryTabFilterTerms(
                List.of("PN-12345"), null, null
        );
        ChecklistOperationHistoryTabFilterTerms filters2 = new ChecklistOperationHistoryTabFilterTerms(
                List.of("PN-67890"), null, null
        );

        // Act & Assert
        assertThat(filters1).isNotEqualTo(filters2);
    }

    @Test
    @DisplayName("Deve gerar toString adequado")
    void deveGerarToStringAdequado() {
        // Arrange
        ChecklistOperationHistoryTabFilterTerms filters = new ChecklistOperationHistoryTabFilterTerms(
                List.of("PN-12345"), List.of("SMT-LINE-01"), "WO-001"
        );

        // Act
        String toString = filters.toString();

        // Assert
        assertThat(toString).contains("ChecklistOperationHistoryTabFilterTerms");
        assertThat(toString).contains("PN-12345");
        assertThat(toString).contains("SMT-LINE-01");
        assertThat(toString).contains("WO-001");
    }

    @Test
    @DisplayName("Deve criar FilterTerms com listas vazias")
    void deveCriarFilterTermsComListasVazias() {
        // Act
        ChecklistOperationHistoryTabFilterTerms filters = new ChecklistOperationHistoryTabFilterTerms(
                Collections.emptyList(), Collections.emptyList(), ""
        );

        // Assert
        assertThat(filters.partNumbers()).isEmpty();
        assertThat(filters.smtLines()).isEmpty();
        assertThat(filters.keyword()).isEmpty();
    }

    @Test
    @DisplayName("Deve aplicar múltiplos filtros simultaneamente")
    void deveAplicarMultiplosFiltros() {
        // Arrange
        ChecklistOperationHistoryTabFilterTerms filters = new ChecklistOperationHistoryTabFilterTerms(
                List.of("PN-12345"),
                List.of("SMT-LINE-01"),
                "WO-001"
        );

        // Assert
        assertThat(filters.partNumbers()).containsExactly("PN-12345");
        assertThat(filters.smtLines()).containsExactly("SMT-LINE-01");
        assertThat(filters.keyword()).isEqualTo("WO-001");
    }
}
