package cl.tain.chatbot.chat;

import static cl.tain.chatbot.chat.EstadoConversacion.AUTENTICACION;
import static cl.tain.chatbot.chat.EstadoConversacion.CONFIRMACION;
import static cl.tain.chatbot.chat.EstadoConversacion.DATOS_PERSONALES;
import static cl.tain.chatbot.chat.EstadoConversacion.FINALIZADO;
import static cl.tain.chatbot.chat.EstadoConversacion.FIRMA;
import static cl.tain.chatbot.chat.EstadoConversacion.INICIO;
import static cl.tain.chatbot.chat.EstadoConversacion.RESUMEN_CONTRATO;
import static cl.tain.chatbot.chat.EstadoConversacion.SELECCION_PRODUCTO;
import static cl.tain.chatbot.chat.EstadoConversacion.SIMULACION;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import cl.tain.chatbot.auth.UsuarioAutenticado;
import cl.tain.chatbot.cliente.ClienteService;
import cl.tain.chatbot.cliente.DatosPersonalesDto;
import cl.tain.chatbot.common.Formato;
import cl.tain.chatbot.common.Rut;
import cl.tain.chatbot.contrato.ContratoService;
import cl.tain.chatbot.nlp.AnalisisMensaje;
import cl.tain.chatbot.nlp.Entidades;
import cl.tain.chatbot.nlp.Intencion;
import cl.tain.chatbot.producto.InversionDto;
import cl.tain.chatbot.producto.Producto;
import cl.tain.chatbot.producto.ProductoDto;
import cl.tain.chatbot.producto.ProductoService;
import cl.tain.chatbot.producto.SimulacionDto;
import cl.tain.chatbot.producto.TipoProducto;

/**
 * Máquina de estados del proceso de venta.
 * Cada método recibe la conversación y el mensaje analizado, cambia el estado si corresponde
 * y devuelve la respuesta del paso siguiente.
 */
@Component
public class FlujoVenta {

    static final String ACCION_LOGIN = "LOGIN";
    static final String ACCION_FORMULARIO_DATOS = "FORMULARIO_DATOS";
    static final String ACCION_FIRMA = "FIRMA";
    static final String ACCION_CONTRATO_FIRMADO = "CONTRATO_FIRMADO";
    private static final String CANCELAR = "Cancelar";
    /** La cuota de un crédito no puede superar este porcentaje del ingreso mensual. */
    static final int CARGA_MAXIMA_PORCENTAJE = 50;

    private final ProductoService productoService;
    private final ClienteService clienteService;
    private final ContratoService contratoService;

    public FlujoVenta(ProductoService productoService, ClienteService clienteService,
                      ContratoService contratoService) {
        this.productoService = productoService;
        this.clienteService = clienteService;
        this.contratoService = contratoService;
    }

    // ------------------------------------------------------------------ inicio de la venta

    /** El cliente quiere contratar o simular pero no dijo qué producto. */
    public ChatResponse pedirProducto(Conversacion c, boolean soloSimulables) {
        c.reiniciarVenta();
        c.setEstado(SELECCION_PRODUCTO);
        return pasoSeleccion(soloSimulables);
    }

    /** Comienza la venta de un producto, aprovechando montos o plazos que ya venían en el mensaje. */
    public ChatResponse iniciar(Conversacion c, Producto p, AnalisisMensaje a) {
        c.reiniciarVenta();
        c.setCodigoProducto(p.getCodigo());
        String error = aplicarDatos(c, p, a.entidades());
        String prefijo = error != null ? error : "¡Excelente elección! Te ayudo con tu " + p.getNombre() + ".";
        return siguientePaso(c, p, prefijo);
    }

    // ------------------------------------------------------------------ pasos de la venta

    /**
     * Procesa un mensaje cuando hay una venta en curso.
     * Devuelve vacío si el mensaje no responde a lo que se preguntó (por ejemplo, es una pregunta frecuente).
     */
    public Optional<ChatResponse> continuar(Conversacion c, AnalisisMensaje a, UsuarioAutenticado usuario) {
        if (a.tiene(Intencion.CANCELAR)) {
            return Optional.of(cancelar(c));
        }
        return switch (c.getEstado()) {
            case SELECCION_PRODUCTO -> enSeleccion(c, a);
            case SIMULACION -> enSimulacion(c, a);
            case CONFIRMACION -> enConfirmacion(c, a, usuario);
            case AUTENTICACION -> enAutenticacion(c, a, usuario);
            case DATOS_PERSONALES -> enDatos(c, a);
            case RESUMEN_CONTRATO -> enResumenContrato(c, a);
            case FIRMA -> enFirma(c, a);
            default -> Optional.empty();
        };
    }

