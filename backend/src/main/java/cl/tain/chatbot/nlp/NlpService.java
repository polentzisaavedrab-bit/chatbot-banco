package cl.tain.chatbot.nlp;

import java.util.Set;

import org.springframework.stereotype.Service;

import cl.tain.chatbot.producto.Producto;
import cl.tain.chatbot.producto.ProductoService;

/** Punto de entrada del procesamiento de lenguaje natural: analiza un mensaje completo. */
@Service
public class NlpService {

    private static final Set<String> INTERROGATIVOS = Set.of("cual", "cuales", "como", "que", "cuanto", "cuanta",
        "donde", "cuando");

    private final TextNormalizer normalizer;
    private final IntentClassifier classifier;
    private final EntityExtractor extractor;
    private final ProductoService productoService;

    public NlpService(TextNormalizer normalizer, IntentClassifier classifier, EntityExtractor extractor,
                      ProductoService productoService) {
        this.normalizer = normalizer;
        this.classifier = classifier;
        this.extractor = extractor;
        this.productoService = productoService;
    }

    public AnalisisMensaje analizar(String mensaje) {
        Producto producto = productoService.detectar(mensaje).orElse(null);
        return new AnalisisMensaje(
            mensaje,
            normalizer.tokens(mensaje),
            classifier.clasificar(mensaje, producto != null),
            producto,
            extractor.extraer(mensaje),
            esPregunta(mensaje));
    }

    private boolean esPregunta(String mensaje) {
        if (mensaje.contains("?")) {
            return true;
        }
        String normalizado = normalizer.normalizar(mensaje);
        String[] palabras = normalizado.split(" ");
        return palabras.length >= 3 && INTERROGATIVOS.contains(palabras[0]);
    }
}
