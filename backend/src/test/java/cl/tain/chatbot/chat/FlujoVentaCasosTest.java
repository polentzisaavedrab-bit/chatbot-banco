package cl.tain.chatbot.chat;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import cl.tain.chatbot.auth.Usuario;
import cl.tain.chatbot.auth.UsuarioAutenticado;
import cl.tain.chatbot.auth.UsuarioRepository;
import cl.tain.chatbot.cliente.ClienteService;
import cl.tain.chatbot.cliente.ClientesDePrueba;

/** Casos alternativos del flujo de venta: otros productos, cambios de opinión, negativas y errores. */
@SpringBootTest
class FlujoVentaCasosTest {

    @Autowired
    private ChatService chat;
    @Autowired
    private UsuarioRepository usuarios;
    @Autowired
    private ClienteService clientes;

    private String sesion;
    private UsuarioAutenticado usuario;

    @BeforeEach
    void nuevaSesion() {
        sesion = UUID.randomUUID().toString();
        usuario = null;
    }

    private ChatResponse decir(String mensaje) {
        return chat.responder(new ChatRequest(sesion, mensaje), usuario);
    }

    private void iniciarSesion() {
        Usuario u = ClientesDePrueba.crearUsuario(usuarios, "Pedro Soto");
        usuario = new UsuarioAutenticado(u.getId(), u.getRut(), u.getNombre());
    }

    @Test
    void tarjetaDeCreditoPideCupoYMuestraMantencion() {
        ChatResponse r = decir("Quiero una tarjeta de crédito");
        assertThat(r.respuesta()).contains("¿Qué cupo te gustaría tener?");
        r = decir("1 millón");
        assertThat(r.estado()).isEqualTo(EstadoConversacion.CONFIRMACION);
        assertThat(r.resumen().lineas())
            .anyMatch(l -> l.etiqueta().equals("Cupo solicitado") && l.valor().equals("$1.000.000"))
            .anyMatch(l -> l.etiqueta().equals("Mantención") && l.valor().equals("$2.990 al mes"));
    }

    @Test
    void depositoConNumerosSinUnidad() {
        decir("Quiero un depósito a plazo");
        ChatResponse r = decir("500000");
        assertThat(r.respuesta()).contains("¿A qué plazo quieres invertir?");
        r = decir("6");
        assertThat(r.estado()).isEqualTo(EstadoConversacion.CONFIRMACION);
        assertThat(r.resumen().lineas()).anyMatch(l -> l.valor().equals("$500.000"));
    }

    @Test
    void cambiaDeProductoEnMedioDeLaSimulacion() {
        decir("Quiero un crédito de consumo");
        ChatResponse r = decir("mejor un depósito a plazo");
        assertThat(r.estado()).isEqualTo(EstadoConversacion.SIMULACION);
        assertThat(r.respuesta()).contains("Depósito a Plazo").contains("invertir");
    }

    @Test
    void simularSinProductoSoloOfreceSimulables() {
        ChatResponse r = decir("Quiero simular");
        assertThat(r.estado()).isEqualTo(EstadoConversacion.SELECCION_PRODUCTO);
        assertThat(r.productos()).hasSize(2);
        assertThat(r.opciones()).contains("Simular Crédito de Consumo");
    }

    @Test
    void decirQueNoEnLaSeleccionCancela() {
        decir("Quiero contratar algo");
        assertThat(decir("no").estado()).isEqualTo(EstadoConversacion.INICIO);
    }

    @Test
    void decirQueNoEnLaConfirmacionCancela() {
        decir("Simular crédito de 2 millones a 12 meses");
        ChatResponse r = decir("no");
        assertThat(r.estado()).isEqualTo(EstadoConversacion.INICIO);
        assertThat(r.respuesta()).contains("cancelé");
    }

    @Test
    void plazoFueraDeRango() {
        ChatResponse r = decir("Simular crédito de 2 millones a 100 meses");
        assertThat(r.estado()).isEqualTo(EstadoConversacion.SIMULACION);
        assertThat(r.respuesta()).contains("El plazo debe estar entre 6 y 60 meses");
    }

    @Test
    void preguntaEnLaConfirmacionNoPierdeElResumen() {
        decir("Simular crédito de 2 millones a 12 meses");
        ChatResponse r = decir("¿Cuál es el horario de atención?");
        assertThat(r.estado()).isEqualTo(EstadoConversacion.CONFIRMACION);
        assertThat(r.respuesta()).contains("9:00 a 14:00").contains("Continuemos");
        assertThat(r.resumen()).isNotNull();
    }

    @Test
    void preguntaMientrasLlenaLosDatos() {
        iniciarSesion();
        decir("Quiero abrir una cuenta vista");
        decir("sí");
        ChatResponse r = decir("¿Es seguro contratar por este chat?");
        assertThat(r.estado()).isEqualTo(EstadoConversacion.DATOS_PERSONALES);
        assertThat(r.respuesta()).contains("cifrados").contains("Continuemos");
        assertThat(r.accion()).isEqualTo("FORMULARIO_DATOS");
    }

    @Test
    void respuestaIncomprensibleEnElResumenDelContrato() {
        iniciarSesion();
        decir("Quiero abrir una cuenta vista");
        decir("sí");
        clientes.guardar(usuario.id(), ClientesDePrueba.datos(900_000));
        decir("Ya completé mis datos");
        ChatResponse r = decir("asdfgh");
        assertThat(r.estado()).isEqualTo(EstadoConversacion.RESUMEN_CONTRATO);
        assertThat(r.respuesta()).startsWith("No entendí tu respuesta");
        assertThat(r.resumen().titulo()).isEqualTo("Contrato: Cuenta Vista Digital");
    }

    @Test
    void sinSesionNoSeMuestraElContrato() {
        iniciarSesion();
        decir("Quiero abrir una cuenta vista");
        decir("sí");
        clientes.guardar(usuario.id(), ClientesDePrueba.datos(900_000));
        decir("Ya completé mis datos");

        usuario = null; // cerró sesión
        ChatResponse r = decir("Sí, firmar");
        assertThat(r.estado()).isEqualTo(EstadoConversacion.AUTENTICACION);
        assertThat(r.accion()).isEqualTo("LOGIN");
        assertThat(r.resumen()).isNull();
    }
}
