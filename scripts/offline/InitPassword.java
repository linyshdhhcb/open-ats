import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.UUID;
import org.springframework.security.crypto.argon2.Argon2PasswordEncoder;

/** Read a single password from a private pipe. Never place it on a command line or in a file. */
public final class InitPassword {
    public static void main(String[] args) throws Exception {
        var input = new BufferedReader(new InputStreamReader(System.in, StandardCharsets.UTF_8));
        String password = input.readLine();
        if (password == null || input.readLine() != null || password.length() < 12)
            throw new IllegalArgumentException("Invalid initial password");
        String uid = UUID.randomUUID().toString().replace("-", "");
        String salted = password + "_" + uid.toUpperCase(Locale.ROOT) + "_" + uid;
        System.out.print(uid + " " + Argon2PasswordEncoder.defaultsForSpringSecurity_v5_8().encode(salted));
    }
}
