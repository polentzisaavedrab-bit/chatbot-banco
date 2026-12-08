package cl.tain.chatbot.nlp;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class ReglasIntentClassifierTest {

    private final TextNormalizer normalizer = new TextNormalizer();
    private final ReglasIntentClassifier classifier = new ReglasIntentClassifier(normalizer);

    @ParameterizedTest(name = "\"{0}\" -> {1}")
    @CsvSource(delimiter = '|', value = {
        "Hola, buenas tardes              | SALUDO",
        "Muchas gracias                   | DESPEDIDA",
        "¿Qué productos tienen?           | VER_PRODUCTOS",
        "Quiero contratar algo            | CONTRATAR",
        "Me gustaría simular una cuota    | SIMULAR",
        "Sí, continuar                    | CONFIRMAR",
        "de acuerdo                       | CONFIRMAR",
        "no                               | NEGAR",
        "Cambiar monto                    | CAMBIAR",
        "Cancelar                         | CANCELAR",
        "ya no quiero                     | CANCELAR",
        "quiero contartar                 | CONTRATAR",
        "simualr                          | SIMULAR",
    })
    void detectaIntencion(String mensaje, Intencion esperada) {
        assertThat(classifier.clasificar(mensaje, false)).contains(esperada);
    }

    @Test
    void quieroMasProductoEsContratar() {
        assertThat(classifier.clasificar("quiero un préstamo", true)).contains(Intencion.CONTRATAR);
        assertThat(classifier.clasificar("quiero saber del préstamo", true))
            .contains(Intencion.INFO_PRODUCTO).doesNotContain(Intencion.CONTRATAR);
    }

    @Test
    void mensajeSinSentidoNoTieneIntencion() {
        assertThat(classifier.clasificar("asdfgh qwerty", false)).isEmpty();
    }
}
