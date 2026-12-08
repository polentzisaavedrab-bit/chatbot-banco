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
import cl.tain.chatbot.contrato.ContratoService;
import cl.tain.chatbot.contrato.EstadoContrato;
import cl.tain.chatbot.contrato.FirmaRequest;

/** Conversaciones completas de varios mensajes sobre el proceso de venta. */
@SpringBootTest
class FlujoVentaTest {

    @Autowired
    private ChatService chat;
    @Autowired
    private UsuarioRepository usuarios;
    @Autowired
    private ClienteService clientes;
    @Autowired
    private ContratoService contratos;

    private String sesion;

    @BeforeEach
    void nuevaSesion() {
        sesion = UUID.randomUUID().toString();
    }

    private ChatResponse decir(String mensaje) {
        return chat.responder(new ChatRequest(sesion, mensaje));
    }

    @Test
    void ventaDeCreditoPasoAPaso() {
        ChatResponse r = decir("Quiero contratar un crédito");
        assertThat(r.estado()).isEqualTo(EstadoConversacion.SIMULACION);
        assertThat(r.respuesta()).contains("¿Cuánto dinero necesitas?");

        r = decir("2 millones");
        assertThat(r.estado()).isEqualTo(EstadoConversacion.SIMULACION);
        assertThat(r.respuesta()).contains("¿En cuántos meses");

        r = decir("24");
        assertThat(r.estado()).isEqualTo(EstadoConversacion.CONFIRMACION);
        assertThat(r.resumen().titulo()).isEqualTo("Crédito de Consumo");
        assertThat(r.resumen().lineas()).anyMatch(l -> l.etiqueta().equals("Cuota mensual"));

        r = decir("Sí, continuar");
        assertThat(r.estado()).isEqualTo(EstadoConversacion.AUTENTICACION);
        assertThat(r.accion()).isEqualTo("LOGIN");
    }

    @Test
    void trasIniciarSesionPideLosDatosPersonales() {
        decir("Simular crédito de 2 millones a 12 meses");
        decir("Sí, continuar");
        UsuarioAutenticado ana = new UsuarioAutenticado(1L, "12345678-5", "Ana Pérez");

        ChatResponse r = chat.responder(new ChatRequest(sesion, "Ya inicié sesión"), ana);
        assertThat(r.estado()).isEqualTo(EstadoConversacion.DATOS_PERSONALES);
        assertThat(r.respuesta()).startsWith("Gracias, Ana.");
        assertThat(r.accion()).isEqualTo("FORMULARIO_DATOS");

        // Sin token (sesión cerrada) se vuelve a pedir el inicio de sesión
        r = decir("hola");
        assertThat(r.estado()).isEqualTo(EstadoConversacion.AUTENTICACION);

        // Otra persona no puede continuar la conversación de Ana con el mismo sessionId
        UsuarioAutenticado otro = new UsuarioAutenticado(2L, "9876543-3", "Otro");
        chat.responder(new ChatRequest(sesion, "listo"), ana);
        r = chat.responder(new ChatRequest(sesion, "sigo yo"), otro);
        assertThat(r.estado()).isEqualTo(EstadoConversacion.DATOS_PERSONALES);
        assertThat(r.respuesta()).startsWith("Gracias, Otro.");
    }

    @Test
    void clienteYaAutenticadoSaltaElLogin() {
        UsuarioAutenticado ana = new UsuarioAutenticado(1L, "12345678-5", "Ana Pérez");
        chat.responder(new ChatRequest(sesion, "Quiero abrir una cuenta vista"), ana);
        ChatResponse r = chat.responder(new ChatRequest(sesion, "sí"), ana);
        assertThat(r.estado()).isEqualTo(EstadoConversacion.DATOS_PERSONALES);
    }

    @Test
    void todoEnUnSoloMensaje() {
        ChatResponse r = decir("¿Cuánto sería la cuota de un préstamo de 3 millones a 36 meses?");
        assertThat(r.estado()).isEqualTo(EstadoConversacion.CONFIRMACION);
        assertThat(r.resumen().lineas()).anyMatch(l -> l.valor().equals("$3.000.000"));
        assertThat(r.resumen().lineas()).anyMatch(l -> l.valor().equals("36 meses"));
        assertThat(r.resumen().lineas()).anyMatch(l -> l.valor().equals("18,5% anual (1,54% mensual)"));
    }

