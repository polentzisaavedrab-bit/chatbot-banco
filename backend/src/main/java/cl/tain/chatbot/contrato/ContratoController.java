package cl.tain.chatbot.contrato;

import java.io.IOException;

import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import cl.tain.chatbot.auth.UsuarioAutenticado;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/contratos")
public class ContratoController {

    private final ContratoService service;
    private final FirmaDigitalService firmaDigital;

    public ContratoController(ContratoService service, FirmaDigitalService firmaDigital) {
        this.service = service;
        this.firmaDigital = firmaDigital;
    }

    @GetMapping("/{folio}")
    public ContratoDto obtener(@PathVariable String folio, @AuthenticationPrincipal UsuarioAutenticado usuario) {
        return service.obtener(folio, usuario.id());
    }

    /** PDF del contrato: borrador (con marca de agua) o firmado. */
    @GetMapping(value = "/{folio}/pdf", produces = MediaType.APPLICATION_PDF_VALUE)
    public ResponseEntity<byte[]> pdf(@PathVariable String folio, @AuthenticationPrincipal UsuarioAutenticado usuario) {
        byte[] documento = service.pdf(folio, usuario.id());
        return ResponseEntity.ok()
            .header(HttpHeaders.CONTENT_DISPOSITION,
                ContentDisposition.inline().filename("contrato-" + folio + ".pdf").build().toString())
            .header(HttpHeaders.CACHE_CONTROL, "no-store")
            .contentType(MediaType.APPLICATION_PDF)
            .body(documento);
    }

    @PostMapping("/{folio}/firma")
    public ContratoDto firmar(@PathVariable String folio, @AuthenticationPrincipal UsuarioAutenticado usuario,
                              @Valid @RequestBody FirmaRequest request, HttpServletRequest http) {
        return service.firmar(folio, usuario.id(), request, http.getRemoteAddr());
    }

    /** Público: cualquiera puede comprobar si un PDF es un contrato auténtico y sin modificaciones. */
    @PostMapping(value = "/verificar", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public VerificacionDto verificar(@RequestParam("archivo") MultipartFile archivo) throws IOException {
        if (archivo.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Selecciona el PDF del contrato.");
        }
        return service.verificar(archivo.getBytes());
    }

    /** Público: clave del banco para verificar firmas de forma independiente (por ejemplo, con OpenSSL). */
    @GetMapping(value = "/clave-publica", produces = MediaType.TEXT_PLAIN_VALUE)
    public String clavePublica() {
        return firmaDigital.clavePublicaPem();
    }
}