    /** Si el cliente ya tiene un token válido se avanza a los datos personales; si no, se le pide iniciar sesión. */
    private Optional<ChatResponse> enAutenticacion(Conversacion c, AnalisisMensaje a, UsuarioAutenticado usuario) {
        if (usuario != null) {
            return Optional.of(identificado(c, usuario));
        }
        return a.esPregunta() ? Optional.empty() : Optional.of(pasoLogin());
    }

    private ChatResponse identificado(Conversacion c, UsuarioAutenticado usuario) {
        c.setUsuarioId(usuario.id());
        ChatResponse datos = pedirDatos(c);
        return datos.toBuilder()
            .respuesta("Gracias, " + usuario.primerNombre() + ". Tu identidad está verificada. " + datos.respuesta())
            .build();
    }

    /** El formulario se envía por la API; el frontend luego avisa por el chat que ya lo completó. */
    private Optional<ChatResponse> enDatos(Conversacion c, AnalisisMensaje a) {
        Optional<DatosPersonalesDto> datos = datosRecibidos(c);
        if (datos.isPresent()) {
            return Optional.of(evaluar(c, datos.get()));
        }
        return a.esPregunta() ? Optional.empty() : Optional.of(pasoDatos());
    }

    /**
     * Evaluación simple antes de mostrar el contrato: la cuota de un crédito no puede
     * superar el {@value #CARGA_MAXIMA_PORCENTAJE}% del ingreso mensual del cliente.
     */
    private ChatResponse evaluar(Conversacion c, DatosPersonalesDto datos) {
        Producto p = productoActual(c);
        if (p.getTipo() == TipoProducto.CREDITO) {
            long cuota = productoService.simular(p.getCodigo(), c.getMonto(), c.getPlazoMeses()).cuotaMensual();
            if (cuota * 100 > datos.ingresoMensual() * CARGA_MAXIMA_PORCENTAJE) {
                c.setEstado(CONFIRMACION);
                c.setDatosSolicitadosEn(null);
                return ChatResponse.builder()
                    .respuesta("Revisé tu solicitud: la cuota de " + Formato.pesos(cuota) + " supera el "
                        + CARGA_MAXIMA_PORCENTAJE + "% de tu ingreso mensual, así que no puedo aprobarla así. "
                        + "Prueba con un monto menor o un plazo más largo, por ejemplo \"60 meses\".")
                    .opciones(List.of("Cambiar monto", "60 meses", CANCELAR))
                    .build();
            }
        }
        c.setEstado(RESUMEN_CONTRATO);
        return pasoResumenContrato(c, "¡Gracias! Recibí tus datos.");
    }

    private Optional<ChatResponse> enResumenContrato(Conversacion c, AnalisisMensaje a) {
        if (a.esPregunta()) {
            return Optional.empty();
        }
        if (a.tiene(Intencion.CAMBIAR)) {
            ChatResponse datos = pedirDatos(c);
            return Optional.of(datos.toBuilder().respuesta("Claro, corrige tus datos en el formulario.").build());
        }
        if (a.tiene(Intencion.NEGAR)) {
            return Optional.of(cancelar(c));
        }
        if (a.tiene(Intencion.CONFIRMAR)) {
            Producto p = productoActual(c);
            c.setFolioContrato(contratoService.crearBorrador(c.getUsuarioId(), p, resumen(c, p).lineas()));
            c.setEstado(FIRMA);
            return Optional.of(pasoFirma(c));
        }
        return Optional.empty();
    }

    /** La firma se hace por la API; el frontend luego avisa por el chat que ya firmó. */
    private Optional<ChatResponse> enFirma(Conversacion c, AnalisisMensaje a) {
        if (contratoService.estaFirmado(c.getFolioContrato())) {
            return Optional.of(finalizar(c));
        }
        return a.esPregunta() ? Optional.empty() : Optional.of(pasoFirma(c));
    }

    private ChatResponse finalizar(Conversacion c) {
        c.setEstado(FINALIZADO);
        String nombre = clienteService.obtener(c.getUsuarioId())
            .map(d -> d.nombre().trim().split("\\s+")[0]).orElse("");
        return ChatResponse.builder()
            .respuesta("¡Felicitaciones, " + nombre + "! Tu contrato de " + productoActual(c).getNombre()
                + " quedó firmado. El banco lo selló con su firma digital, así que puedes descargarlo "
                + "y verificar su autenticidad cuando quieras. ¿Te ayudo con algo más?")
            .opciones(List.of("Ver productos", "Hablar con un ejecutivo"))
            .accion(ACCION_CONTRATO_FIRMADO)
            .folioContrato(c.getFolioContrato())
            .build();
    }

