import java.time.LocalDate;

/**
 * Représente une tâche : titre, description, date d'échéance et statut.
 */
public class Task {
    public static final String EN_COURS = "En cours";
    public static final String TERMINE = "Terminé";

    private String titre;
    private String description;
    private LocalDate dateEcheance;
    private String statut;

    public Task(String titre, String description, LocalDate dateEcheance, String statut) {
        this.titre = titre;
        this.description = description;
        this.dateEcheance = dateEcheance;
        this.statut = statut;
    }

    public String getTitre() { return titre; }
    public void setTitre(String titre) { this.titre = titre; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public LocalDate getDateEcheance() { return dateEcheance; }
    public void setDateEcheance(LocalDate dateEcheance) { this.dateEcheance = dateEcheance; }

    public String getStatut() { return statut; }
    public void setStatut(String statut) { this.statut = statut; }

    public boolean isTermine() { return TERMINE.equals(statut); }

    @Override
    public String toString() {
        return titre + " (" + dateEcheance + ", " + statut + ")";
    }
}
