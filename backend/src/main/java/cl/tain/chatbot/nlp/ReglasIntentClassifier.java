package cl.tain.chatbot.nlp;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.stereotype.Component;

/** Clasifica intenciones buscando palabras clave (con tolerancia a errores de tipeo) y frases típicas. */
@Component
public class ReglasIntentClassifier implements IntentClassifier {

    private static final Map<Intencion, String> PALABRAS_CLAVE = Map.ofEntries(
        Map.entry(Intencion.SALUDO, "hola,buenas,buenos,saludos,hey,holi"),
        Map.entry(Intencion.DESPEDIDA, "gracias,chao,adios"),
        Map.entry(Intencion.AYUDA, "ayuda,ayudame,menu"),
        Map.entry(Intencion.VER_PRODUCTOS, "productos,servicios,catalogo,ofrecen,ofrece,opciones"),
        Map.entry(Intencion.INFO_PRODUCTO, "saber,informacion,info,detalle,detalles,conocer,explicar,explica,cuentame,describir"),
        Map.entry(Intencion.CONTRATAR, "contratar,contrata,contratarlo,solicitar,solicito,pedir,adquirir,sacar,abrir,tomar,comprar,obtener"),
        Map.entry(Intencion.SIMULAR, "simular,simula,simulacion,cotizar,cotizacion,cuota,cuotas,calcular,calcula"),
        Map.entry(Intencion.CONFIRMAR, "si,ok,okay,dale,claro,acepto,aceptar,confirmo,confirmar,correcto,perfecto,continuar,sigamos,seguir,listo,vale"),
        Map.entry(Intencion.NEGAR, "no,nop,nunca,tampoco"),
        Map.entry(Intencion.CAMBIAR, "cambiar,cambia,modificar,modifica,corregir,otro,otra"),
        Map.entry(Intencion.CANCELAR, "cancelar,cancela,cancelo,salir,detener,olvidalo,olvida,terminar,anular"));

    /** Verbos que, junto al nombre de un producto, indican intención de contratarlo. */
    private static final Set<String> DESEO = Set.of("quiero", "quisiera", "necesito", "interesa", "gustaria");

    private final TextNormalizer normalizer;
    private final Map<Intencion, Set<String>> palabrasPorIntencion = new EnumMap<>(Intencion.class);

    public ReglasIntentClassifier(TextNormalizer normalizer) {
        this.normalizer = normalizer;
        PALABRAS_CLAVE.forEach((intencion, lista) -> palabrasPorIntencion.put(intencion,
            normalizer.tokensDeLista(lista).stream().collect(Collectors.toSet())));
    }

    @Override
    public Set<Intencion> clasificar(String mensaje, boolean mencionaProducto) {
        Set<String> palabras = normalizer.palabras(mensaje);
        String texto = " " + normalizer.normalizar(mensaje) + " ";
        Set<Intencion> resultado = EnumSet.noneOf(Intencion.class);

        palabrasPorIntencion.forEach((intencion, claves) -> {
            if (palabras.stream().anyMatch(p -> normalizer.contieneSimilar(claves, p))) {
                resultado.add(intencion);
            }
        });

        // Frases de más de una palabra
        if (texto.contains(" ya no ")) resultado.add(Intencion.CANCELAR);
        if (texto.contains(" de acuerdo ")) resultado.add(Intencion.CONFIRMAR);

        // "Quiero un crédito" -> contratar (salvo que pida información: "quiero saber del crédito")
        if (mencionaProducto && palabras.stream().anyMatch(DESEO::contains)
            && !resultado.contains(Intencion.INFO_PRODUCTO)) {
            resultado.add(Intencion.CONTRATAR);
        }
        return resultado;
    }
}
