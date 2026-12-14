package com.ias.evaluacion.domain.model.claim;

import com.ias.evaluacion.domain.exception.InvalidFieldException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("Reportante: validación y enmascaramiento")
class ReporterTest {

    @ParameterizedTest(name = "{0} {1} es válido")
    @CsvSource({"CC, 123456", "CC, 1234567890", "CE, 654321", "NIT, 900123456-7", "NIT, 9001234567", "PA, AB12345"})
    void debeAceptarDocumentosConFormatoValido(DocumentType type, String number) {
        assertThatCode(() -> new Reporter(type, number, "Ana", "3001234567")).doesNotThrowAnyException();
    }

    @ParameterizedTest(name = "{0} {1} es inválido")
    @CsvSource({"CC, 12345", "CC, 12345678901", "CE, 12A456", "NIT, 90012345-6", "PA, AB-1234", "PA, A1234"})
    void debeRechazarDocumentosConFormatoInvalido(DocumentType type, String number) {
        assertThatThrownBy(() -> new Reporter(type, number, "Ana", "3001234567"))
                .isInstanceOf(InvalidFieldException.class)
                .hasMessage(type.invalidMessage())
                .extracting("field").isEqualTo("reportante.numeroDocumento");
    }

    @ParameterizedTest(name = "teléfono {0} es inválido")
    @CsvSource({"2157782140", "315778214", "31577821401", "315778214A"})
    void debeRechazarTelefonoQueNoEsCelularColombiano(String phone) {
        assertThatThrownBy(() -> new Reporter(DocumentType.CC, "63541287", "Marta", phone))
                .isInstanceOf(InvalidFieldException.class)
                .hasMessage(ClaimMessages.PHONE_FORMAT);
    }

    @Test
    @DisplayName("Enmascara documento y teléfono dejando solo los últimos 4 dígitos, también en toString")
    void debeEnmascararDocumentoYTelefono() {
        Reporter reporter = new Reporter(DocumentType.CC, "63541287", "Marta Lucía Pinzón Ardila", "3157782140");

        assertThat(reporter.maskedDocumentNumber()).isEqualTo("******1287");
        assertThat(reporter.maskedPhone()).isEqualTo("******2140");
        assertThat(reporter.toString()).doesNotContain("63541287").doesNotContain("3157782140");
    }

    @Test
    @DisplayName("Normaliza el NIT sin guion para detectar el mismo reportante")
    void debeNormalizarNitSinGuion() {
        assertThat(new Reporter(DocumentType.NIT, "900123456-7", "Admin", "3001234567").documentNumber())
                .isEqualTo("9001234567");
    }
}
