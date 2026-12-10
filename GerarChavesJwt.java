import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.util.Base64;

public class GerarChavesJwt {
    public static void main(String[] args) throws Exception {
        Path diretorio = Path.of(args.length == 0 ? ".local/jwt" : args[0]);
        Path privada = diretorio.resolve("privateKey.pem");
        Path publica = diretorio.resolve("publicKey.pem");
        if (Files.exists(privada) || Files.exists(publica)) {
            throw new IllegalStateException("Uma das chaves já existe; mova-as antes de gerar um novo par.");
        }

        KeyPairGenerator gerador = KeyPairGenerator.getInstance("RSA");
        gerador.initialize(3072);
        KeyPair par = gerador.generateKeyPair();
        Files.createDirectories(diretorio);
        Files.writeString(privada, pem("PRIVATE KEY", par.getPrivate().getEncoded()));
        Files.writeString(publica, pem("PUBLIC KEY", par.getPublic().getEncoded()));
        System.out.println("Chaves RSA 3072 geradas em " + diretorio.toAbsolutePath());
        System.out.println("Mantenha privateKey.pem fora do controle de versão e restrinja seu acesso.");
    }

    private static String pem(String tipo, byte[] chave) {
        return "-----BEGIN " + tipo + "-----\n"
                + Base64.getMimeEncoder(64, new byte[] { '\n' }).encodeToString(chave)
                + "\n-----END " + tipo + "-----\n";
    }
}
