package cl.tain.chatbot.contrato;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface ContratoRepository extends JpaRepository<Contrato, Long> {

    Optional<Contrato> findByFolio(String folio);

    Optional<Contrato> findByHashSha256(String hashSha256);
}
