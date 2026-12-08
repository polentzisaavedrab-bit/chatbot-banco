package cl.tain.chatbot.nlp;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class EntityExtractorTest {

    private final EntityExtractor extractor = new EntityExtractor(new TextNormalizer());

    @ParameterizedTest(name = "\"{0}\" -> monto={1}, plazo={2}, suelto={3}")
    @CsvSource(delimiter = '|', nullValues = "-", value = {
        "$1.500.000                         | 1500000 | -  | -",
        "1500000                            | 1500000 | -  | -",
        "quiero 2 millones                  | 2000000 | -  | -",
        "2,5 millones                       | 2500000 | -  | -",
        "500 mil                            | 500000  | -  | -",
        "medio millón                       | 500000  | -  | -",
        "300 lucas                          | 300000  | -  | -",
        "un millón a dos años               | 1000000 | 24 | -",
        "3 millones en 36 meses             | 3000000 | 36 | -",
        "24 meses                           | -       | 24 | -",
        "24                                 | -       | -  | 24",
        "hola                               | -       | -  | -",
    })
    void extraeMontosYPlazos(String texto, Long monto, Integer plazo, Long suelto) {
        Entidades e = extractor.extraer(texto);
        assertThat(e.monto()).isEqualTo(monto);
        assertThat(e.plazoMeses()).isEqualTo(plazo);
        assertThat(e.numeroSuelto()).isEqualTo(suelto);
    }
}
