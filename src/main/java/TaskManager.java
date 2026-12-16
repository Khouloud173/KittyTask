import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Gère la liste des tâches en mémoire (CRUD sur une ArrayList)
 * et sa sauvegarde dans un fichier texte.
 */
public class TaskManager {
    private final ArrayList<Task> taches = new ArrayList<>();

    // ---------- CRUD ----------
    public void ajouter(Task tache) {
        taches.add(tache);
    }

    public void modifier(int index, Task tache) {
        taches.set(index, tache);
    }

    public void supprimer(int index) {
        taches.remove(index);
    }

    public void marquerTermine(int index) {
        taches.get(index).setStatut(Task.TERMINE);
    }

    public Task get(int index) {
        return taches.get(index);
    }

    public int taille() {
        return taches.size();
    }

    public List<Task> getTaches() {
        return Collections.unmodifiableList(taches);
    }

    // ---------- Sauvegarde (une tâche par ligne, champs séparés par une tabulation) ----------
    public void sauvegarder(File fichier) throws IOException {
        List<String> lignes = new ArrayList<>();
        for (Task t : taches) {
            lignes.add(echapper(t.getTitre()) + "\t" + echapper(t.getDescription()) + "\t"
                    + t.getDateEcheance() + "\t" + t.getStatut());
        }
        Files.write(fichier.toPath(), lignes, StandardCharsets.UTF_8);
    }

    public void charger(File fichier) throws IOException {
        taches.clear();
        if (!fichier.exists()) return;
        for (String ligne : Files.readAllLines(fichier.toPath(), StandardCharsets.UTF_8)) {
            String[] p = ligne.split("\t", -1);
            if (p.length != 4) continue;
            try {
                taches.add(new Task(retablir(p[0]), retablir(p[1]), LocalDate.parse(p[2]), p[3]));
            } catch (DateTimeParseException ignoree) {
                // ligne corrompue : on l'ignore
            }
        }
    }

    private static String echapper(String s) {
        return s.replace("\\", "\\\\").replace("\t", "\\t").replace("\r", "").replace("\n", "\\n");
    }

    private static String retablir(String s) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '\\' && i + 1 < s.length()) {
                char n = s.charAt(++i);
                sb.append(n == 'n' ? '\n' : n == 't' ? '\t' : n);
            } else {
                sb.append(c);
            }
        }
        return sb.toString();
    }
}
