import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;

/**
 * Talkback: the app speaks its answers aloud (no extra library needed).
 *  - Windows : built-in speech engine (System.Speech) driven through one long-lived PowerShell process
 *  - macOS   : the "say" command
 *  - Linux   : the "espeak" command (if installed)
 *
 * surParole is called with true when speech starts and false when everything has been said,
 * so the microphone can be muted while the app talks (otherwise it would hear itself).
 */
public class Talkback {
    private final Consumer<Boolean> surParole;
    private final AtomicInteger enAttente = new AtomicInteger();
    private volatile boolean actif = true;

    private final String os = System.getProperty("os.name", "").toLowerCase();
    private final boolean windows = os.contains("win");
    private final boolean mac = os.contains("mac");

    private Process processus;                       // Windows only
    private BufferedWriter entree;                   // Windows only
    private final ExecutorService file = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "talkback");
        t.setDaemon(true);
        return t;
    });

    public Talkback(Consumer<Boolean> surParole) {
        this.surParole = surParole;
        Runtime.getRuntime().addShutdownHook(new Thread(this::fermer));
    }

    public boolean isActif() { return actif; }

    /** Vrai pendant que l'appli parle (sert à ne pas empiler les lectures au survol). */
    public boolean estOccupe() { return enAttente.get() > 0; }

    /** Turns talkback on or off. Switching it off does not cut what is already being said (use arreter()). */
    public void setActif(boolean a) { actif = a; }

    /** Says the text (queued after anything already being said). */
    public synchronized void dire(String texte) {
        if (!actif || texte == null) return;
        String propre = texte.replaceAll("[\\r\\n]+", " ").trim();
        if (propre.isEmpty()) return;
        try {
            if (windows) direWindows(propre);
            else direAutre(propre);
        } catch (IOException ex) {
            System.err.println("Talkback unavailable: " + ex.getMessage());
            actif = false;
        }
    }

    /** Stops speaking immediately and clears the queue. */
    public synchronized void arreter() {
        fermer();
        enAttente.set(0);
        surParole.accept(false);
    }

    // ---------------- Windows ----------------

    private void direWindows(String texte) throws IOException {
        if (processus == null || !processus.isAlive()) demarrerWindows();
        enAttente.incrementAndGet();
        surParole.accept(true);
        entree.write(texte);
        entree.newLine();
        entree.flush();
    }

    private void demarrerWindows() throws IOException {
        String script = "Add-Type -AssemblyName System.Speech;"
                + "$s = New-Object System.Speech.Synthesis.SpeechSynthesizer;"
                + "$s.Volume = 100; $s.Rate = 0; $s.SetOutputToDefaultAudioDevice();"
                + "[Console]::InputEncoding = New-Object System.Text.UTF8Encoding($false);"
                + "while (($l = [Console]::In.ReadLine()) -ne $null) {"
                + " $s.Speak($l); [Console]::Out.WriteLine('DONE'); [Console]::Out.Flush() }";
        ProcessBuilder pb = new ProcessBuilder("powershell.exe", "-NoProfile", "-NonInteractive", "-Command", script);
        pb.redirectErrorStream(true);
        Process p = pb.start();
        processus = p;
        entree = new BufferedWriter(new OutputStreamWriter(p.getOutputStream(), StandardCharsets.UTF_8));

        Thread lecteur = new Thread(() -> {
            try (BufferedReader r = new BufferedReader(new InputStreamReader(p.getInputStream(), StandardCharsets.UTF_8))) {
                String ligne;
                while ((ligne = r.readLine()) != null) {
                    if (ligne.trim().equals("DONE")) finDeParole();
                }
            } catch (IOException ignoree) {
                // process closed
            } finally {
                if (processus == p) {
                    enAttente.set(0);
                    surParole.accept(false);
                }
            }
        }, "talkback-reader");
        lecteur.setDaemon(true);
        lecteur.start();
    }

    // ---------------- macOS / Linux ----------------

    private void direAutre(String texte) {
        enAttente.incrementAndGet();
        surParole.accept(true);
        file.submit(() -> {
            try {
                new ProcessBuilder(mac ? "say" : "espeak", texte).start().waitFor();
            } catch (IOException | InterruptedException ex) {
                System.err.println("Talkback unavailable: " + ex.getMessage());
            } finally {
                finDeParole();
            }
        });
    }

    // ---------------- common ----------------

    /** One sentence finished. When the queue is empty, wait a moment (room echo) then un-mute the mic. */
    private void finDeParole() {
        if (enAttente.decrementAndGet() > 0) return;
        enAttente.set(0);
        try {
            Thread.sleep(350);
        } catch (InterruptedException ignoree) {
            Thread.currentThread().interrupt();
        }
        if (enAttente.get() == 0) surParole.accept(false);
    }

    private synchronized void fermer() {
        if (processus != null) {
            processus.destroy();
            processus = null;
        }
        entree = null;
    }
}