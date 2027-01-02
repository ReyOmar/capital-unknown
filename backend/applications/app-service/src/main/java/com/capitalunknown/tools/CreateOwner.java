package com.capitalunknown.tools;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.nio.charset.StandardCharsets;
import java.sql.DriverManager;
import java.util.Arrays;
import java.util.Locale;
import java.util.UUID;

public final class CreateOwner {
    private CreateOwner() {}

    public static void main(String[] args) throws Exception {
        var console = System.console();
        if (console == null) {
            throw new IllegalStateException("Usa una terminal interactiva.");
        }
        String name = console.readLine("Nombre: ").strip();
        String email = console.readLine("Correo: ").strip().toLowerCase(Locale.ROOT);
        if (name.isBlank() || name.length() > 150 || email.length() > 254 || !email.matches("[^@\\s]+@[^@\\s]+")) {
            throw new IllegalArgumentException("Revisa el nombre y el correo.");
        }
        char[] secret = console.readPassword("Contraseña (mínimo 15 caracteres, máximo 72 bytes): ");
        try {
            if (secret.length < 15 || StandardCharsets.UTF_8.encode(java.nio.CharBuffer.wrap(secret)).remaining() > 72) {
                throw new IllegalArgumentException("Longitud de contraseña inválida.");
            }
            var hash = new BCryptPasswordEncoder(12).encode(java.nio.CharBuffer.wrap(secret));
            var url = "jdbc:postgresql://127.0.0.1:" + System.getenv("DB_PORT") + "/capital_unknown";
            try (var db = DriverManager.getConnection(url, "cu_migrator", System.getenv("MIGRATION_PASSWORD"));
                 var insert = db.prepareStatement("""
                         INSERT INTO finance.owner(id, display_name, email, password_hash)
                         VALUES (?, ?, ?, ?) ON CONFLICT (email) DO NOTHING
                         """)) {
                insert.setObject(1, UUID.randomUUID());
                insert.setString(2, name);
                insert.setString(3, email);
                insert.setString(4, hash);
                console.printf(insert.executeUpdate() == 1 ? "Perfil creado.%n" : "El perfil ya existe.%n");
            }
        } catch (java.sql.SQLException unavailable) {
            throw new IllegalStateException("No se pudo guardar el perfil. Revisa la conexión y los permisos.");
        } finally {
            Arrays.fill(secret, ' ');
        }
    }
}