    /** Datos enviados por el cliente después de que se le pidió el formulario en esta conversación. */
    private Optional<DatosPersonalesDto> datosRecibidos(Conversacion c) {
        if (c.getUsuarioId() == null || c.getDatosSolicitadosEn() == null) {
            return Optional.empty();
        }
        return clienteService.obtener(c.getUsuarioId())
            .filter(d -> !d.actualizadoEn().isBefore(c.getDatosSolicitadosEn()));
    }

    private Optional<ChatResponse> enSeleccion(Conversacion c, AnalisisMensaje a) {
        if (a.producto() != null) {
            return Optional.of(iniciar(c, a.producto(), a));
        }
        if (a.tiene(Intencion.NEGAR)) {
            return Optional.of(cancelar(c));
        }
        return Optional.empty();
    }

    private Optional<ChatResponse> enSimulacion(Conversacion c, AnalisisMensaje a) {
        Producto p = productoActual(c);
        // Cambió de opinión sobre el producto: "mejor un depósito a plazo"
        if (a.producto() != null && !a.producto().getCodigo().equals(p.getCodigo()) && !a.esPregunta()) {
            return Optional.of(iniciar(c, a.producto(), a));
        }
        if (a.entidades().vacio()) {
            return Optional.empty();
        }
        String error = aplicarDatos(c, p, a.entidades());
        return Optional.of(siguientePaso(c, p, error));
    }

    private Optional<ChatResponse> enConfirmacion(Conversacion c, AnalisisMensaje a, UsuarioAutenticado usuario) {
        Producto p = productoActual(c);
        if (a.esPregunta()) {
            return Optional.empty();
        }
        if (!a.entidades().vacio()) {
            // "mejor 3 millones" -> se actualizan los datos y se vuelve a mostrar el resumen
            String error = aplicarDatos(c, p, a.entidades());
            return Optional.of(siguientePaso(c, p, error != null ? error : "Listo, actualicé los datos."));
        }
        if (a.tiene(Intencion.CAMBIAR)) {
            c.setMonto(null);
            c.setPlazoMeses(null);
            return Optional.of(siguientePaso(c, p, "Muy bien, cambiemos los datos."));
        }
        if (a.tiene(Intencion.NEGAR)) {
            return Optional.of(cancelar(c));
        }
        if (a.tiene(Intencion.CONFIRMAR)) {
            c.setEstado(AUTENTICACION);
            return Optional.of(usuario != null ? identificado(c, usuario) : pasoLogin());
        }
        return Optional.empty();
    }

    /** Respuesta que repite lo que se está esperando del cliente en el paso actual. */
    public ChatResponse pasoActual(Conversacion c) {
        return switch (c.getEstado()) {
            case SELECCION_PRODUCTO -> pasoSeleccion(false);
            case SIMULACION, CONFIRMACION -> siguientePaso(c, productoActual(c), null);
            case AUTENTICACION -> pasoLogin();
            case DATOS_PERSONALES -> pasoDatos();
            case RESUMEN_CONTRATO -> pasoResumenContrato(c, null);
            case FIRMA -> pasoFirma(c);
            default -> ChatResponse.texto("¿En qué más te puedo ayudar?", RespuestaInformativa.OPCIONES_INICIO);
        };
    }

    public ChatResponse cancelar(Conversacion c) {
        if (c.getEstado() == FIRMA && c.getFolioContrato() != null) {
            contratoService.anular(c.getFolioContrato());
        }
        c.reiniciarVenta();
        return ChatResponse.texto("Listo, cancelé la solicitud. ¿Te ayudo con algo más?",
            RespuestaInformativa.OPCIONES_INICIO);
    }

    // ------------------------------------------------------------------ construcción de respuestas

    private ChatResponse pasoSeleccion(boolean soloSimulables) {
        List<Producto> productos = productoService.listar().stream()
            .filter(p -> !soloSimulables || esSimulable(p))
            .toList();
        List<String> opciones = new ArrayList<>(productos.stream()
            .map(p -> (soloSimulables ? "Simular " : "Contratar ") + p.getNombre()).toList());
        opciones.add(CANCELAR);
        return ChatResponse.builder()
            .respuesta(soloSimulables ? "¿Qué producto quieres simular?" : "¿Qué producto te gustaría contratar?")
            .opciones(opciones)
            .productos(productos.stream().map(ProductoDto::from).toList())
            .build();
    }

