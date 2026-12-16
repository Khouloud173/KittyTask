
import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Deque;
import java.util.function.Consumer;

public class SignInput {

    private volatile boolean enCours = false;
    private Process processus;

    public SignInput() {
        Runtime.getRuntime().addShutdownHook(new Thread(this::stop));
    }

    public boolean isRunning() {
        return enCours;
    }

    private static File trouverScript() {

        String[] candidats = {
            "sign_helper.py",
            "src/sign_helper.py",
            "src/main/java/sign_helper.py"
        };

        for (String c : candidats) {
            File f = new File(c);
            if (f.isFile()) return f.getAbsoluteFile();
        }

        return null;
    }

    private static Process lancer(File script) throws IOException {

        String os = System.getProperty("os.name", "").toLowerCase();
        String[][] interpretes = os.contains("win")
                ? new String[][]{{"py", "-3"}, {"python"}}
                : new String[][]{{"python3.12"}, {"python3"}, {"python"}};

        IOException derniere = null;

        for (String[] interprete : interpretes) {

            String[] cmd = Arrays.copyOf(
                interprete, interprete.length + 2
            );

            cmd[interprete.length] = "-u";
            cmd[interprete.length + 1] = script.getAbsolutePath();

            try {

                ProcessBuilder pb = new ProcessBuilder(cmd);

                pb.directory(script.getParentFile());
                pb.redirectErrorStream(true);

                return pb.start();

            } catch (IOException ex) {
                derniere = ex;
            }
        }

        throw new IOException(
            "Python was not found. Install Python 3 and the required libraries: "
            + "py -3 -m pip install mediapipe opencv-python numpy onnxruntime"
            + (derniere != null
                ? " [" + derniere.getMessage() + "]"
                : "")
        );
    }

    public void start(
            Consumer<String> surSigne,
            Consumer<String> surMessage,
            Consumer<String> surErreur,
            Runnable surArret) {

        demarrer(
            surSigne,
            surMessage,
            surErreur,
            surArret
        );
    }

    public void startTextInput(
            Consumer<String> surLettre,
            Consumer<String> surMessage,
            Consumer<String> surErreur,
            Runnable surArret) {

        demarrer(
            surLettre,
            surMessage,
            surErreur,
            surArret
        );
    }

    private synchronized void demarrer(
            Consumer<String> surResultat,
            Consumer<String> surMessage,
            Consumer<String> surErreur,
            Runnable surArret) {

        if (enCours) return;

        File script = trouverScript();

        if (script == null) {

            surErreur.accept(
                "sign_helper.py not found. "
                + "Put it in the project root next to pom.xml."
            );

            surArret.run();
            return;
        }

        enCours = true;

        Thread fil = new Thread(() -> {

            boolean erreurSignalee = false;

            Deque<String> dernieresLignes = new ArrayDeque<>();

            int code = 0;

            try {

                Process p = lancer(script);
                processus = p;

                try (BufferedReader r = new BufferedReader(
                    new InputStreamReader(
                        p.getInputStream(),
                        StandardCharsets.UTF_8
                    ))) {

                    String ligne;

                    while (enCours && (ligne = r.readLine()) != null) {

                        if (ligne.startsWith("SIGN ")) {

                            surResultat.accept(
                                ligne.substring(5).trim()
                            );

                        } else if (ligne.startsWith("LETTER ")) {

                            surResultat.accept(
                                ligne.substring(7).trim()
                            );

                        } else if (ligne.startsWith("STATUS ")) {

                            surMessage.accept(
                                ligne.substring(7).trim()
                            );

                        } else if (ligne.startsWith("ERROR ")) {

                            erreurSignalee = true;

                            surErreur.accept(
                                ligne.substring(6).trim()
                            );

                        } else if (!ligne.trim().isEmpty()) {

                            dernieresLignes.addLast(ligne.trim());

                            if (dernieresLignes.size() > 4) {
                                dernieresLignes.removeFirst();
                            }
                        }
                    }
                }

                if (enCours) {

                    code = p.waitFor();

                    if (code != 0 && !erreurSignalee) {

                        surErreur.accept(
                            "The sign helper stopped (code "
                            + code + "). "
                            + String.join(" | ", dernieresLignes)
                        );
                    }
                }

            } catch (IOException ex) {

                surErreur.accept(ex.getMessage());

            } catch (InterruptedException ex) {

                Thread.currentThread().interrupt();

            } finally {

                enCours = false;
                processus = null;
                stop();
                surArret.run();
            }

        }, "sign-input");

        fil.setDaemon(true);
        fil.start();
    }

    public synchronized void stop() {

        enCours = false;

        if (processus != null) {

            processus.destroy();
            processus = null;
        }
    }
}
