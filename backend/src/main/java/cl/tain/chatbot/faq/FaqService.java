package cl.tain.chatbot.faq;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.springframework.stereotype.Service;

import cl.tain.chatbot.nlp.TextNormalizer;
import cl.tain.chatbot.producto.Producto;

/**
 * Busca la pregunta frecuente que mejor responde al mensaje del cliente.
 * Puntaje: +1 por cada palabra del mensaje que es palabra clave de la FAQ
 * y +0,5 por cada palabra que aparece en el texto de la pregunta.
 */
@Service
public class FaqService {

    private final FaqRepository repository;
    private final TextNormalizer normalizer;

    public FaqService(FaqRepository repository, TextNormalizer normalizer) {
        this.repository = repository;
        this.normalizer = normalizer;
    }

    public List<Faq> listar() {
        return repository.findAll();
    }

    public Optional<FaqMatch> buscarMejor(String mensaje) {
        return buscarMejor(normalizer.tokens(mensaje), null);
    }

    /**
     * Busca la mejor FAQ para las palabras dadas.
     * Si se indica un producto, solo se consideran las FAQ generales y las de ese producto.
     */
    public Optional<FaqMatch> buscarMejor(Set<String> tokens, Producto producto) {
        if (tokens.isEmpty()) {
            return Optional.empty();
        }
        return repository.findAll().stream()
            .filter(faq -> producto == null || faq.getProducto() == null
                || faq.getProducto().getId().equals(producto.getId()))
            .map(faq -> new FaqMatch(faq, puntaje(tokens, faq)))
            .filter(m -> m.puntaje() > 0)
            .max(Comparator.comparingDouble(FaqMatch::puntaje));
    }

    private double puntaje(Set<String> tokens, Faq faq) {
        Set<String> claves = normalizer.tokensDeLista(faq.getPalabrasClave());
        Set<String> pregunta = normalizer.tokens(faq.getPregunta());
        double total = 0;
        for (String t : tokens) {
            if (normalizer.contieneSimilar(claves, t)) {
                total += 1;
            } else if (pregunta.contains(t)) {
                total += 0.5;
            }
        }
        return total;
    }
}