    /** Pide el próximo dato que falta o, si están todos, muestra el resumen y pide confirmación. */
    private ChatResponse siguientePaso(Conversacion c, Producto p, String prefijo) {
        String inicio = prefijo == null ? "" : prefijo + " ";
        if (necesitaMonto(p) && c.getMonto() == null) {
            c.setEstado(SIMULACION);
            return ChatResponse.texto(inicio + preguntaMonto(p), opcionesMonto(p));
        }
        if (necesitaPlazo(p) && c.getPlazoMeses() == null) {
            c.setEstado(SIMULACION);
            return ChatResponse.texto(inicio + preguntaPlazo(p), opcionesPlazo(p));
        }
        c.setEstado(CONFIRMACION);
        List<String> opciones = new ArrayList<>(List.of("Sí, continuar"));
        if (necesitaMonto(p)) {
            opciones.add("Cambiar monto");
        }
        opciones.add(CANCELAR);
        return ChatResponse.builder()
            .respuesta(inicio + "Este es el resumen de tu solicitud. ¿Deseas continuar con la contratación?")
            .opciones(opciones)
            .resumen(resumen(c, p))
            .build();
    }

    private ChatResponse pasoLogin() {
        return ChatResponse.builder()
            .respuesta("¡Perfecto! Para proteger tu información, necesito que inicies sesión "
                + "antes de continuar con la contratación.")
            .opciones(List.of(CANCELAR))
            .accion(ACCION_LOGIN)
            .build();
    }

    /** Pasa al paso de datos personales y recuerda desde cuándo se esperan. */
    private ChatResponse pedirDatos(Conversacion c) {
        c.setEstado(DATOS_PERSONALES);
        c.setDatosSolicitadosEn(Instant.now());
        return pasoDatos();
    }

    private ChatResponse pasoDatos() {
        return ChatResponse.builder()
            .respuesta("Ahora necesito algunos datos personales para preparar tu contrato. "
                + "Completa el formulario a continuación; tus datos se guardan cifrados.")
            .opciones(List.of(CANCELAR))
            .accion(ACCION_FORMULARIO_DATOS)
            .build();
    }

    /** Contrato para revisión: condiciones del producto y datos del titular. */
    private ChatResponse pasoResumenContrato(Conversacion c, String prefijo) {
        Producto p = productoActual(c);
        DatosPersonalesDto d = clienteService.obtener(c.getUsuarioId()).orElseThrow();
        List<ResumenVenta.Linea> lineas = new ArrayList<>(resumen(c, p).lineas());
        lineas.add(linea("Titular", d.nombre()));
        lineas.add(linea("RUT", Rut.formatear(d.rut())));
        lineas.add(linea("Correo", d.email()));
        lineas.add(linea("Teléfono", d.telefono()));
        lineas.add(linea("Dirección", d.direccionCompleta()));
        String inicio = prefijo == null ? "" : prefijo + " ";
        return ChatResponse.builder()
            .respuesta(inicio + "Revisa el resumen de tu contrato. Si todo está correcto, pasamos a la firma.")
            .opciones(List.of("Sí, firmar", "Modificar mis datos", CANCELAR))
            .resumen(new ResumenVenta("Contrato: " + p.getNombre(), lineas))
            .build();
    }

    private ChatResponse pasoFirma(Conversacion c) {
        return ChatResponse.builder()
            .respuesta("Último paso: revisa tu contrato en PDF y fírmalo dibujando tu firma en el recuadro.")
            .opciones(List.of(CANCELAR))
            .accion(ACCION_FIRMA)
            .folioContrato(c.getFolioContrato())
            .build();
    }

    /**
     * Guarda en la conversación el monto y el plazo del mensaje, validando los rangos del producto.
     * Un número sin unidad ("24") se interpreta como plazo si ya se tiene el monto, y como monto si no.
     *
     * @return mensaje de error para el cliente, o null si todo está bien
     */
    private String aplicarDatos(Conversacion c, Producto p, Entidades e) {
        Long monto = e.monto();
        Integer plazo = e.plazoMeses();
        Long suelto = e.numeroSuelto();
        boolean tieneMonto = c.getMonto() != null || monto != null;
        if (suelto != null) {
            if (necesitaPlazo(p) && tieneMonto && plazo == null && c.getPlazoMeses() == null && suelto <= 600) {
                plazo = suelto.intValue();
            } else if (monto == null) {
                monto = suelto;
            }
        }
        try {
            if (monto != null && necesitaMonto(p)) {
                productoService.validarMonto(p, monto);
                c.setMonto(monto);
            }
            if (plazo != null && necesitaPlazo(p)) {
                productoService.validarPlazo(p, plazo);
                c.setPlazoMeses(plazo);
            }
            return null;
        } catch (ResponseStatusException ex) {
            return ex.getReason();
        }
    }

