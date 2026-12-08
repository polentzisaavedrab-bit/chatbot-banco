package cl.tain.chatbot.nlp;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class TextNormalizerTest {

    private final TextNormalizer normalizer = new TextNormalizer();

    @Test
    void quitaTildesSignosYMayusculas() {
        assertThat(normalizer.normalizar("¿Cuál es la TASA de interés?")).isEqualTo("cual es la tasa de interes");
    }

    @Test
    void eliminaStopwordsYPlurales() {
        assertThat(normalizer.tokens("¿Cuáles son los requisitos del crédito?"))
            .containsExactly("requisito", "credito");
    }

    @Test
    void textoVacioNoTieneTokens() {
        assertThat(normalizer.tokens("  ¿?  ")).isEmpty();
        assertThat(normalizer.tokens(null)).isEmpty();
    }

    @Test
    void listaDePalabrasClave() {
        assertThat(normalizer.tokensDeLista("Tasa, Intereses ,crédito")).containsExactly("tasa", "interese", "credito");
    }
}