    @Test
    void montoFueraDeRangoSePideDeNuevo() {
        decir("Simular un crédito");
        ChatResponse r = decir("100 millones");
        assertThat(r.estado()).isEqualTo(EstadoConversacion.SIMULACION);
        assertThat(r.respuesta()).contains("El monto debe estar entre $500.000 y $30.000.000");
    }

    @Test
    void sinProductoPreguntaCualContratar() {
        ChatResponse r = decir("Quiero contratar algo");
        assertThat(r.estado()).isEqualTo(EstadoConversacion.SELECCION_PRODUCTO);
        assertThat(r.productos()).hasSize(4);

        r = decir("la cuenta vista");
        // La cuenta vista no necesita monto ni plazo: va directo al resumen
        assertThat(r.estado()).isEqualTo(EstadoConversacion.CONFIRMACION);
        assertThat(r.resumen().titulo()).isEqualTo("Cuenta Vista Digital");
    }

    @Test
    void preguntaEnMedioDeLaVentaNoPierdeElAvance() {
        decir("Quiero un depósito a plazo");
        decir("1 millón");
        ChatResponse r = decir("¿Cuál es el horario de atención?");
        assertThat(r.estado()).isEqualTo(EstadoConversacion.SIMULACION);
        assertThat(r.respuesta()).contains("9:00 a 14:00").contains("Continuemos").contains("plazo");

        r = decir("6 meses");
        assertThat(r.estado()).isEqualTo(EstadoConversacion.CONFIRMACION);
        assertThat(r.resumen().lineas()).anyMatch(l -> l.etiqueta().equals("Ganancia estimada")
            && l.valor().equals("$30.000"));
    }

    @Test
    void cambiarMontoEnLaConfirmacion() {
        decir("Simular crédito de 2 millones a 12 meses");
        ChatResponse r = decir("Cambiar monto");
        assertThat(r.estado()).isEqualTo(EstadoConversacion.SIMULACION);

        decir("5 millones");
        r = decir("12 meses");
        assertThat(r.resumen().lineas()).anyMatch(l -> l.valor().equals("$5.000.000"));
    }

    @Test
    void cancelarVuelveAlInicio() {
        decir("Quiero una tarjeta de crédito");
        ChatResponse r = decir("Cancelar");
        assertThat(r.estado()).isEqualTo(EstadoConversacion.INICIO);
        assertThat(r.respuesta()).contains("cancelé");
    }

    @Test
    void respuestaIncomprensibleRepiteLaPregunta() {
        decir("Quiero una tarjeta de crédito");
        ChatResponse r = decir("asdfgh");
        assertThat(r.estado()).isEqualTo(EstadoConversacion.SIMULACION);
        assertThat(r.respuesta()).startsWith("No entendí tu respuesta").contains("cupo");
    }

    // ------------------------------------------------------------------ datos personales y contrato

    private UsuarioAutenticado clienteReal() {
        Usuario u = ClientesDePrueba.crearUsuario(usuarios, "Ana Pérez");
        return new UsuarioAutenticado(u.getId(), u.getRut(), u.getNombre());
    }

    private ChatResponse decir(String mensaje, UsuarioAutenticado usuario) {
        return chat.responder(new ChatRequest(sesion, mensaje), usuario);
    }

