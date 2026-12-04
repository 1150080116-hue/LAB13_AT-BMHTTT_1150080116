package week_04;

import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.security.KeyPair;
import java.util.Arrays;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

public class LabChecks {
    private static int passed;

    private static void check(boolean condition, String description) {
        if (!condition) throw new AssertionError(description);
        System.out.println("PASS " + (++passed) + ": " + description);
    }

    private static void rejects(Checked action, String description) throws Exception {
        boolean rejected = false;
        try { action.run(); } catch (Exception ex) { rejected = true; }
        check(rejected, description);
    }

    interface Checked { void run() throws Exception; }

    public static void main(String[] args) throws Exception {
        String text = "Xin chào Lab 4! Alice gửi Bob: Tiếng Việt có dấu 🔐\nDòng thứ hai.";
        KeyPair alice = CryptoUtil.generateDhKeyPair();
        KeyPair bob = CryptoUtil.generateDhKeyPair(CryptoUtil.importPublicKey(alice.getPublic().getEncoded()));
        byte[] a = CryptoUtil.sharedSecret(alice.getPrivate(), bob.getPublic());
        byte[] b = CryptoUtil.sharedSecret(bob.getPrivate(), alice.getPublic());
        check(a.length == 256 && Arrays.equals(a, b), "DH 2048-bit: both shared secrets match (256 bytes)");
        check(CryptoUtil.fingerprint(a).equals(CryptoUtil.fingerprint(b)), "DH fingerprints match");
        String ak = CryptoUtil.toHex(CryptoUtil.deriveDesKey(a));
        String bk = CryptoUtil.toHex(CryptoUtil.deriveDesKey(b));
        check(ak.length() == 16 && ak.equals(bk), "Derived DES keys match (16 hex characters)");
        String ciphertext = CryptoUtil.encryptDes(text, ak);
        check(CryptoUtil.decryptDes(ciphertext, bk).equals(text), "DES Alice encrypt -> Bob decrypt preserves Unicode and newlines");
        check(!ciphertext.equals(CryptoUtil.encryptDes(text, ak)), "DES uses a fresh IV");
        rejects(() -> CryptoUtil.decryptDes(ciphertext, "BAD"), "Invalid DES key rejected");
        rejects(() -> CryptoUtil.decryptDes("!not-base64!", bk), "Malformed Base64 rejected");
        byte[] aes = CryptoUtil.deriveAesKey(a);
        check(aes.length == 16, "AES session key has 16 bytes");
        String gcm = CryptoUtil.encryptAesGcm(text, aes);
        check(text.equals(CryptoUtil.decryptAesGcm(gcm, aes)), "AES-GCM preserves Unicode and newlines");
        byte[] tampered = CryptoUtil.fromBase64(gcm);
        tampered[tampered.length - 1] ^= 1;
        rejects(() -> CryptoUtil.decryptAesGcm(CryptoUtil.toBase64(tampered), aes), "AES-GCM rejects tampered authentication tag");
        byte[] wrongKey = aes.clone(); wrongKey[0] ^= 1;
        rejects(() -> CryptoUtil.decryptAesGcm(gcm, wrongKey), "AES-GCM rejects wrong key");
        try (ServerSocket listener = new ServerSocket(0)) {
            CompletableFuture<String[]> received = CompletableFuture.supplyAsync(() -> {
                try {
                    String[] out = new String[4];
                    for (int i = 0; i < 2; i++) {
                        try (Socket socket = listener.accept(); SocketProtocol.Channel server = SocketProtocol.server(socket)) {
                            out[i * 2] = server.keyFingerprint();
                            out[i * 2 + 1] = server.receive();
                        }
                    }
                    return out;
                } catch (Exception ex) { throw new RuntimeException(ex); }
            });
            String[] fingerprints = new String[2];
            for (int i = 0; i < 2; i++) {
                try (Socket socket = new Socket("127.0.0.1", listener.getLocalPort()); SocketProtocol.Channel client = SocketProtocol.client(socket)) {
                    fingerprints[i] = client.keyFingerprint();
                    client.send(text);
                    rejects(() -> client.send("x".repeat(16001)), "Socket message limit enforced on connection " + (i+1));
                }
            }
            String[] server = received.get(20, TimeUnit.SECONDS);
            check(server[0].equals(fingerprints[0]) && server[2].equals(fingerprints[1]), "TCP client/server AES fingerprints match");
            check(server[1].equals(text) && server[3].equals(text), "TCP reconnect transfers UTF-8 messages correctly");
            check(!fingerprints[0].equals(fingerprints[1]), "Reconnect negotiates a fresh session key");
        }
        try (ServerSocket available = new ServerSocket(0)) {
            int port = available.getLocalPort();
            available.close();
            ServerWorker worker = new ServerWorker(port, System.out::println);
            worker.start();
            try (Socket socket = new Socket("127.0.0.1", port); SocketProtocol.Channel channel = SocketProtocol.client(socket)) {
                worker.stop();
                socket.setSoTimeout(3000);
                rejects(channel::receive, "Stop server closes its active connection");
            }
            try (ServerSocket rebound = new ServerSocket(port)) {
                check(rebound.isBound(), "Stop server releases listening port");
            }
        }
        if (System.getenv("LAB4_DB_PASSWORD") != null) {
            DbConfig.set("127.0.0.1", 14333, "LAB4_DHSocket", "lab4_user", System.getenv("LAB4_DB_PASSWORD").toCharArray());
            check(DbConfig.test().contains("LAB4_DHSocket"), "Live JDBC connection to SQL Server");
            HistoryDao.insert("Verification", "CHECK_JDBC", "SUCCESS");
            check(HistoryDao.loadLatest(50).getRowCount() > 0, "Live SQL INSERT and SELECT EventHistory");
        }
        System.out.println("RESULT: " + passed + " checks passed.");
    }
}