    private ResumenVenta resumen(Conversacion c, Producto p) {
        List<ResumenVenta.Linea> lineas = new ArrayList<>();
        switch (p.getTipo()) {
            case CREDITO -> {
                SimulacionDto s = productoService.simular(p.getCodigo(), c.getMonto(), c.getPlazoMeses());
                lineas.add(linea("Monto solicitado", Formato.pesos(s.monto())));
                lineas.add(linea("Plazo", s.plazoMeses() + " meses"));
                lineas.add(linea("Tasa de interés", Formato.porcentaje(s.tasaAnual()) + " anual (" + Formato.porcentaje(s.tasaMensual()) + " mensual)"));
                lineas.add(linea("Cuota mensual", Formato.pesos(s.cuotaMensual())));
                lineas.add(linea("Total a pagar", Formato.pesos(s.totalAPagar())));
                lineas.add(linea("Intereses", Formato.pesos(s.interesesTotales())));
            }
            case INVERSION -> {
                InversionDto s = productoService.simularInversion(p.getCodigo(), c.getMonto(), c.getPlazoMeses());
                lineas.add(linea("Monto a invertir", Formato.pesos(s.monto())));
                lineas.add(linea("Plazo", s.plazoMeses() + " meses"));
                lineas.add(linea("Rentabilidad", Formato.porcentaje(s.tasaAnual()) + " anual"));
                lineas.add(linea("Ganancia estimada", Formato.pesos(s.ganancia())));
                lineas.add(linea("Total al vencimiento", Formato.pesos(s.totalAlVencimiento())));
            }
            case TARJETA -> {
                lineas.add(linea("Cupo solicitado", Formato.pesos(c.getMonto())));
                lineas.add(linea("Tasa de interés", Formato.porcentaje(p.getTasaAnual()) + " anual"));
                lineas.add(linea("Mantención", Formato.pesos(p.getCostoMantencion()) + " al mes"));
            }
            case CUENTA -> {
                lineas.add(linea("Mantención", "Sin costo"));
                lineas.add(linea("Tarjeta de débito", "Incluida"));
            }
        }
        return new ResumenVenta(p.getNombre(), lineas);
    }

    // ------------------------------------------------------------------ textos por tipo de producto

    private static String preguntaMonto(Producto p) {
        String rango = Formato.pesos(p.getMontoMinimo()) + " y " + Formato.pesos(p.getMontoMaximo());
        return switch (p.getTipo()) {
            case TARJETA -> "¿Qué cupo te gustaría tener? Puede ser entre " + rango + ".";
            case INVERSION -> "¿Cuánto quieres invertir? Puede ser entre " + rango + ".";
            default -> "¿Cuánto dinero necesitas? Puedes pedir entre " + rango + ".";
        };
    }

    private static List<String> opcionesMonto(Producto p) {
        return switch (p.getTipo()) {
            case TARJETA -> List.of("$500.000", "$1.000.000", "$2.000.000", CANCELAR);
            case INVERSION -> List.of("$500.000", "$1.000.000", "$5.000.000", CANCELAR);
            default -> List.of("$1.000.000", "$3.000.000", "$5.000.000", CANCELAR);
        };
    }

    private static String preguntaPlazo(Producto p) {
        String rango = p.getPlazoMinimoMeses() + " y " + p.getPlazoMaximoMeses() + " meses";
        return p.getTipo() == TipoProducto.INVERSION
            ? "¿A qué plazo quieres invertir? Puede ser entre " + rango + "."
            : "¿En cuántos meses quieres pagarlo? Puede ser entre " + rango + ".";
    }

    private static List<String> opcionesPlazo(Producto p) {
        return p.getTipo() == TipoProducto.INVERSION
            ? List.of("3 meses", "6 meses", "12 meses", CANCELAR)
            : List.of("12 meses", "24 meses", "36 meses", CANCELAR);
    }

    private static boolean necesitaMonto(Producto p) {
        return p.getTipo() != TipoProducto.CUENTA;
    }

    private static boolean necesitaPlazo(Producto p) {
        return esSimulable(p);
    }

    private static boolean esSimulable(Producto p) {
        return p.getTipo() == TipoProducto.CREDITO || p.getTipo() == TipoProducto.INVERSION;
    }

    private Producto productoActual(Conversacion c) {
        return productoService.obtener(c.getCodigoProducto());
    }

    private static ResumenVenta.Linea linea(String etiqueta, String valor) {
        return new ResumenVenta.Linea(etiqueta, valor);
    }
}
