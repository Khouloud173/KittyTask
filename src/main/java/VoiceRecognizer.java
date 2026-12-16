import java.io.File;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.DataLine;
import javax.sound.sampled.LineUnavailableException;
import javax.sound.sampled.TargetDataLine;

import org.vosk.LibVosk;
import org.vosk.LogLevel;
import org.vosk.Model;
import org.vosk.Recognizer;

/**
 * Reconnaissance vocale hors ligne (Vosk).
 * Les callbacks sont appelés depuis un thread de fond : l'appelant doit
 * repasser par SwingUtilities.invokeLater pour toucher à l'interface.
 */
public class VoiceRecognizer {
    private static final float SAMPLE_RATE = 16000f;

    private final File dossierModele;
    private Model modele;
    private volatile boolean enCours = false;
    private volatile boolean muet = false;   // vrai pendant que l'appli parle (talkback)
    private Thread fil;

    public VoiceRecognizer(File dossierModele) {
        this.dossierModele = dossierModele;
    }

    public boolean isListening() {
        return enCours;
    }

    /** Quand muet, le son du micro est ignoré (évite que l'appli s'entende elle-même). */
    public void setMuet(boolean m) {
        muet = m;
    }

    /** Cherche le dossier du modèle : ./model, ./src/model ou ./vosk-model-*. */
    public static File trouverModele() {
        String[] candidats = {"model", "src/model", "models/fr"};
        for (String c : candidats) {
            File f = new File(c);
            if (f.isDirectory()) return f;
        }
        File[] enfants = new File(".").listFiles(
                (d, nom) -> nom.startsWith("vosk-model") && new File(d, nom).isDirectory());
        return (enfants != null && enfants.length > 0) ? enfants[0] : new File("model");
    }

    public synchronized void start(Consumer<String> partiel, Consumer<String> finalTexte,
                                   Consumer<String> erreur, Runnable surArret) {
        if (enCours) return;
        enCours = true;
        fil = new Thread(() -> {
            try {
                chargerModele();
                AudioFormat format = new AudioFormat(SAMPLE_RATE, 16, 1, true, false);
                DataLine.Info info = new DataLine.Info(TargetDataLine.class, format);
                if (!AudioSystem.isLineSupported(info)) {
                    throw new LineUnavailableException("Aucun microphone compatible trouvé.");
                }
                try (TargetDataLine ligne = (TargetDataLine) AudioSystem.getLine(info);
                     Recognizer rec = new Recognizer(modele, SAMPLE_RATE)) {
                    ligne.open(format);
                    ligne.start();
                    byte[] tampon = new byte[4096];
                    while (enCours) {
                        int n = ligne.read(tampon, 0, tampon.length);
                        if (n <= 0 || muet) continue;
                        if (rec.acceptWaveForm(tampon, n)) {
                            String t = extraire(rec.getResult(), "text");
                            if (!t.isEmpty()) finalTexte.accept(t);
                        } else {
                            partiel.accept(extraire(rec.getPartialResult(), "partial"));
                        }
                    }
                    ligne.stop();
                    ligne.close();
                    String reste = extraire(rec.getFinalResult(), "text");
                    if (!reste.isEmpty()) finalTexte.accept(reste);
                }
            } catch (Exception | UnsatisfiedLinkError ex) {
                erreur.accept("Reconnaissance vocale impossible : " + ex.getMessage());
            } finally {
                enCours = false;
                surArret.run();
            }
        }, "vosk-ecoute");
        fil.setDaemon(true);
        fil.start();
    }

    public void stop() {
        enCours = false;
    }

    private synchronized void chargerModele() throws Exception {
        if (modele != null) return;
        if (!dossierModele.isDirectory()) {
            throw new IllegalStateException("Modèle Vosk introuvable : "
                    + dossierModele.getAbsolutePath()
                    + " (download a compatible Vosk model and place it in the project root, "
                    + "in a folder named `model` or starting with `vosk-model-`).");
        }
        LibVosk.setLogLevel(LogLevel.WARNINGS);
        modele = new Model(dossierModele.getPath());
    }

    /** Extrait un champ texte d'un JSON simple de Vosk, sans bibliothèque JSON. */
    private static String extraire(String json, String cle) {
        Matcher m = Pattern.compile("\"" + cle + "\"\\s*:\\s*\"((?:[^\"\\\\]|\\\\.)*)\"").matcher(json);
        return m.find() ? m.group(1).trim() : "";
    }
}
