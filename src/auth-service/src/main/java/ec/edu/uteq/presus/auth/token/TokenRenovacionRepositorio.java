package ec.edu.uteq.presus.auth.token;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;

public interface TokenRenovacionRepositorio extends JpaRepository<TokenRenovacion, Long> {

    Optional<TokenRenovacion> findByHash(String hash);

    @Modifying
    @Query("update TokenRenovacion t set t.anulado = true where t.usuarioId = :usuarioId")
    int anularTodosDelUsuario(Long usuarioId);
}