    @Test
    void ventaCompletaHastaLaFirma() {
        UsuarioAutenticado ana = clienteReal();
        decir("Simular crédito de 2 millones a 24 meses", ana);
        decir("Sí, continuar", ana);

        // Sin haber enviado el formulario, se vuelve a pedir
        ChatResponse r = decir("Ya completé mis datos", ana);
        assertThat(r.estado()).isEqualTo(EstadoConversacion.DATOS_PERSONALES);
        assertThat(r.accion()).isEqualTo("FORMULARIO_DATOS");

        clientes.guardar(ana.id(), ClientesDePrueba.datos(1_500_000));
        r = decir("Ya completé mis datos", ana);
        assertThat(r.estado()).isEqualTo(EstadoConversacion.RESUMEN_CONTRATO);
        assertThat(r.resumen().titulo()).isEqualTo("Contrato: Crédito de Consumo");
        assertThat(r.resumen().lineas())
            .anyMatch(l -> l.etiqueta().equals("Titular") && l.valor().equals("Ana Pérez"))
            .anyMatch(l -> l.etiqueta().equals("Teléfono") && l.valor().equals("+56 9 1234 5678"))
            .anyMatch(l -> l.etiqueta().equals("Cuota mensual"));

        r = decir("Modificar mis datos", ana);
        assertThat(r.estado()).isEqualTo(EstadoConversacion.DATOS_PERSONALES);
        clientes.guardar(ana.id(), ClientesDePrueba.datos(1_600_000));
        decir("Ya completé mis datos", ana);

        r = decir("Sí, firmar", ana);
        assertThat(r.estado()).isEqualTo(EstadoConversacion.FIRMA);
        assertThat(r.accion()).isEqualTo("FIRMA");
        String folio = r.folioContrato();
        assertThat(folio).isNotBlank();

        // Si aún no firma, se le vuelve a pedir
        r = decir("Ya firmé el contrato", ana);
        assertThat(r.estado()).isEqualTo(EstadoConversacion.FIRMA);

        contratos.firmar(folio, ana.id(), new FirmaRequest(ClientesDePrueba.firmaPng(true), true), "127.0.0.1");
        r = decir("Ya firmé el contrato", ana);
        assertThat(r.estado()).isEqualTo(EstadoConversacion.FINALIZADO);
        assertThat(r.accion()).isEqualTo("CONTRATO_FIRMADO");
        assertThat(r.folioContrato()).isEqualTo(folio);
        assertThat(r.respuesta()).startsWith("¡Felicitaciones, Ana!");

        // Después de firmar se puede seguir conversando y contratar otra cosa
        r = decir("Quiero una tarjeta de crédito", ana);
        assertThat(r.estado()).isEqualTo(EstadoConversacion.SIMULACION);
    }

    @Test
    void cancelarAntesDeFirmarAnulaElContrato() {
        UsuarioAutenticado ana = clienteReal();
        decir("Quiero abrir una cuenta vista", ana);
        decir("sí", ana);
        clientes.guardar(ana.id(), ClientesDePrueba.datos(800_000));
        decir("Ya completé mis datos", ana);
        String folio = decir("Sí, firmar", ana).folioContrato();

        ChatResponse r = decir("Cancelar", ana);
        assertThat(r.estado()).isEqualTo(EstadoConversacion.INICIO);
        assertThat(contratos.obtener(folio, ana.id()).estado()).isEqualTo(EstadoContrato.ANULADO);
    }

    @Test
    void datosGuardadosAntesDeEstaVentaDebenConfirmarse() {
        UsuarioAutenticado ana = clienteReal();
        clientes.guardar(ana.id(), ClientesDePrueba.datos(1_500_000));
        decir("Quiero abrir una cuenta vista", ana);
        ChatResponse r = decir("sí", ana);
        assertThat(r.estado()).isEqualTo(EstadoConversacion.DATOS_PERSONALES);

        // Los datos son de antes de que se pidiera el formulario: no se dan por confirmados
        r = decir("listo", ana);
        assertThat(r.estado()).isEqualTo(EstadoConversacion.DATOS_PERSONALES);
    }

    @Test
    void creditoRechazadoSiLaCuotaSuperaLaMitadDelIngreso() {
        UsuarioAutenticado ana = clienteReal();
        decir("Simular crédito de 10 millones a 12 meses", ana);
        decir("Sí, continuar", ana);
        clientes.guardar(ana.id(), ClientesDePrueba.datos(600_000));

        ChatResponse r = decir("Ya completé mis datos", ana);
        assertThat(r.estado()).isEqualTo(EstadoConversacion.CONFIRMACION);
        assertThat(r.respuesta()).contains("supera el 50% de tu ingreso");

        // Con un plazo más largo y menor monto la cuota sí cabe
        r = decir("2 millones", ana);
        assertThat(r.estado()).isEqualTo(EstadoConversacion.CONFIRMACION);
        r = decir("Sí, continuar", ana);
        assertThat(r.estado()).isEqualTo(EstadoConversacion.DATOS_PERSONALES);
        clientes.guardar(ana.id(), ClientesDePrueba.datos(600_000));
        r = decir("Ya completé mis datos", ana);
        assertThat(r.estado()).isEqualTo(EstadoConversacion.RESUMEN_CONTRATO);
    }
}
