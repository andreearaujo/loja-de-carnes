package br.com.carnes.service;

import java.util.Locale;

import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.jboss.logging.Logger;

import br.com.carnes.Usuario;
import io.quarkus.elytron.security.common.BcryptUtil;
import io.quarkus.runtime.StartupEvent;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import jakarta.transaction.Transactional;

@ApplicationScoped
public class AdminBootstrap {

    private static final Logger LOG = Logger.getLogger(AdminBootstrap.class);

    @ConfigProperty(name = "ecommerce.admin.email", defaultValue = "disabled")
    String adminEmail;

    @ConfigProperty(name = "ecommerce.admin.password", defaultValue = "disabled")
    String adminPassword;

    @Transactional
    void criarAdministradorConfigurado(@Observes StartupEvent event) {
        LOG.info("Aplicacao Loja de Carnes iniciada.");
        if (adminEmail.isBlank() || adminPassword.isBlank()
                || "disabled".equalsIgnoreCase(adminEmail)
                || "disabled".equalsIgnoreCase(adminPassword)) {
            return;
        }
        if (adminPassword.length() < 12 || adminPassword.length() > 72) {
            throw new IllegalStateException("ADMIN_PASSWORD deve ter entre 12 e 72 caracteres");
        }

        String email = adminEmail.trim().toLowerCase(Locale.ROOT);
        Usuario usuario = Usuario.find("email", email).firstResult();
        if (usuario == null) {
            usuario = new Usuario();
            usuario.email = email;
            usuario.nome = "Administrador";
            usuario.senhaHash = BcryptUtil.bcryptHash(adminPassword);
            usuario.perfil = "admin";
            usuario.persist();
            LOG.info("Administrador inicial criado pela configuração do ambiente.");
        } else if (!"admin".equals(usuario.perfil)) {
            throw new IllegalStateException("ADMIN_EMAIL já pertence a uma conta que não é administradora");
        }
    }
}
