import java.awt.BasicStroke;
import java.awt.BorderLayout;
import javax.swing.text.JTextComponent;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Image;
import java.awt.Insets;
import java.awt.KeyboardFocusManager;
import java.awt.RenderingHints;
import java.awt.Toolkit;
import java.awt.event.ActionEvent;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Consumer;
import java.util.regex.Pattern;
import javax.imageio.ImageIO;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.sound.sampled.FloatControl;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.DefaultComboBoxModel;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JLayeredPane;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.JTextPane;
import javax.swing.ListSelectionModel;
import javax.swing.RowFilter;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.border.Border;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;
import javax.swing.text.SimpleAttributeSet;
import javax.swing.text.StyleConstants;
import javax.swing.text.StyledDocument;

/**
 * Interface graphique (Swing) de la gestion de tâches.
 */
public class TaskGUI extends JFrame {
    private static final long serialVersionUID = 1L;

    // ----- Couleurs du thème actif (réaffectées par Theme.activer(), voir la classe Theme plus bas) -----
    private static Color TEXTE, TEXTE_DISCRET, BOUTON, BOUTON_SURVOL;
    private static Color ACCENT_TACHES, ACCENT_MINUTEUR, ACCENT_ANNEAU, CHAMP;
    private static Color LIGNE_EN_COURS, LIGNE_TERMINE, LIGNE_CHOIX;
    private static Color CARTE_FOND, CARTE_BORD, GRILLE, CERCLE_FOND;
    private static Color ENTETE_TABLE, DEGRADE_HAUT, DEGRADE_BAS;   // null = pas de couleur / image de fond
    private static String FOND_THEME;                               // image de fond du thème (sans extension), ou null
    private static final Color PLACEHOLDER = new Color(0x66, 0x66, 0x66);
    private static final Color ERREUR      = new Color(0xB3, 0x26, 0x1E);
    private static final int DUREE_DEFAUT  = 25 * 60;

    private static final String AIDE_VOIX = "Say \"command help\" to hear what you can do.";

    // spoken numbers and months (used for voice dates and "twenty five minutes")
    private static final java.util.Map<String, Integer> NOMBRES = new java.util.HashMap<>();
    private static final List<String> MOIS = Arrays.asList("january", "february", "march", "april", "may",
            "june", "july", "august", "september", "october", "november", "december");
    static {
        String[] u = {"zero", "one", "two", "three", "four", "five", "six", "seven", "eight", "nine", "ten",
                "eleven", "twelve", "thirteen", "fourteen", "fifteen", "sixteen", "seventeen", "eighteen", "nineteen"};
        for (int i = 0; i < u.length; i++) NOMBRES.put(u[i], i);
        String[] d = {"twenty", "thirty", "forty", "fifty", "sixty", "seventy", "eighty", "ninety"};
        for (int i = 0; i < d.length; i++) NOMBRES.put(d[i], (i + 2) * 10);
    }

    /** Les thèmes : le premier est le design d'origine, les trois autres sont des thèmes « girly ». */
    private static final Theme[] THEMES = {
        new Theme("Classique",
                0x2A4536, 0x526653,             // texte, texte discret
                0x963542, 0x7D2834,             // bouton, bouton survolé
                0x9BAED4, 0xD78289, 0x959D71,   // bandeau tâches, bandeau minuteur, anneau du minuteur
                0x7D897D,                       // bordure des champs
                0xFCE0E2, 0xD6F0DA, 0xC8D2EB,   // ligne en cours, terminée, sélectionnée
                0xFFFDF7, 0xE1DACB,             // fond et bordure des cartes
                0xDCA8B1, 0xDEE4CD,             // grille du tableau, piste du minuteur
                -1, -1, -1, null),                 // en-tête du tableau, dégradé haut/bas (secours), image de fond
        new Theme("Rose bonbon",
                0x5E1A44, 0x94517A,
                0xE23D91, 0xC22A79,
                0xFF74B1, 0xB98CF0, 0xFF4FA3,
                0xEE8CBC,
                0xFFD6E8, 0xD3F5E5, 0xEBD5FA,
                0xFFF6FA, 0xF9C4DD,
                0xF4B6D3, 0xFFD9EA,
                0xFFD1E6, 0xFFE6F2, 0xFFAFD6, "/images/pic1"),
        new Theme("Lavande",
                0x3E2A6E, 0x6F5B9E,
                0x9A66E3, 0x7C4CC6,
                0xB08DF0, 0xF38DC2, 0xA878F0,
                0xB39DE3,
                0xF6D6F0, 0xD6F3E6, 0xD9DCFA,
                0xFCF9FF, 0xDDD0F5,
                0xCDBEEF, 0xE8DDFB,
                0xE6DAFA, 0xF1E8FF, 0xCDB8F5, "/images/pic2"),
        new Theme("Fraise",
                0x6A2237, 0x9B5A6E,
                0xE8507A, 0xCB3A63,
                0xF58BA8, 0x62C7A6, 0x4FBF9C,
                0xE9A0B4,
                0xFFDCE3, 0xD4F3E5, 0xFFEFC6,
                0xFFFAF5, 0xF8D2D8,
                0xF3BFC9, 0xD8F3E9,
                0xFFE0E4, 0xFFF3E8, 0xFFC3D0, "/images/pic3"),
        new Theme("Chat Mignon",
                0x5B343A, 0x966B75,
                0xC96F86, 0xAD526B,
                0xF3A9B8, 0xD9A6B8, 0xC96F86,
                0xD9A0AA,
                0xFCE4E8, 0xE0F1E3, 0xF6DCEB,
                0xFFFAF8, 0xE8C4C9,
                0xE9BFC7, 0xF5DCE2,
                0xF8DCE3, 0xFFF0F2, 0xFBE3E8, "/images/pic4")
    };

    static {
        THEMES[0].activer();
    }

    private static final File FICHIER = new File("taches.txt");

    private final TaskManager manager = new TaskManager();
    private final DefaultTableModel model = new DefaultTableModel(
            new String[]{"Titre", "Description", "Date d'échéance", "Statut"}, 0) {
        private static final long serialVersionUID = 1L;
        @Override public boolean isCellEditable(int row, int column) { return false; }
    };

    private JTable table;
    private TableRowSorter<DefaultTableModel> sorter;
    private JTextField titreField;
    private JTextField dateField;
    private JTextArea descriptionArea;
    private JComboBox<String> statutBox;
    private JTextField rechercheField;
    private JComboBox<String> filtreBox;
    private JLabel compteurLabel;
    private JLabel bienvenueLabel;
    private JLabel tacheFocusLabel;
    private CardLayout pages;
    private JPanel pagesPanel;
    private CercleTimer cercle;
    private BoutonArrondi boutonTimer;
    private JComboBox<String> sonBox;
    private JComboBox<String> dureeBox;
    private javax.swing.Timer minuteur;
    private int secondesRestantes = DUREE_DEFAUT;
    private static final String LIBELLE_PERSO = "Personnalisé...";
    private int dureePersoSecondes = 30 * 60;
    private boolean persoDefini = false;
    private boolean ignorerEvenements = false;   // vrai pendant la reconstruction de l'interface
    private int themeIndex = 0;
    private boolean espaceOuvert = false;
    private BarrePrenom barre;
    private final AmbianceSonore ambiance = new AmbianceSonore();

    // ----- Dictée vocale (Vosk) -----
    private final VoiceRecognizer voix = new VoiceRecognizer(VoiceRecognizer.trouverModele());
    private final Talkback talk = new Talkback(parle -> voix.setMuet(parle));   // l'appli parle
    private final List<BoutonArrondi> boutonsTalk = new ArrayList<>();
    private final SignInput signes = new SignInput();                       // ASL alphabet (camera + Python)
    private final List<BoutonArrondi> boutonsSigne = new ArrayList<>();
    // ----- reading what is under the mouse pointer -----
    private boolean lectureSurvol = true;
    private String texteSurvol, dernierSurvol;
    private final javax.swing.Timer minuterieSurvol = new javax.swing.Timer(450, e -> lireSurvol());
    private final List<BoutonArrondi> boutonsMicro = new ArrayList<>();   // one mic button per screen
    private final List<JLabel> etatsVoix = new ArrayList<>();             // one status line per screen
    private JComponent dernierChamp;
    private String dernierTexte = "";
    private JComponent champDicte;   // champ qui reçoit le texte dicté ou les lettres ASL

    public TaskGUI() {
        setTitle("KittyTask - Gestion des tâches");
        setSize(1280, 720);
        setMinimumSize(new Dimension(1120, 680));
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        BufferedImage icone = chargerImage("/images/logo.png");
        if (icone != null) setIconImage(icone);

        pages = new CardLayout();
        pagesPanel = new JPanel(pages);
        pagesPanel.add(creerAccueil(), "accueil");
        pagesPanel.add(creerEspaceTravail(), "travail");
        setContentPane(pagesPanel);
        pages.show(pagesPanel, "accueil");

        // Pointer reading: the same idea as mouseEntered in the lab example, but for the whole window
        minuterieSurvol.setRepeats(false);
        Toolkit.getDefaultToolkit().addAWTEventListener(ev -> {
            if (ev instanceof java.awt.event.MouseEvent) {
                java.awt.event.MouseEvent me = (java.awt.event.MouseEvent) ev;
                if (me.getID() == java.awt.event.MouseEvent.MOUSE_ENTERED
                        || me.getID() == java.awt.event.MouseEvent.MOUSE_MOVED) surveiller(me);
            }
        }, java.awt.AWTEvent.MOUSE_EVENT_MASK | java.awt.AWTEvent.MOUSE_MOTION_EVENT_MASK);

        // Keyboard shortcuts (work wherever the focus is in the window)
        //   Ctrl+M : microphone on / off      Ctrl+T : talkback on / off      Ctrl+G : ASL recognition on / off
        javax.swing.InputMap touches = getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW);
        javax.swing.ActionMap actions = getRootPane().getActionMap();
        touches.put(javax.swing.KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_M,
                java.awt.event.InputEvent.CTRL_DOWN_MASK), "basculerMicro");
        actions.put("basculerMicro", new javax.swing.AbstractAction() {
            private static final long serialVersionUID = 1L;
            @Override public void actionPerformed(ActionEvent e) { basculerDictee(); }
        });
        touches.put(javax.swing.KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_T,
                java.awt.event.InputEvent.CTRL_DOWN_MASK), "basculerTalkback");
        actions.put("basculerTalkback", new javax.swing.AbstractAction() {
            private static final long serialVersionUID = 1L;
            @Override public void actionPerformed(ActionEvent e) { basculerTalkback(); }
        });
        touches.put(javax.swing.KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_G,
                java.awt.event.InputEvent.CTRL_DOWN_MASK), "basculerSignes");
        actions.put("basculerSignes", new javax.swing.AbstractAction() {
            private static final long serialVersionUID = 1L;
            @Override public void actionPerformed(ActionEvent e) { basculerSignes(); }
        });

        try {
            manager.charger(FICHIER);
        } catch (IOException ex) {
            System.err.println("Lecture impossible : " + ex.getMessage());
        }
        rafraichirTable();
    }

    // ================= Construction de l'interface =================

    // ================= Écran d'accueil (ancien design) =================

    private JPanel creerAccueil() {
        BackgroundPanel racine = new BackgroundPanel("/images/background.png");
        racine.setLayout(new BorderLayout());// 5sous panel north/ east|center|west/south
        racine.setBorder(new EmptyBorder(20, 24, 22, 24));//top, left, bottom, right

        JPanel marque = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        marque.setOpaque(false);
        JLabel logo = new JLabel();
        ImageIcon ic = chargerIconeVisible("/images/logo.png", 48);
        if (ic != null) logo.setIcon(ic);
        JLabel nom = new JLabel("KittyTask");
        nom.setFont(new Font("SansSerif", Font.BOLD, 23));
        nom.setForeground(TEXTE);
        marque.add(logo);
        marque.add(nom);
        JPanel haut = new JPanel(new BorderLayout());
        haut.setOpaque(false);
        JPanel coin = new JPanel(new GridBagLayout());
        coin.setOpaque(false);
        coin.add(creerBoutonTheme());
        haut.add(marque, BorderLayout.WEST);
        haut.add(coin, BorderLayout.EAST);
        racine.add(haut, BorderLayout.NORTH);

        JPanel hero = new JPanel();
        hero.setLayout(new BoxLayout(hero, BoxLayout.Y_AXIS));
        hero.setOpaque(false);

        JLabel mascotte = new JLabel();
        mascotte.setAlignmentX(Component.CENTER_ALIGNMENT);
        ImageIcon mi = chargerIconeRatio("/images/cat_mascot.png", 145);
        if (mi != null) mascotte.setIcon(mi);
        mascotte.setMaximumSize(mascotte.getPreferredSize());

        JLabel titre = new JLabel("Heyy Meow !");
        titre.setFont(new Font("SansSerif", Font.BOLD, 48));
        titre.setForeground(TEXTE);
        titre.setAlignmentX(Component.CENTER_ALIGNMENT);
        titre.setMaximumSize(titre.getPreferredSize());

        JLabel sous = new JLabel("Ton espace cozy pour organiser tes tâches");
        sous.setFont(new Font("SansSerif", Font.PLAIN, 16));
        sous.setForeground(TEXTE_DISCRET);
        sous.setAlignmentX(Component.CENTER_ALIGNMENT);
        sous.setHorizontalAlignment(SwingConstants.CENTER);

        barre = new BarrePrenom(this::ouvrirEspaceTravail);
        barre.setAlignmentX(Component.CENTER_ALIGNMENT);

        hero.add(Box.createRigidArea(new Dimension(0, 6)));
        hero.add(mascotte);
        hero.add(Box.createRigidArea(new Dimension(0, 8)));
        // bloc de texte avec un voile blanc translucide quand le thème a une image de fond
        JPanel texte = new JPanel() {
            private static final long serialVersionUID = 1L;
            @Override
            protected void paintComponent(Graphics g) {
                if (FOND_THEME != null) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    g2.setColor(new Color(255, 255, 255, 185));
                    g2.fillRoundRect(0, 0, getWidth(), getHeight(), 36, 36);
                    g2.dispose();
                }
                super.paintComponent(g);
            }
        };
        texte.setLayout(new BoxLayout(texte, BoxLayout.Y_AXIS));
        texte.setOpaque(false);
        texte.setBorder(new EmptyBorder(8, 28, 12, 28));
        texte.setAlignmentX(Component.CENTER_ALIGNMENT);
        texte.add(titre);
        texte.add(Box.createRigidArea(new Dimension(0, 6)));
        texte.add(sous);
        Dimension tailleTexte = texte.getPreferredSize();
        tailleTexte = new Dimension(tailleTexte.width + 24, tailleTexte.height);   // marge pour éviter un retour à la ligne
        texte.setPreferredSize(tailleTexte);
        texte.setMaximumSize(tailleTexte);
        hero.add(texte);
        hero.add(Box.createRigidArea(new Dimension(0, 12)));
        hero.add(barre);
        hero.add(Box.createRigidArea(new Dimension(0, 10)));
        hero.add(creerLigneMicro(true));
        hero.add(Box.createVerticalGlue());
        racine.add(hero, BorderLayout.CENTER);

        JPanel cartes = new JPanel(new GridLayout(1, 2, 24, 0));
        cartes.setOpaque(false);
        cartes.setPreferredSize(new Dimension(0, 170));
        cartes.add(new CarteFonction("/images/icon_tasks.png", ACCENT_TACHES, "Liste de tâches colorée",
                "Ajoute, modifie et termine tes tâches avec des couleurs de statut, une recherche et des filtres. "
                + "Ta liste est sauvegardée automatiquement."));
        cartes.add(new CarteFonction("/images/icon_timer.png", ACCENT_MINUTEUR, "Minuteur de concentration",
                "Sessions Pomodoro avec un minuteur circulaire, un signal sonore de fin "
                + "et une ambiance de pluie douce en option."));
        racine.add(cartes, BorderLayout.SOUTH);

        SwingUtilities.invokeLater(racine::requestFocusInWindow);
        return racine;
    }

    private void ouvrirEspaceTravail(String prenom) {
        espaceOuvert = true;
        bienvenueLabel.setText("Bienvenue, " + prenom + " !");
        setTitle("KittyTask - Espace de " + prenom);
        pages.show(pagesPanel, "travail");
        parler(prenom.equals("toi") ? "Welcome." : "Welcome, " + prenom + ".");
        titreField.requestFocusInWindow();
    }

    // ================= Espace de travail (TP + minuteur) =================

    private JPanel creerEspaceTravail() {
        BackgroundPanel racine = new BackgroundPanel("/images/background.png");
        racine.setLayout(new BorderLayout(0, 18));
        racine.setBorder(new EmptyBorder(22, 30, 26, 30));
        racine.add(creerEntete(), BorderLayout.NORTH);

        JPanel centre = new JPanel(new GridBagLayout());
        centre.setOpaque(false);
        GridBagConstraints gc = new GridBagConstraints();
        gc.fill = GridBagConstraints.BOTH;
        gc.weighty = 1;
        gc.gridx = 0; gc.weightx = 1; gc.insets = new Insets(0, 0, 0, 20);
        centre.add(creerCarteTaches(), gc);
        gc.gridx = 1; gc.weightx = 0; gc.insets = new Insets(0, 0, 0, 0);
        centre.add(creerCarteMinuteur(), gc);
        racine.add(centre, BorderLayout.CENTER);

        rafraichirTable();
        return racine;
    }

    /** Carte blanche avec bandeau de couleur (style de l'ancien design). */
    private JPanel carteAvecBandeau(String titre, Color accent, JComponent contenu) {
        JPanel carte = new JPanel(new BorderLayout());
        carte.setBackground(CARTE_FOND);
        carte.setBorder(BorderFactory.createLineBorder(CARTE_BORD, 1));
        JLabel bandeau = new JLabel(titre);
        bandeau.setOpaque(true);
        bandeau.setBackground(accent);
        bandeau.setForeground(Color.WHITE);
        bandeau.setFont(new Font("SansSerif", Font.BOLD, 19));
        bandeau.setBorder(new EmptyBorder(11, 18, 11, 18));
        carte.add(bandeau, BorderLayout.NORTH);
        contenu.setBorder(new EmptyBorder(16, 18, 18, 18));
        carte.add(contenu, BorderLayout.CENTER);
        return carte;
    }

    private JPanel creerCarteMinuteur() {
        JPanel contenu = new JPanel(new BorderLayout(0, 14));
        contenu.setOpaque(false);

        JPanel haut = new JPanel();
        haut.setOpaque(false);
        haut.setLayout(new BoxLayout(haut, BoxLayout.Y_AXIS));
        dureeBox = new JComboBox<>(new String[]{"25 min (concentration)", "15 min", "5 min (pause)", libelleDureePerso()});
        sonBox = new JComboBox<>(new String[]{"Silence", "Pluie douce"});
        haut.add(bloc("Durée", dureeBox));
        haut.add(Box.createVerticalStrut(10));
        haut.add(bloc("Ambiance sonore", sonBox));
        contenu.add(haut, BorderLayout.NORTH);

        cercle = new CercleTimer();
        contenu.add(cercle, BorderLayout.CENTER);

        tacheFocusLabel = new JLabel("Sélectionne une tâche à travailler", SwingConstants.CENTER);
        tacheFocusLabel.setFont(new Font("SansSerif", Font.PLAIN, 12));
        tacheFocusLabel.setForeground(TEXTE_DISCRET);

        boutonTimer = new BoutonArrondi("Démarrer");
        BoutonArrondi reinit = new BoutonArrondi("Réinitialiser");
        JPanel boutons = new JPanel(new GridLayout(1, 2, 10, 0));
        boutons.setOpaque(false);
        boutons.add(boutonTimer);
        boutons.add(reinit);

        JPanel bas = new JPanel(new BorderLayout(0, 10));
        bas.setOpaque(false);
        bas.add(tacheFocusLabel, BorderLayout.NORTH);
        bas.add(boutons, BorderLayout.CENTER);
        contenu.add(bas, BorderLayout.SOUTH);

        boutonTimer.addActionListener(e -> basculerMinuteur());
        reinit.addActionListener(e -> reinitialiserMinuteur());
        dureeBox.addActionListener(e -> {
            if (ignorerEvenements) return;
            if (dureeBox.getSelectedIndex() == 3) demanderDureePerso();
            if (minuteur == null || !minuteur.isRunning()) reinitialiserMinuteur();
        });
        sonBox.addActionListener(e -> {
            if (ignorerEvenements) return;
            if (minuteur != null && minuteur.isRunning()) ambiance.demarrer(pluieChoisie());
        });

        JPanel carte = carteAvecBandeau("Minuteur de concentration", ACCENT_MINUTEUR, contenu);
        carte.setPreferredSize(new Dimension(310, 0));
        return carte;
    }

    private int dureeChoisie() {
        switch (dureeBox.getSelectedIndex()) {
            case 1:  return 15 * 60;
            case 2:  return 5 * 60;
            case 3:  return dureePersoSecondes;
            default: return 25 * 60;
        }
    }

    /** Demande à l'utilisateur une durée en minutes (1 à 180). */
    private void demanderDureePerso() {
        String saisie = JOptionPane.showInputDialog(this, "Durée en minutes (1 à 180) :",
                dureePersoSecondes / 60);
        if (saisie != null) {
            try {
                int min = Integer.parseInt(saisie.trim());
                if (min < 1 || min > 180) throw new NumberFormatException();
                dureePersoSecondes = min * 60;
            } catch (NumberFormatException ex) {
                JOptionPane.showMessageDialog(this, "Entre un nombre entier entre 1 et 180.",
                        "Durée invalide", JOptionPane.WARNING_MESSAGE);
            }
        }
        // affiche la durée choisie dans la liste déroulante
        ignorerEvenements = true;
        DefaultComboBoxModel<String> m = (DefaultComboBoxModel<String>) dureeBox.getModel();
        m.removeElementAt(3);
        persoDefini = true;
        m.addElement(libelleDureePerso());
        dureeBox.setSelectedIndex(3);
        ignorerEvenements = false;
    }

    private String libelleDureePerso() {
        return persoDefini ? dureePersoSecondes / 60 + " min (perso)" : LIBELLE_PERSO;
    }

    private boolean pluieChoisie() {
        return "Pluie douce".equals(sonBox.getSelectedItem());
    }

    private void basculerMinuteur() {
        if (minuteur != null && minuteur.isRunning()) {
            minuteur.stop();
            ambiance.arreter();
            boutonTimer.setText("Reprendre");
            parler("Timer paused.");
            return;
        }
        boutonTimer.setText("Pause");
        parler("Timer started.");
        ambiance.demarrer(pluieChoisie());
        minuteur = new javax.swing.Timer(1000, ev -> {
            secondesRestantes--;
            cercle.setRestant(secondesRestantes);
            if (secondesRestantes <= 0) {
                ((javax.swing.Timer) ev.getSource()).stop();
                ambiance.arreter();
                Toolkit.getDefaultToolkit().beep();
                parler("Session finished. Take a short break.");
                secondesRestantes = dureeChoisie();
                cercle.setTotal(secondesRestantes);
                cercle.setRestant(secondesRestantes);
                boutonTimer.setText("Démarrer");
                JOptionPane.showMessageDialog(this, "Session terminée, bravo ! Prends une petite pause.",
                        "Minuteur", JOptionPane.INFORMATION_MESSAGE);
            }
        });
        minuteur.start();
    }

    private void reinitialiserMinuteur() {
        if (minuteur != null) minuteur.stop();
        ambiance.arreter();
        secondesRestantes = dureeChoisie();
        cercle.setTotal(secondesRestantes);
        cercle.setRestant(secondesRestantes);
        boutonTimer.setText("Démarrer");
    }

    private JPanel creerEntete() {
        Color fondBoite = CARTE_FOND;
        BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(CARTE_BORD, 1),
                new EmptyBorder(8, 14, 8, 18));

        JPanel marque = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        marque.setOpaque(false);

        JLabel logo = new JLabel();
        logo.setOpaque(false);

        ImageIcon ic = chargerIconeVisible("/images/logo.png", 46);
        if (ic != null) logo.setIcon(ic);
        JLabel nom = new JLabel("KittyTask");
        nom.setFont(new Font("SansSerif", Font.BOLD, 24));
        nom.setForeground(TEXTE);
        nom.setOpaque(false);
        marque.add(logo);
        marque.add(nom);

        bienvenueLabel = new JLabel("Bienvenue !");
        bienvenueLabel.setFont(new Font("SansSerif", Font.BOLD, 20));
        bienvenueLabel.setForeground(TEXTE);
        JPanel accueilBoite = new JPanel(new GridBagLayout());
        accueilBoite.setBackground(fondBoite);
        accueilBoite.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(CARTE_BORD, 1),
                new EmptyBorder(8, 26, 8, 26)));
        accueilBoite.add(bienvenueLabel);

        JPanel entete = new JPanel(new BorderLayout());
        entete.setOpaque(false);
        entete.setPreferredSize(new Dimension(0, 64));
        entete.add(marque, BorderLayout.WEST);
        JPanel coinTheme = new JPanel(new GridBagLayout());
        coinTheme.setOpaque(false);
        coinTheme.add(creerBoutonTheme());
        JPanel droite = new JPanel(new BorderLayout(14, 0));
        droite.setOpaque(false);
        droite.add(coinTheme, BorderLayout.WEST);
        droite.add(accueilBoite, BorderLayout.CENTER);
        entete.add(droite, BorderLayout.EAST);
        return entete;
    }

    /** Carte unique : formulaire, 5 boutons, micro, recherche et tableau, bien espacés. */
    private JPanel creerCarteTaches() {
        titreField = new JTextField();
        dateField = new JTextField();
        styliserChamp(titreField);
        styliserChamp(dateField);
        statutBox = new JComboBox<>(new String[]{Task.EN_COURS, Task.TERMINE});
        statutBox.setPreferredSize(new Dimension(0, 38));
        descriptionArea = new JTextArea(2, 20);
        descriptionArea.setLineWrap(true);
        descriptionArea.setWrapStyleWord(true);
        descriptionArea.setFont(new Font("SansSerif", Font.PLAIN, 14));
        descriptionArea.setBorder(new EmptyBorder(5, 8, 5, 8));
        JScrollPane descScroll = new JScrollPane(descriptionArea);
        descScroll.setBorder(BorderFactory.createLineBorder(CHAMP));
        descScroll.setPreferredSize(new Dimension(0, 64));

        // --- ligne de champs ---
        JPanel champs = new JPanel(new GridBagLayout());
        champs.setOpaque(false);
        GridBagConstraints g = new GridBagConstraints();
        g.fill = GridBagConstraints.HORIZONTAL;
        g.anchor = GridBagConstraints.NORTH;
        g.gridy = 0;
        g.gridx = 0; g.weightx = .40; g.insets = new Insets(0, 0, 0, 14);
        champs.add(bloc("Titre", titreField), g);
        g.gridx = 1; g.weightx = .32;
        champs.add(bloc("Date d'échéance (AAAA-MM-JJ)", dateField), g);
        g.gridx = 2; g.weightx = .28; g.insets = new Insets(0, 0, 0, 0);
        champs.add(bloc("Statut", statutBox), g);
        g.gridx = 0; g.gridy = 1; g.gridwidth = 3; g.weightx = 1; g.insets = new Insets(12, 0, 0, 0);
        champs.add(bloc("Description", descScroll), g);

        // --- 5 boutons du TP ---
        BoutonArrondi ajouter = new BoutonArrondi("Ajouter");
        BoutonArrondi modifier = new BoutonArrondi("Modifier");
        BoutonArrondi supprimer = new BoutonArrondi("Supprimer");
        BoutonArrondi termine = new BoutonArrondi("Marquer comme terminé");
        BoutonArrondi reinit = new BoutonArrondi("Réinitialiser");
        JPanel boutons = new JPanel(new GridBagLayout());
        boutons.setOpaque(false);
        BoutonArrondi[] bs = {ajouter, modifier, supprimer, termine, reinit};
        double[] poids = {1, 1, 1, 1.5, 1.1};
        int[] largeurs = {100, 100, 110, 185, 125};
        GridBagConstraints gb = new GridBagConstraints();
        gb.fill = GridBagConstraints.HORIZONTAL;
        gb.gridy = 0;
        for (int i = 0; i < bs.length; i++) {
            bs[i].setPreferredSize(new Dimension(largeurs[i], 42));
            bs[i].setMinimumSize(new Dimension(largeurs[i], 42));
            gb.gridx = i; gb.weightx = poids[i];
            gb.insets = new Insets(0, 0, 0, i == bs.length - 1 ? 0 : 10);
            boutons.add(bs[i], gb);
        }

        // --- recherche ---
        rechercheField = new JTextField();
        styliserChamp(rechercheField);
        rechercheField.setToolTipText("Recherche par titre ou par statut");
        filtreBox = new JComboBox<>(new String[]{"Tous", Task.EN_COURS, Task.TERMINE});
        filtreBox.setPreferredSize(new Dimension(130, 38));
        JLabel lblRecherche = new JLabel("Rechercher :");
        lblRecherche.setFont(new Font("SansSerif", Font.BOLD, 13));
        lblRecherche.setForeground(TEXTE);
        compteurLabel = new JLabel();
        compteurLabel.setFont(new Font("SansSerif", Font.PLAIN, 14));
        compteurLabel.setForeground(TEXTE_DISCRET);
        JPanel recherche = new JPanel(new BorderLayout(10, 0));
        recherche.setOpaque(false);
        recherche.add(lblRecherche, BorderLayout.WEST);
        recherche.add(rechercheField, BorderLayout.CENTER);
        JPanel droite = new JPanel(new BorderLayout(12, 0));
        droite.setOpaque(false);
        droite.add(filtreBox, BorderLayout.WEST);
        droite.add(compteurLabel, BorderLayout.EAST);
        recherche.add(droite, BorderLayout.EAST);

        // --- tableau ---
        table = new JTable(model);
        table.setRowHeight(36);
        table.setFont(new Font("SansSerif", Font.PLAIN, 15));
        table.setForeground(TEXTE);
        table.getTableHeader().setFont(new Font("SansSerif", Font.BOLD, 14));
        table.getTableHeader().setReorderingAllowed(false);
        if (ENTETE_TABLE != null) {
            table.getTableHeader().setBackground(ENTETE_TABLE);
            table.getTableHeader().setForeground(TEXTE);
        }
        table.getTableHeader().setToolTipText("Cliquez sur un en-tête pour trier");
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setGridColor(GRILLE);
        table.setFillsViewportHeight(true);
        table.getColumnModel().getColumn(0).setPreferredWidth(170);
        table.getColumnModel().getColumn(1).setPreferredWidth(260);
        table.getColumnModel().getColumn(2).setPreferredWidth(140);
        table.getColumnModel().getColumn(3).setPreferredWidth(110);
        table.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            private static final long serialVersionUID = 1L;
            @Override
            public Component getTableCellRendererComponent(JTable t, Object value, boolean sel,
                    boolean focus, int row, int col) {
                super.getTableCellRendererComponent(t, value, sel, focus, row, col);
                int m = t.convertRowIndexToModel(row);
                boolean fini = Task.TERMINE.equals(model.getValueAt(m, 3));
                setBackground(sel ? LIGNE_CHOIX : (fini ? LIGNE_TERMINE : LIGNE_EN_COURS));
                setForeground(TEXTE);
                setBorder(new EmptyBorder(0, 10, 0, 10));
                setToolTipText(String.valueOf(value));
                return this;
            }
        });
        sorter = new TableRowSorter<>(model);
        table.setRowSorter(sorter);
        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createLineBorder(CHAMP));
        scroll.getViewport().setBackground(Color.WHITE);
        scroll.setPreferredSize(new Dimension(0, 150));

        // --- assemblage vertical avec vrais espaces ---
        JPanel haut = new JPanel();
        haut.setOpaque(true);
        haut.setLayout(new BoxLayout(haut, BoxLayout.Y_AXIS));
        champs.setAlignmentX(Component.LEFT_ALIGNMENT);
        boutons.setAlignmentX(Component.LEFT_ALIGNMENT);
        recherche.setAlignmentX(Component.LEFT_ALIGNMENT);
        recherche.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        boutons.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        haut.add(champs);
        haut.add(Box.createVerticalStrut(18));
        haut.add(boutons);
        haut.add(Box.createVerticalStrut(10));
        haut.add(creerLigneMicro(false));
        haut.add(Box.createVerticalStrut(14));
        haut.add(recherche);
        haut.add(Box.createVerticalStrut(12));

        JPanel contenu = new JPanel(new BorderLayout());
        contenu.setOpaque(false);
        contenu.add(haut, BorderLayout.NORTH);
        contenu.add(scroll, BorderLayout.CENTER);

        // --- listeners ---
        ajouter.addActionListener(this::actionAjouter);
        titreField.addActionListener(this::actionAjouter);
        modifier.addActionListener(this::actionModifier);
        supprimer.addActionListener(this::actionSupprimer);
        termine.addActionListener(this::actionTermine);
        reinit.addActionListener(e -> reinitialiserChamps());

        // suivi du champ qui reçoit la dictée vocale ou les lettres ASL
        champDicte = titreField;
        java.awt.event.FocusAdapter suiviFocus = new java.awt.event.FocusAdapter() {
            @Override public void focusGained(java.awt.event.FocusEvent e) {
                champDicte = (JComponent) e.getComponent();
            }
        };
        titreField.addFocusListener(suiviFocus);
        descriptionArea.addFocusListener(suiviFocus);
        dateField.addFocusListener(suiviFocus);
        rechercheField.addFocusListener(suiviFocus);

        table.getSelectionModel().addListSelectionListener(e -> {
            if (e.getValueIsAdjusting()) return;
            int m = indexSelectionne();
            if (m < 0) return;
            Task t = manager.get(m);
            if (tacheFocusLabel != null) tacheFocusLabel.setText("Focus : " + t.getTitre());
            titreField.setText(t.getTitre());
            descriptionArea.setText(t.getDescription());
            dateField.setText(t.getDateEcheance().toString());
            statutBox.setSelectedItem(t.getStatut());
            marquerErreur(titreField, false);
            marquerErreur(dateField, false);
        });
        rechercheField.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            public void insertUpdate(javax.swing.event.DocumentEvent e) { appliquerFiltre(); }
            public void removeUpdate(javax.swing.event.DocumentEvent e) { appliquerFiltre(); }
            public void changedUpdate(javax.swing.event.DocumentEvent e) { appliquerFiltre(); }
        });
        filtreBox.addActionListener(e -> appliquerFiltre());

        return carteAvecBandeau("Liste de tâches colorée", ACCENT_TACHES, contenu);
    }

    private JPanel bloc(String libelle, JComponent composant) {
        JPanel p = new JPanel(new BorderLayout(0, 4));
        p.setOpaque(false);
        JLabel l = new JLabel(libelle);
        l.setFont(new Font("SansSerif", Font.BOLD, 13));
        l.setForeground(TEXTE);
        p.add(l, BorderLayout.NORTH);
        p.add(composant, BorderLayout.CENTER);
        p.setAlignmentX(Component.LEFT_ALIGNMENT);
        p.setMaximumSize(new Dimension(Integer.MAX_VALUE, p.getPreferredSize().height + 90));
        return p;
    }

    private void styliserChamp(JTextField champ) {
        champ.setFont(new Font("SansSerif", Font.PLAIN, 14));
        champ.setPreferredSize(new Dimension(0, 38));
        marquerErreur(champ, false);
    }

    private static void marquerErreur(JComponent champ, boolean erreur) {
        champ.setBorder(BorderFactory.createCompoundBorder(
                new BordureArrondie(erreur ? ERREUR : CHAMP, erreur ? 2f : 1.2f),
                new EmptyBorder(5, 10, 5, 10)));
    }

    // ================= Voice control (Vosk) =================

    /** Mic button + Talkback button + ASL button + status line. One row per screen (home and workspace). */
    private JPanel creerLigneMicro(boolean centre) {
        BoutonArrondi bouton = new BoutonArrondi(voix.isListening() ? "Stop voice" : "Start voice");
        bouton.setPreferredSize(new Dimension(150, 40));
        bouton.setToolTipText("Dictate text and give voice commands (Ctrl+M)");
        bouton.addActionListener(e -> basculerDictee());
        BoutonArrondi parole = new BoutonArrondi(talk.isActif() ? "Talkback: ON" : "Talkback: OFF");
        parole.setPreferredSize(new Dimension(150, 40));
        parole.setToolTipText("The app answers aloud (Ctrl+T or click to switch on/off; also stops speech)");
        parole.addActionListener(e -> basculerTalkback());
        BoutonArrondi geste = new BoutonArrondi(signes.isRunning() ? "Stop Cam" : "Start Cam");
        geste.setPreferredSize(new Dimension(150, 40));
        geste.setToolTipText("Type alphabet letters (A-Z) into the active text field using the camera (Ctrl+G)");
        geste.getAccessibleContext().setAccessibleName(signes.isRunning() ? "Stop Cam" : "Start Cam");
        geste.getAccessibleContext().setAccessibleDescription(
                "Toggle webcam recognition of American Sign Language alphabet letters (A through Z) into text fields");
        geste.addActionListener(e -> basculerSignes());
        boutonsSigne.add(geste);
        JLabel etat = new JLabel(AIDE_VOIX);
        etat.setFont(new Font("SansSerif", Font.PLAIN, 12));
        etat.setForeground(TEXTE_DISCRET);
        boutonsMicro.add(bouton);
        boutonsTalk.add(parole);
        etatsVoix.add(etat);

        JPanel boutons = new JPanel(new GridLayout(1, 3, 10, 0));
        boutons.setOpaque(false);
        boutons.add(bouton);
        boutons.add(parole);
        boutons.add(geste);

        JPanel p;
        if (centre) {
            p = new JPanel(new FlowLayout(FlowLayout.CENTER, 12, 0));
            p.add(boutons);
            p.add(etat);
        } else {
            p = new JPanel(new BorderLayout(12, 0));   // the label is cut with "..." instead of wrapping
            p.add(boutons, BorderLayout.WEST);
            p.add(etat, BorderLayout.CENTER);
        }
        p.setOpaque(false);
        p.setAlignmentX(centre ? Component.CENTER_ALIGNMENT : Component.LEFT_ALIGNMENT);
        p.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        return p;
    }

    private void majBoutonsMicro() {
        String t = voix.isListening() ? "Stop voice" : "Start voice";
        for (BoutonArrondi b : boutonsMicro) b.setText(t);
    }

    private void messageVoix(String m) {
        for (JLabel l : etatsVoix) l.setText(m);
    }

    /** Shows the message AND says it aloud. */
    private void confirmer(String m) {
        messageVoix(m);
        parler(m);
    }

    /** Says the text aloud (does nothing when Talkback is off). */
    private void parler(String texte) {
        talk.dire(texte);
    }

    private void majBoutonsTalk() {
        String t = talk.isActif() ? "Talkback: ON" : "Talkback: OFF";
        for (BoutonArrondi b : boutonsTalk) b.setText(t);
    }

    private void basculerTalkback() {
        if (talk.isActif()) {
            talk.setActif(false);
            talk.arreter();               // cuts the speech right now
        } else {
            talk.setActif(true);
            parler("Talkback on.");
        }
        majBoutonsTalk();
    }

    private void basculerDictee() {
        if (voix.isListening()) {
            parler("Microphone off.");
            voix.stop();
            return;
        }
        voix.start(
            p -> SwingUtilities.invokeLater(() -> messageVoix(p.isEmpty() ? "Listening..." : "… " + p)),
            t -> SwingUtilities.invokeLater(() -> traiterParole(t)),
            err -> SwingUtilities.invokeLater(() ->
                    JOptionPane.showMessageDialog(this, err, "Microphone", JOptionPane.WARNING_MESSAGE)),
            () -> SwingUtilities.invokeLater(() -> {
                majBoutonsMicro();
                messageVoix(AIDE_VOIX);
            }));
        majBoutonsMicro();
        messageVoix("Loading model...");
        parler("Microphone on.");
    }

    /** "command ..." = action; anything else is typed into the active field. */
    private void traiterParole(String texte) {
        String t = texte.toLowerCase().trim();
        if (t.startsWith("command")) {
            executerCommande(t.replaceFirst("^command(s|ed)?", "").trim());
        } else {
            dicter(texte);
        }
    }

    // ----- dictation -----

    private static String lire(JComponent c) {
        if (c instanceof JTextArea) return ((JTextArea) c).getText();
        if (c instanceof JTextField) return ((JTextField) c).getText();
        return "";
    }

    private static void ecrire(JComponent c, String s) {
        if (c instanceof JTextArea) ((JTextArea) c).setText(s);
        else if (c instanceof JTextField) ((JTextField) c).setText(s);
    }

    private void dicter(String texte) {
        if (!espaceOuvert) {            // home screen: the only field is the first name
            barre.ajouterTexte(texte);
            return;
        }
        JComponent cible = champDicte != null ? champDicte : titreField;
        if (cible == dateField) {
            LocalDate d = dateParlee(texte);
            if (d == null) {
                messageVoix("Date not understood: \"" + texte + "\". Say it all at once, e.g. \"november twenty sixth twenty twenty six\".");
                parler("I did not understand the date.");
                return;
            }
            dateField.setText(d.toString());
            marquerErreur(dateField, false);
            confirmer("Date set to " + dateOrale(d) + ".");
            return;
        }
        ecrire(cible, (lire(cible) + " " + texte).trim());
        dernierChamp = cible;
        dernierTexte = texte;
    }

    private void annulerDerniereDictee() {
        if (dernierChamp == null || dernierTexte.isEmpty()) {
            messageVoix("Nothing to undo.");
            return;
        }
        String actuel = lire(dernierChamp);
        if (actuel.endsWith(dernierTexte)) {
            ecrire(dernierChamp, actuel.substring(0, actuel.length() - dernierTexte.length()).trim());
        }
        dernierTexte = "";
    }

    private void focaliser(JComponent c, String nom) {
        champDicte = c;
        c.requestFocusInWindow();
        messageVoix("Dictating into: " + nom + (c == dateField ? " (say the whole date at once)" : ""));
        parler(nom + ".");
    }

    // ----- commands -----

    private static boolean contient(List<String> mots, String... cles) {
        for (String k : cles) if (mots.contains(k)) return true;
        return false;
    }

    private void executerCommande(String c) {
        List<String> mots = Arrays.asList(c.split("\\s+"));
        boolean actif = minuteur != null && minuteur.isRunning();

        // ---- work on every screen ----
        if (contient(mots, "listening", "microphone")) { parler("Microphone off."); voix.stop(); return; }
        if (contient(mots, "help", "commands")) { parler("Here are the voice commands."); afficherAideVoix(); return; }
        if (contient(mots, "talkback", "talk", "speak", "mute", "unmute")) {
            if (contient(mots, "off", "mute")) { confirmer("Talkback off."); talk.setActif(false); }
            else if (contient(mots, "on", "unmute")) { talk.setActif(true); confirmer("Talkback on."); }
            else basculerTalkback();
            majBoutonsTalk();
            return;
        }
        if (contient(mots, "hover", "pointer", "cursor", "mouse")) {
            lectureSurvol = !contient(mots, "off");
            confirmer(lectureSurvol ? "Reading under the pointer is on." : "Reading under the pointer is off.");
            return;
        }
        if (contient(mots, "asl", "sign", "signs", "camera")) {
            boolean marche = signes.isRunning();
            if (contient(mots, "off", "stop")) { if (marche) basculerSignes(); }
            else if (!marche) basculerSignes();
            return;
        }
        if (contient(mots, "theme", "themes")) { changerTheme(); return; }
        if (contient(mots, "home")) { parler("Home."); retourAccueil(); return; }
        if (!espaceOuvert) {
            if (contient(mots, "name")) { barre.focus(); confirmer("Say your first name."); }
            else if (contient(mots, "begin", "start", "go", "enter", "open", "continue")) barre.valider();
            else confirmer("Say command begin to open your workspace.");
            return;
        }

        // ---- read aloud ----
        if (contient(mots, "read", "list")) {
            int n = extraireNombre(mots);
            if (n > 0) lireTache(n - 1); else lireListe();
            return;
        }

        // ---- timer ----
        if (contient(mots, "timer", "minutes", "minute")) {
            int n = extraireNombre(mots);
            if (n > 0) choisirDureeMinutes(n);
            else if (contient(mots, "reset")) { reinitialiserMinuteur(); confirmer("Timer reset."); }
            else if (contient(mots, "pause", "stop")) { if (actif) basculerMinuteur(); }
            else if (contient(mots, "start", "begin", "resume")) { if (!actif) basculerMinuteur(); }
            else confirmer("Try: timer start, pause or reset.");
            return;
        }
        if (contient(mots, "rain")) {
            boolean coupe = contient(mots, "off", "stop");
            sonBox.setSelectedIndex(coupe ? 0 : 1);
            confirmer(coupe ? "Rain off." : "Rain on.");
            return;
        }
        if (contient(mots, "silence")) { sonBox.setSelectedIndex(0); confirmer("Rain off."); return; }

        // ---- status / filter / search ----
        if (contient(mots, "status")) {
            if (contient(mots, "done", "finished", "complete", "completed")) { statutBox.setSelectedItem(Task.TERMINE); confirmer("Status set to done."); }
            else if (contient(mots, "progress", "ongoing", "pending")) { statutBox.setSelectedItem(Task.EN_COURS); confirmer("Status set to in progress."); }
            else confirmer("Say: status done, or status in progress.");
            return;
        }
        if (contient(mots, "filter", "show")) {
            if (contient(mots, "all")) { filtreBox.setSelectedIndex(0); confirmer("Showing all tasks."); }
            else if (contient(mots, "progress", "ongoing", "pending")) { filtreBox.setSelectedIndex(1); confirmer("Showing tasks in progress."); }
            else if (contient(mots, "done", "finished", "complete", "completed")) { filtreBox.setSelectedIndex(2); confirmer("Showing done tasks."); }
            else confirmer("Say: filter all, filter progress, or filter done.");
            return;
        }
        if (contient(mots, "search", "find")) {
            if (contient(mots, "clear")) { rechercheField.setText(""); confirmer("Search cleared."); }
            else focaliser(rechercheField, "search");
            return;
        }

        // ---- choose the field to dictate into ----
        if (contient(mots, "title")) { focaliser(titreField, "title"); return; }
        if (contient(mots, "description")) { focaliser(descriptionArea, "description"); return; }
        if (contient(mots, "date")) { focaliser(dateField, "date"); return; }
        if (contient(mots, "undo", "scratch")) { annulerDerniereDictee(); parler("Undone."); return; }
        if (contient(mots, "clear", "erase", "empty", "delete") && contient(mots, "field", "text")) {
            ecrire(champDicte != null ? champDicte : titreField, "");
            confirmer("Field cleared.");
            return;
        }

        // ---- task actions (say a number to act on that row: "delete task three") ----
        if (contient(mots, "add", "create", "new")) { actionAjouter(null); return; }
        if (contient(mots, "modify", "update", "edit", "save")) { choisirSiNombre(mots); actionModifier(null); return; }
        if (contient(mots, "delete", "remove")) { choisirSiNombre(mots); actionSupprimer(null); return; }
        if (contient(mots, "done", "finish", "finished", "complete", "completed")) {
            choisirSiNombre(mots);
            actionTermine(null);
            return;
        }
        if (contient(mots, "reset", "clear", "cancel")) { reinitialiserChamps(); confirmer("Fields cleared."); return; }

        // ---- table navigation ----
        if (contient(mots, "next")) { deplacerSelection(1); return; }
        if (contient(mots, "previous", "back")) { deplacerSelection(-1); return; }
        if (contient(mots, "select", "choose", "task", "number")) {
            int n = extraireNombre(mots);
            if (n > 0) selectionnerLigneVue(n - 1, true);
            else confirmer("Say: select, then a number. Or next, or previous.");
            return;
        }

        // ---- bare timer words ----
        if (contient(mots, "start", "resume")) { if (!actif) basculerMinuteur(); return; }
        if (contient(mots, "pause", "stop")) { if (actif) basculerMinuteur(); return; }

        messageVoix("Unknown command: " + c + " (say \"command help\")");
        parler("Sorry, I did not understand.");
    }

    private void choisirSiNombre(List<String> mots) {
        int n = extraireNombre(mots);
        if (n > 0) selectionnerLigneVue(n - 1, false);
    }

    /** Selects a row of the table (v = row as displayed). annoncer = read the task aloud. */
    private void selectionnerLigneVue(int v, boolean annoncer) {
        if (v < 0 || v >= table.getRowCount()) {
            confirmer("There is no task number " + (v + 1) + ".");
            return;
        }
        table.setRowSelectionInterval(v, v);
        table.scrollRectToVisible(table.getCellRect(v, 0, true));
        if (annoncer) lireTache(v);
    }

    private void deplacerSelection(int delta) {
        int n = table.getRowCount();
        if (n == 0) { confirmer("Your list is empty."); return; }
        int v = table.getSelectedRow();
        v = v < 0 ? (delta > 0 ? 0 : n - 1) : Math.floorMod(v + delta, n);
        selectionnerLigneVue(v, true);
    }

    private static String statutOral(Task t) {
        return Task.TERMINE.equals(t.getStatut()) ? "done" : "in progress";
    }

    private static String dateOrale(LocalDate d) {
        return d.getMonth().getDisplayName(java.time.format.TextStyle.FULL, java.util.Locale.ENGLISH)
                + " " + d.getDayOfMonth() + ", " + d.getYear();
    }

    /** Reads one task aloud (v = row as displayed). */
    private void lireTache(int v) {
        if (v < 0 || v >= table.getRowCount()) {
            confirmer("There is no task number " + (v + 1) + ".");
            return;
        }
        Task t = manager.get(table.convertRowIndexToModel(v));
        StringBuilder sb = new StringBuilder("Task " + (v + 1) + ": " + t.getTitre()
                + ". Due " + dateOrale(t.getDateEcheance()) + ". Status: " + statutOral(t) + ".");
        String d = t.getDescription();
        if (d != null && !d.trim().isEmpty()) sb.append(" Description: ").append(d.trim());
        messageVoix("Reading task " + (v + 1));
        parler(sb.toString());
    }

    /** Reads the list aloud (first 8 tasks). */
    private void lireListe() {
        int n = table.getRowCount();
        if (n == 0) { confirmer("Your list is empty."); return; }
        StringBuilder sb = new StringBuilder("You have " + n + (n > 1 ? " tasks." : " task."));
        for (int i = 0; i < Math.min(n, 8); i++) {
            Task t = manager.get(table.convertRowIndexToModel(i));
            sb.append(" Number ").append(i + 1).append(": ").append(t.getTitre())
              .append(", ").append(statutOral(t)).append(".");
        }
        if (n > 8) sb.append(" And ").append(n - 8).append(" more.");
        messageVoix("Reading your list...");
        parler(sb.toString());
    }

    /** Sets the timer from a number of minutes (25 / 15 / 5 use the presets, others are custom). */
    private void choisirDureeMinutes(int min) {
        if (min < 1 || min > 180) {
            confirmer("The timer must be between 1 and 180 minutes.");
            return;
        }
        ignorerEvenements = true;
        if (min == 25) dureeBox.setSelectedIndex(0);
        else if (min == 15) dureeBox.setSelectedIndex(1);
        else if (min == 5) dureeBox.setSelectedIndex(2);
        else {
            dureePersoSecondes = min * 60;
            persoDefini = true;
            DefaultComboBoxModel<String> m = (DefaultComboBoxModel<String>) dureeBox.getModel();
            m.removeElementAt(3);
            m.addElement(libelleDureePerso());
            dureeBox.setSelectedIndex(3);
        }
        ignorerEvenements = false;
        if (minuteur == null || !minuteur.isRunning()) reinitialiserMinuteur();
        confirmer("Timer set to " + min + " minutes.");
    }

    private void retourAccueil() {
        espaceOuvert = false;
        setTitle("KittyTask - Gestion des tâches");
        pages.show(pagesPanel, "accueil");
    }

    private void afficherAideVoix() {
        JOptionPane.showMessageDialog(this,
                "Say \"command\" first, then:\n\n"
                + "  add / modify / delete / done / reset   (add a number to pick a row: \"delete task three\")\n"
                + "  select <number>, next, previous\n"
                + "  title / description / date / search      (choose the field to dictate into)\n"
                + "  status done / status in progress\n"
                + "  filter all / filter progress / filter done / clear search\n"
                + "  clear field, undo\n"
                + "  timer start / pause / reset, \"twenty five minutes\"\n"
                + "  rain on / rain off\n"
                + "  read (reads your list aloud), read task three\n"
                + "  talkback on / talkback off\n"
                + "  hover on / hover off   (reads what is under the mouse pointer)\n"
                + "  asl on / asl off       (webcam ASL alphabet typing A-Z)\n"
                + "  theme, home, begin (home screen), name (home screen)\n"
                + "  help, stop listening\n\n"
                + "Keyboard: Ctrl+M = microphone, Ctrl+T = talkback, Ctrl+G = ASL recognition (on/off)\n\n"
                + "ASL Alphabet Input:\n"
                + "  Show an ASL letter (A-Z) to the webcam and hold it steadily to insert it into the active text field.\n\n"
                + "Without \"command\", what you say is typed into the active field.\n"
                + "Date field: say the whole date at once, e.g. \"november twenty sixth twenty twenty six\", \"today\" or \"tomorrow\".",
                "Voice commands", JOptionPane.INFORMATION_MESSAGE);
    }

    // ----- ASL alphabet input (camera) -----

    private void majBoutonsSigne() {
        String t = signes.isRunning() ? "Stop Cam" : "Start Cam";
        String desc = "Toggle webcam recognition of American Sign Language alphabet letters (A through Z) into text fields";
        for (BoutonArrondi b : boutonsSigne) {
            b.setText(t);
            b.getAccessibleContext().setAccessibleName(t);
            b.getAccessibleContext().setAccessibleDescription(desc);
        }
    }

    private void basculerSignes() {
        if (signes.isRunning()) {
            parler("ASL off.");
            signes.stop();
            return;
        }
        signes.startTextInput(
            lettre -> SwingUtilities.invokeLater(() -> ajouterCaractereASL(lettre)),
            message -> SwingUtilities.invokeLater(() -> messageVoix(message)),
            erreur -> SwingUtilities.invokeLater(() ->
                    JOptionPane.showMessageDialog(this, erreur, "ASL Recognition", JOptionPane.WARNING_MESSAGE)),
            () -> SwingUtilities.invokeLater(() -> {
                majBoutonsSigne();
                messageVoix(AIDE_VOIX);
            })
        );
        majBoutonsSigne();
        messageVoix("Starting ASL recognition...");
        parler("ASL on.");
    }

    private static boolean dialogueModalOuvert() {
        for (java.awt.Window w : java.awt.Window.getWindows()) {
            if (w instanceof JDialog && w.isVisible() && ((JDialog) w).isModal()) return true;
        }
        return false;
    }

    /** Inserts a validated ASL letter (A-Z) at the current caret/selection in the active text field. */
    private void ajouterCaractereASL(String resultat) {
        if (resultat == null || dialogueModalOuvert()) return;

        String lettre = resultat.trim().toUpperCase();
        if (!lettre.matches("[A-Z]")) return;

        JTextComponent cible = obtenirChampTexteActif();
        if (cible == null || !cible.isEditable() || !cible.isEnabled()) return;

        if (!espaceOuvert && barre != null && cible == barre.getChamp()) {
            barre.preparerSaisie();
        }

        cible.replaceSelection(lettre);
        cible.requestFocusInWindow();
        messageVoix("ASL letter: " + lettre);
    }

    /** Resolves the valid text component that should receive ASL letters. */
    private JTextComponent obtenirChampTexteActif() {
        if (!espaceOuvert) {
            return barre != null ? barre.getChamp() : null;
        }
        Component focusOwner = KeyboardFocusManager.getCurrentKeyboardFocusManager().getFocusOwner();
        if (focusOwner instanceof JTextComponent) {
            JTextComponent tc = (JTextComponent) focusOwner;
            if (SwingUtilities.getWindowAncestor(tc) == this && tc.isEditable() && tc.isEnabled()) {
                champDicte = tc;
                return tc;
            }
        }
        if (champDicte instanceof JTextComponent) {
            JTextComponent tc = (JTextComponent) champDicte;
            if (tc.isShowing() && tc.isEditable() && tc.isEnabled()) {
                return tc;
            }
        }
        return null;
    }

    // ----- reading what is under the mouse pointer -----

    private void surveiller(java.awt.event.MouseEvent me) {
        if (!lectureSurvol || !talk.isActif()) return;
        Component src = me.getComponent();
        if (src == null || SwingUtilities.getWindowAncestor(src) != this) return;
        String desc = descriptionSurvol(src, me.getPoint());
        if (desc == null) {                       // nothing readable here
            minuterieSurvol.stop();
            texteSurvol = null;
            dernierSurvol = null;
            return;
        }
        if (desc.equals(texteSurvol)) return;     // same thing as before
        texteSurvol = desc;
        minuterieSurvol.restart();                // read only if the pointer stays a moment
    }

    private void lireSurvol() {
        if (texteSurvol == null || texteSurvol.equals(dernierSurvol)) return;
        if (talk.estOccupe()) { minuterieSurvol.restart(); return; }   // wait until the app has finished talking
        dernierSurvol = texteSurvol;
        talk.dire(texteSurvol);
    }

    /** What to say for the thing under the pointer (null = nothing to say). */
    private String descriptionSurvol(Component src, java.awt.Point p) {
        if (src == table) {
            int r = table.rowAtPoint(p);
            if (r < 0) {
                int n = table.getRowCount();
                return "Task table. " + (n == 0 ? "It is empty" : n + (n > 1 ? " tasks" : " task"));
            }
            Task t = manager.get(table.convertRowIndexToModel(r));
            return "Task " + (r + 1) + ": " + t.getTitre() + ", " + statutOral(t);
        }
        if (src == table.getTableHeader()) return "Table header. Click a column to sort.";

        for (Component x = src; x != null && x != this; x = x.getParent()) {
            if (x == titreField) return "Title field";
            if (x == dateField) return "Due date field. Year, month, day";
            if (x == descriptionArea) return "Description field";
            if (x == rechercheField) return "Search field";
            if (x == statutBox) return "Status selector. Currently " + oralSimple((String) statutBox.getSelectedItem());
            if (x == filtreBox) return "Filter. Showing " + oralSimple((String) filtreBox.getSelectedItem());
            if (x == dureeBox) return "Timer length. Currently " + dureeBox.getSelectedItem();
            if (x == sonBox) return "Ambient sound. Currently " + oralSimple((String) sonBox.getSelectedItem());
            if (x == cercle) return "Timer. " + tempsOral();
            if (barre != null && x == barre.getChamp()) return "First name field";
            if (x instanceof JButton) {
                String txt = ((JButton) x).getText();
                if (txt != null && !txt.trim().isEmpty()) return boutonOral((JButton) x, txt);
            }
            if (x instanceof JLabel) {
                JLabel l = (JLabel) x;
                if (etatsVoix.contains(l)) return null;
                if (l.getParent() == cercle) return "Timer. " + tempsOral();
                String txt = l.getText();
                if (txt != null && !txt.trim().isEmpty() && txt.length() <= 80) return txt.trim();
                return l.getIcon() != null ? "Picture" : null;
            }
            if (x instanceof JTextPane) {
                String txt = ((JTextPane) x).getText();
                if (txt != null && !txt.trim().isEmpty()) return txt.trim();
            }
        }
        return null;
    }

    private String boutonOral(JButton b, String txt) {
        switch (txt) {
            case "Ajouter":               return "Add task button";
            case "Modifier":              return "Modify task button";
            case "Supprimer":             return "Delete task button";
            case "Marquer comme terminé": return "Mark as done button";
            case "Démarrer":              return "Start timer button";
            case "Pause":                 return "Pause timer button";
            case "Reprendre":             return "Resume timer button";
            case "Commencer":             return "Begin button. Opens your workspace";
            case "Start voice":           return "Start voice button. Turns the microphone on. Shortcut: Control M";
            case "Stop voice":            return "Stop voice button. Turns the microphone off. Shortcut: Control M";
            case "Start ASL":             return "Start ASL button. Turns the camera on to type ASL letters A to Z. Shortcut: Control G";
            case "Stop ASL":              return "Stop ASL button. Turns the camera off. Shortcut: Control G";
            case "Talkback: ON":          return "Talkback is on. Click to turn it off. Shortcut: Control T";
            case "Talkback: OFF":         return "Talkback is off. Click to turn it on. Shortcut: Control T";
            case "Réinitialiser":
                return (boutonTimer != null && b.getParent() == boutonTimer.getParent())
                        ? "Reset timer button" : "Reset the form button";
            default: break;
        }
        if (txt.startsWith("Thème")) return "Theme button. " + txt.replace("Thème", "Theme");
        return txt + " button";
    }

    private static String oralSimple(String s) {
        if (s == null) return "";
        if (s.equals(Task.TERMINE)) return "done";
        if (s.equals(Task.EN_COURS)) return "in progress";
        if (s.equals("Tous")) return "all tasks";
        if (s.equals("Silence")) return "silent";
        if (s.equals("Pluie douce")) return "soft rain";
        return s;
    }

    private String tempsOral() {
        int m = secondesRestantes / 60, sec = secondesRestantes % 60;
        boolean marche = minuteur != null && minuteur.isRunning();
        return m + " minutes " + sec + " seconds left" + (marche ? ", running" : "");
    }

    // ----- spoken numbers and dates -----

    /** "first" -> "one", "twenty sixth" -> "twenty six", ... */
    private static String cardinal(String w) {
        switch (w) {
            case "first":  return "one";
            case "second": return "two";
            case "third":  return "three";
            case "fifth":  return "five";
            case "eighth": return "eight";
            case "ninth":  return "nine";
            case "twelfth": return "twelve";
            default: break;
        }
        if (w.endsWith("ieth")) return w.substring(0, w.length() - 4) + "y";
        if (w.endsWith("th") && NOMBRES.containsKey(w.substring(0, w.length() - 2))) {
            return w.substring(0, w.length() - 2);
        }
        return w;
    }

    /** 0..99 from words ("seven", "twenty", "twenty six"); -1 if invalid. */
    private static int moinsDeCent(List<String> t) {
        if (t.isEmpty() || t.size() > 2) return -1;
        Integer a = NOMBRES.get(t.get(0));
        if (a == null) return -1;
        if (t.size() == 1) return a;
        Integer b = NOMBRES.get(t.get(1));
        if (b == null || a < 20 || b < 1 || b > 9) return -1;
        return a + b;
    }

    /** Numbers up to 99,999 ("two thousand twenty six"); -1 if invalid. */
    private static int nombre(List<String> t) {
        int k = t.indexOf("thousand");
        if (k < 0) return moinsDeCent(t);
        int gauche = moinsDeCent(t.subList(0, k));
        if (gauche < 1) return -1;
        int droite = (k + 1 == t.size()) ? 0 : moinsDeCent(t.subList(k + 1, t.size()));
        return droite < 0 ? -1 : gauche * 1000 + droite;
    }

    /** "twenty twenty six" -> 2026, "two thousand twenty six" -> 2026, "twenty six" -> 2026. */
    private static int annee(List<String> t) {
        int n = nombre(t);
        if (n >= 1000) return n;
        if (n >= 0) return 2000 + n;
        for (int k = 1; k < t.size(); k++) {
            int a = moinsDeCent(t.subList(0, k));
            int b = moinsDeCent(t.subList(k, t.size()));
            if (a >= 10 && b >= 0) return a * 100 + b;
        }
        return -1;
    }

    /** First number found in the words (digits or spoken); -1 if none. */
    private static int extraireNombre(List<String> mots) {
        List<String> groupe = new ArrayList<>();
        for (String w : mots) {
            String m = cardinal(w);
            if (NOMBRES.containsKey(m) || m.equals("thousand")) {
                groupe.add(m);
            } else if (w.matches("\\d{1,4}")) {
                return Integer.parseInt(w);
            } else if (!groupe.isEmpty()) {
                break;
            }
        }
        return groupe.isEmpty() ? -1 : nombre(groupe);
    }

    /** Understands "november twenty sixth twenty twenty six", "twenty sixth of november", "today", "tomorrow". */
    private static LocalDate dateParlee(String texte) {
        List<String> t = new ArrayList<>();
        for (String w : texte.toLowerCase().replaceAll("[^a-z0-9 ]", " ").trim().split("\\s+")) {
            if (w.isEmpty() || w.equals("the") || w.equals("of") || w.equals("and") || w.equals("on")) continue;
            t.add(cardinal(w));
        }
        LocalDate auj = LocalDate.now();
        if (t.size() == 1 && t.get(0).equals("today")) return auj;
        if (t.size() == 1 && t.get(0).equals("tomorrow")) return auj.plusDays(1);

        int idx = -1;
        for (int i = 0; i < t.size() && idx < 0; i++) if (MOIS.contains(t.get(i))) idx = i;
        if (idx < 0) return null;
        int mois = MOIS.indexOf(t.get(idx)) + 1;
        List<String> avant = t.subList(0, idx);
        List<String> apres = t.subList(idx + 1, t.size());

        int jour = -1, an = auj.getYear();
        if (!avant.isEmpty()) {                       // "twenty sixth of november [2026]"
            jour = moinsDeCent(avant);
            if (!apres.isEmpty()) an = annee(apres);
        } else {                                      // "november twenty sixth [2026]"
            int entier = moinsDeCent(apres);
            if (entier >= 1 && entier <= 31) {
                jour = entier;
            } else {
                for (int i = 1; i < apres.size() && jour < 0; i++) {
                    int j = moinsDeCent(apres.subList(0, i));
                    if (j < 1 || j > 31) continue;
                    int a = annee(apres.subList(i, apres.size()));
                    if (a > 0) { jour = j; an = a; }
                }
            }
        }
        if (jour < 1 || an < 1) return null;
        try {
            return LocalDate.of(an, mois, jour);
        } catch (java.time.DateTimeException e) {
            return null;
        }
    }

    // ================= Actions =================

    private void actionAjouter(ActionEvent e) {
        Task t = lireFormulaire();
        if (t == null) return;
        manager.ajouter(t);
        parler("Task added: " + t.getTitre() + ".");
        sauvegarder();
        rafraichirTable();
        reinitialiserChamps();
        titreField.requestFocusInWindow();
    }

    private void actionModifier(ActionEvent e) {
        int m = indexSelectionne();
        if (m < 0) {
            info("Sélectionnez d'abord une tâche dans le tableau.");
            return;
        }
        Task t = lireFormulaire();
        if (t == null) return;
        manager.modifier(m, t);
        parler("Task updated.");
        sauvegarder();
        rafraichirTable();
        selectionner(m);
    }

    private void actionSupprimer(ActionEvent e) {
        int m = indexSelectionne();
        if (m < 0) {
            info("Sélectionnez d'abord une tâche dans le tableau.");
            return;
        }
        int choix = JOptionPane.showConfirmDialog(this,
                "Supprimer la tâche « " + manager.get(m).getTitre() + " » ?",
                "Confirmation", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (choix != JOptionPane.YES_OPTION) return;
        manager.supprimer(m);
        parler("Task deleted.");
        sauvegarder();
        rafraichirTable();
        reinitialiserChamps();
    }

    private void actionTermine(ActionEvent e) {
        int m = indexSelectionne();
        if (m < 0) {
            info("Sélectionnez d'abord une tâche dans le tableau.");
            return;
        }

        // La célébration ne se déclenche que lors du premier passage à "Terminé".
        boolean etaitDejaTerminee = Task.TERMINE.equals(manager.get(m).getStatut());
        manager.marquerTermine(m);
        sauvegarder();
        rafraichirTable();
        selectionner(m);

        if (!etaitDejaTerminee) {
            afficherCelebration();
            parler("Task completed. Well done!");
        }
    }

    /** Affiche pic5 pendant un court instant et joue le son tada.wav. */
    private void afficherCelebration() {
        jouerSonTada();

        BufferedImage image = chargerImageAuto("/images/pic5");
        if (image == null) {
            System.err.println("Image de célébration introuvable : src/images/pic5.png (ou .jpg/.jpeg)");
            return;
        }

        int largeurMax = 480;
        int hauteurMax = 360;
        double facteur = Math.min(1.0, Math.min(
                (double) largeurMax / image.getWidth(),
                (double) hauteurMax / image.getHeight()));
        int largeur = Math.max(1, (int) (image.getWidth() * facteur));
        int hauteur = Math.max(1, (int) (image.getHeight() * facteur));
        Image imageRedimensionnee = image.getScaledInstance(largeur, hauteur, Image.SCALE_SMOOTH);

        JDialog fenetre = new JDialog(this);
        fenetre.setUndecorated(true);
        fenetre.setModal(false);
        fenetre.setAlwaysOnTop(true);
        fenetre.getContentPane().setBackground(Color.WHITE);
        fenetre.add(new JLabel(new ImageIcon(imageRedimensionnee)));
        fenetre.pack();
        fenetre.setLocationRelativeTo(this);
        fenetre.setVisible(true);

        // Ferme automatiquement la fenêtre après 2 secondes.
        new javax.swing.Timer(2000, ev -> {
            ((javax.swing.Timer) ev.getSource()).stop();
            fenetre.dispose();
        }).start();
    }

    /** Joue src/audio/tada.wav avec le gain maximal supporté par le système. */
    private void jouerSonTada() {
        try {
            InputStream in = TaskGUI.class.getResourceAsStream("/audio/tada.wav");
            if (in == null) {
                File f = new File("src/audio/tada.wav");
                if (!f.exists()) f = new File("audio/tada.wav");
                if (!f.exists()) {
                    System.err.println("Son introuvable : place tada.wav dans src/audio/");
                    return;
                }
                in = new java.io.FileInputStream(f);
            }

            try (InputStream src = new java.io.BufferedInputStream(in);
                 AudioInputStream audio = AudioSystem.getAudioInputStream(src)) {
                Clip clip = AudioSystem.getClip();
                clip.open(audio);

                // Monte le son au maximum permis par le périphérique audio.
                if (clip.isControlSupported(FloatControl.Type.MASTER_GAIN)) {
                    FloatControl volume = (FloatControl) clip.getControl(FloatControl.Type.MASTER_GAIN);
                    volume.setValue(volume.getMaximum());
                } else if (clip.isControlSupported(FloatControl.Type.VOLUME)) {
                    FloatControl volume = (FloatControl) clip.getControl(FloatControl.Type.VOLUME);
                    volume.setValue(volume.getMaximum());
                }

                clip.addLineListener(event -> {
                    if (event.getType() == javax.sound.sampled.LineEvent.Type.STOP) {
                        clip.close();
                    }
                });
                clip.start();
            }
        } catch (Exception ex) {
            System.err.println("Impossible de jouer tada.wav : " + ex.getMessage());
        }
    }

    private void reinitialiserChamps() {
        titreField.setText("");
        dateField.setText("");
        descriptionArea.setText("");
        statutBox.setSelectedIndex(0);
        marquerErreur(titreField, false);
        marquerErreur(dateField, false);
        table.clearSelection();
    }

    // ================= Thèmes =================

    private BoutonArrondi creerBoutonTheme() {
        BoutonArrondi b = new BoutonArrondi("Thème : " + THEMES[themeIndex].nom);
        b.setPreferredSize(new Dimension(200, 40));
        b.setToolTipText("Changer le thème de couleurs");
        b.addActionListener(e -> changerTheme());
        return b;
    }

    private void changerTheme() {
        themeIndex = (themeIndex + 1) % THEMES.length;
        appliquerTheme();
        parler("Theme: " + THEMES[themeIndex].nom + ".");
    }

    /**
     * Reconstruit l'interface avec les couleurs du thème actif.
     * Tout l'état (champs, sélection, recherche, minuteur) est conservé.
     */
    private void appliquerTheme() {
        // --- 1. sauvegarde de l'état ---
        String prenomSaisi = barre.getTexte();
        String titreFenetre = getTitle();
        String bienvenue = bienvenueLabel.getText();
        String fTitre = titreField.getText();
        String fDate = dateField.getText();
        String fDescription = descriptionArea.getText();
        int fStatut = statutBox.getSelectedIndex();
        String fRecherche = rechercheField.getText();
        int fFiltre = filtreBox.getSelectedIndex();
        int selection = indexSelectionne();
        String focus = tacheFocusLabel.getText();
        int idxDuree = dureeBox.getSelectedIndex();
        int idxSon = sonBox.getSelectedIndex();
        String texteTimer = boutonTimer.getText();
        int totalTimer = cercle.total;

        // --- 2. reconstruction avec le nouveau thème ---
        model.removeTableModelListener(table);
        THEMES[themeIndex].activer();
        pagesPanel.removeAll();
        boutonsMicro.clear();
        etatsVoix.clear();
        boutonsTalk.clear();
        boutonsSigne.clear();
        pagesPanel.add(creerAccueil(), "accueil");
        pagesPanel.add(creerEspaceTravail(), "travail");

        // --- 3. restauration de l'état (sans déclencher les écouteurs du minuteur) ---
        ignorerEvenements = true;
        dureeBox.setSelectedIndex(idxDuree);
        sonBox.setSelectedIndex(idxSon);
        ignorerEvenements = false;
        boutonTimer.setText(texteTimer);
        cercle.setTotal(totalTimer);
        cercle.setRestant(secondesRestantes);

        barre.setTexte(prenomSaisi);
        bienvenueLabel.setText(bienvenue);
        setTitle(titreFenetre);
        filtreBox.setSelectedIndex(fFiltre);
        rechercheField.setText(fRecherche);
        if (selection >= 0) selectionner(selection);
        titreField.setText(fTitre);
        dateField.setText(fDate);
        descriptionArea.setText(fDescription);
        statutBox.setSelectedIndex(fStatut);
        tacheFocusLabel.setText(focus);
        majBoutonsMicro();
        majBoutonsTalk();
        majBoutonsSigne();

        pages.show(pagesPanel, espaceOuvert ? "travail" : "accueil");
        pagesPanel.revalidate();
        pagesPanel.repaint();
    }

    // ================= Utilitaires =================

    private Task lireFormulaire() {
        String titre = titreField.getText().trim();
        LocalDate date = null;
        try {
            date = LocalDate.parse(dateField.getText().trim());
        } catch (DateTimeParseException ex) {
            date = null;
        }
        marquerErreur(titreField, titre.isEmpty());
        marquerErreur(dateField, date == null);
        if (titre.isEmpty()) {
            parler("The title is required.");
            JOptionPane.showMessageDialog(this, "Le titre est obligatoire.", "Titre manquant", JOptionPane.WARNING_MESSAGE);
            titreField.requestFocusInWindow();
            return null;
        }
        if (date == null) {
            parler("The date is not valid.");
            JOptionPane.showMessageDialog(this, "La date doit avoir le format AAAA-MM-JJ (ex. 2026-11-25).",
                    "Date invalide", JOptionPane.WARNING_MESSAGE);
            dateField.requestFocusInWindow();
            return null;
        }
        return new Task(titre, descriptionArea.getText().trim(), date, (String) statutBox.getSelectedItem());
    }

    private void info(String message) {
        parler("Please select a task in the table first.");
        JOptionPane.showMessageDialog(this, message, "Information", JOptionPane.INFORMATION_MESSAGE);
    }

    private int indexSelectionne() {
        int r = table.getSelectedRow();
        return r < 0 ? -1 : table.convertRowIndexToModel(r);
    }

    private void selectionner(int indexModele) {
        int v = table.convertRowIndexToView(indexModele);
        if (v >= 0) table.setRowSelectionInterval(v, v);
    }

    private void rafraichirTable() {
        model.setRowCount(0);
        for (Task t : manager.getTaches()) {
            model.addRow(new Object[]{t.getTitre(), t.getDescription(), t.getDateEcheance().toString(), t.getStatut()});
        }
        majCompteur();
    }

    private void appliquerFiltre() {
        String q = rechercheField.getText().trim();
        String statut = (String) filtreBox.getSelectedItem();
        ArrayList<RowFilter<Object, Object>> filtres = new ArrayList<>();
        if (!q.isEmpty()) filtres.add(RowFilter.regexFilter("(?i)" + Pattern.quote(q), 0, 3));
        if (!"Tous".equals(statut)) filtres.add(RowFilter.regexFilter("^" + Pattern.quote(statut) + "$", 3));
        sorter.setRowFilter(filtres.isEmpty() ? null : RowFilter.andFilter(filtres));
        majCompteur();
    }

    private void majCompteur() {
        int n = table.getRowCount();
        compteurLabel.setText(n + (n > 1 ? " tâches" : " tâche"));
    }

    private void sauvegarder() {
        try {
            manager.sauvegarder(FICHIER);
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this, "Sauvegarde impossible : " + ex.getMessage(),
                    "Erreur", JOptionPane.ERROR_MESSAGE);
        }
    }

    // ================= Composants personnalisés =================

    private static class BordureArrondie extends javax.swing.border.AbstractBorder {
        private static final long serialVersionUID = 1L;
        private final Color couleur;
        private final float epaisseur;

        BordureArrondie(Color couleur, float epaisseur) {
            this.couleur = couleur;
            this.epaisseur = epaisseur;
        }

        @Override
        public void paintBorder(Component c, Graphics g, int x, int y, int w, int h) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(couleur);
            g2.setStroke(new BasicStroke(epaisseur));
            g2.drawRoundRect(x + 1, y + 1, w - 3, h - 3, 16, 16);
            g2.dispose();
        }

        @Override
        public Insets getBorderInsets(Component c) { return new Insets(6, 10, 6, 10); }
    }

    private static class BoutonArrondi extends JButton {
        private static final long serialVersionUID = 1L;
        private Color fond = BOUTON;

        BoutonArrondi(String texte) {
            super(texte);
            setFont(new Font("SansSerif", Font.BOLD, 14));
            setForeground(Color.WHITE);
            setFocusPainted(false);
            setBorderPainted(false);
            setContentAreaFilled(false);
            setCursor(new Cursor(Cursor.HAND_CURSOR));
            setPreferredSize(new Dimension(120, 40));
            addMouseListener(new java.awt.event.MouseAdapter() {
                @Override public void mouseEntered(java.awt.event.MouseEvent e) { fond = BOUTON_SURVOL; repaint(); }
                @Override public void mouseExited(java.awt.event.MouseEvent e) { fond = BOUTON; repaint(); }
            });
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(fond);
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), 40, 40);
            g2.dispose();
            super.paintComponent(g);
        }
    }

    private static class BackgroundPanel extends JPanel {
        private static final long serialVersionUID = 1L;
        private final BufferedImage image;

        BackgroundPanel(String chemin) {
            BufferedImage img = FOND_THEME == null ? null : chargerImageAuto(FOND_THEME);
            if (img == null && DEGRADE_HAUT == null) img = chargerImage(chemin);
            image = img;
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            if (image == null && DEGRADE_HAUT != null) {
                Graphics2D d = (Graphics2D) g.create();
                d.setPaint(new GradientPaint(0, 0, DEGRADE_HAUT, 0, getHeight(), DEGRADE_BAS));
                d.fillRect(0, 0, getWidth(), getHeight());
                d.dispose();
                return;
            }
            Graphics2D g2 = (Graphics2D) g;
            if (image == null) {
                g2.setColor(new Color(0xFB, 0xEF, 0xC2));
                g2.fillRect(0, 0, getWidth(), getHeight());
                return;
            }
            g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            double s = Math.max((double) getWidth() / image.getWidth(), (double) getHeight() / image.getHeight());
            int w = (int) Math.round(image.getWidth() * s), h = (int) Math.round(image.getHeight() * s);
            g2.drawImage(image, (getWidth() - w) / 2, (getHeight() - h) / 2, w, h, null);
        }
    }

    private static class AmbianceSonore {
        private Clip clip;

        void demarrer(boolean pluie) {
            arreter();
            if (!pluie) return;
            try {
                InputStream in = TaskGUI.class.getResourceAsStream("/audio/soft_rain.wav");
                if (in == null) {
                    File f = new File("src/audio/soft_rain.wav");
                    if (!f.exists()) f = new File("audio/soft_rain.wav");
                    if (!f.exists()) return;
                    in = new java.io.FileInputStream(f);
                }
                try (InputStream src = new java.io.BufferedInputStream(in);
                     AudioInputStream audio = AudioSystem.getAudioInputStream(src)) {
                    clip = AudioSystem.getClip();
                    clip.open(audio);
                    clip.loop(Clip.LOOP_CONTINUOUSLY);
                }
            } catch (Exception ignoree) {
                arreter(); // pas de carte son : le minuteur continue en silence
            }
        }

        void arreter() {
            if (clip != null) {
                clip.stop();
                clip.close();
                clip = null;
            }
        }
    }

    private static class CercleTimer extends JPanel {
        private static final long serialVersionUID = 1L;
        private int total = DUREE_DEFAUT;
        private int restant = DUREE_DEFAUT;
        private final JLabel temps = new JLabel("25:00", SwingConstants.CENTER);

        CercleTimer() {
            setOpaque(false);
            setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
            setPreferredSize(new Dimension(170, 170));
            setMinimumSize(new Dimension(150, 150));
            temps.setFont(new Font("SansSerif", Font.BOLD, 32));
            temps.setForeground(TEXTE);
            temps.setAlignmentX(Component.CENTER_ALIGNMENT);
            add(Box.createVerticalGlue());
            add(temps);
            add(Box.createVerticalGlue());
        }

        void setTotal(int secondes) { total = Math.max(1, secondes); }

        void setRestant(int secondes) {
            restant = Math.max(0, secondes);
            temps.setText(String.format("%02d:%02d", restant / 60, restant % 60));
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int d = Math.min(getWidth(), getHeight()) - 18;
            int x = (getWidth() - d) / 2, y = (getHeight() - d) / 2;
            g2.setStroke(new BasicStroke(8, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.setColor(CERCLE_FOND);
            g2.drawOval(x + 4, y + 4, d - 8, d - 8);
            g2.setColor(ACCENT_ANNEAU);
            int arc = (int) Math.round(360.0 * restant / total);
            g2.drawArc(x + 4, y + 4, d - 8, d - 8, 90, arc);
            g2.dispose();
        }
    }

    private static class BarrePrenom extends JPanel {
        private static final long serialVersionUID = 1L;
        private static final String INDICATION = "Entre ton prénom (facultatif)...";
        private final JTextField champ = new JTextField(INDICATION);

        private Runnable aller;

        String getTexte() { return champ.getText(); }

        void preparerSaisie() {
            if (champ.getText().equals(INDICATION)) {
                champ.setText("");
                champ.setForeground(TEXTE);
            }
        }

        void ajouterTexte(String t) {
            String actuel = champ.getText();
            if (actuel.equals(INDICATION)) actuel = "";
            setTexte((actuel + " " + t).trim());
        }

        void focus() { champ.requestFocusInWindow(); }

        JTextField getChamp() { return champ; }

        void valider() { if (aller != null) aller.run(); }

        void setTexte(String t) {
            champ.setText(t);
            champ.setForeground(t.equals(INDICATION) ? PLACEHOLDER : TEXTE);
        }

        BarrePrenom(Consumer<String> surDemarrer) {
            setLayout(new BorderLayout(10, 0));
            setOpaque(false);
            setPreferredSize(new Dimension(520, 60));
            setMaximumSize(new Dimension(520, 60));
            setBorder(new EmptyBorder(9, 22, 9, 8));

            champ.setFont(new Font("SansSerif", Font.PLAIN, 15));
            champ.setForeground(PLACEHOLDER);
            champ.setBorder(null);
            champ.setOpaque(false);
            champ.addFocusListener(new java.awt.event.FocusAdapter() {
                @Override public void focusGained(java.awt.event.FocusEvent e) {
                    if (champ.getText().equals(INDICATION)) { champ.setText(""); champ.setForeground(TEXTE); }
                }
                @Override public void focusLost(java.awt.event.FocusEvent e) {
                    if (champ.getText().isEmpty()) { champ.setForeground(PLACEHOLDER); champ.setText(INDICATION); }
                }
            });

            BoutonArrondi commencer = new BoutonArrondi("Commencer");
            commencer.setPreferredSize(new Dimension(145, 40));
            Runnable go = () -> {
                String t = champ.getText().trim();
                surDemarrer.accept(t.isEmpty() || t.equals(INDICATION) ? "toi" : t);
            };
            aller = go;
            commencer.addActionListener(e -> go.run());
            champ.addActionListener(e -> go.run());
            add(champ, BorderLayout.CENTER);
            add(commencer, BorderLayout.EAST);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(new Color(42, 69, 54, 30));
            g2.fillRoundRect(2, 5, getWidth() - 4, getHeight() - 7, 50, 50);
            g2.setColor(new Color(255, 255, 255, 250));
            g2.fillRoundRect(0, 0, getWidth() - 4, getHeight() - 8, 50, 50);
            g2.dispose();
            super.paintComponent(g);
        }
    }

    private static class CarteFonction extends JPanel {
        private static final long serialVersionUID = 1L;

        CarteFonction(String cheminIcone, Color accent, String titre, String description) {
            setLayout(new BorderLayout());
            setOpaque(false);

            JPanel contenu = new JPanel();
            contenu.setLayout(new BoxLayout(contenu, BoxLayout.Y_AXIS));
            contenu.setOpaque(false);
            contenu.setBorder(new EmptyBorder(30, 18, 12, 18));

            JLabel t = new JLabel(titre);
            t.setFont(new Font("SansSerif", Font.BOLD, 18));
            t.setForeground(TEXTE);
            t.setAlignmentX(Component.CENTER_ALIGNMENT);

            JTextPane desc = new JTextPane();
            desc.setText(description);
            desc.setFont(new Font("SansSerif", Font.PLAIN, 14));
            desc.setForeground(TEXTE_DISCRET);
            desc.setEditable(false);
            desc.setFocusable(false);
            desc.setOpaque(false);
            desc.setBorder(null);
            StyledDocument doc = desc.getStyledDocument();
            SimpleAttributeSet centre = new SimpleAttributeSet();
            StyleConstants.setAlignment(centre, StyleConstants.ALIGN_CENTER);
            doc.setParagraphAttributes(0, doc.getLength(), centre, false);

            contenu.add(t);
            contenu.add(Box.createRigidArea(new Dimension(0, 8)));
            contenu.add(desc);

            JPanel corps = new JPanel(new BorderLayout()) {
                private static final long serialVersionUID = 1L;
                @Override protected void paintComponent(Graphics g) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    int w = getWidth(), h = getHeight(), arc = 22;
                    g2.setColor(new Color(42, 69, 54, 28));
                    g2.fillRoundRect(2, 4, w - 4, h - 4, arc, arc);
                    g2.setColor(new Color(255, 254, 250, 250));
                    g2.fillRoundRect(0, 0, w - 4, h - 6, arc, arc);
                    g2.setClip(new java.awt.geom.RoundRectangle2D.Float(0, 0, w - 4, h - 6, arc, arc));
                    g2.setColor(accent);
                    g2.fillRect(0, 0, w - 4, 7);
                    g2.dispose();
                }
            };
            corps.setOpaque(false);
            corps.add(contenu, BorderLayout.CENTER);

            JLabel icone = new JLabel();
            ImageIcon ic = chargerIconeRatio(cheminIcone, 60);
            if (ic != null) icone.setIcon(ic);

            JLayeredPane couches = new JLayeredPane() {
                private static final long serialVersionUID = 1L;
                @Override public void doLayout() {
                    int w = getWidth(), h = getHeight();
                    for (Component c : getComponents()) {
                        if (c instanceof JLabel) c.setBounds((w - 60) / 2, 0, 60, 60);
                        else c.setBounds(0, 24, w, h - 24);
                    }
                }
            };
            couches.add(corps, JLayeredPane.DEFAULT_LAYER);
            couches.add(icone, JLayeredPane.PALETTE_LAYER);
            add(couches, BorderLayout.CENTER);
        }
    }

    // ================= Thèmes : décor et palettes =================

    private static Color c(int rgb) {
        return rgb < 0 ? null : new Color(rgb);
    }

    /** Une palette de couleurs complète. activer() la rend active pour toute l'application. */
    private static final class Theme {
        final String nom;
        final Color texte, texteDiscret, bouton, boutonSurvol, accentTaches, accentMinuteur, accentAnneau,
                champ, ligneEnCours, ligneTermine, ligneChoix, carteFond, carteBord, grille, cercleFond,
                enteteTable, degradeHaut, degradeBas;
        final String fond;   // image de fond (sans extension) ou null

        Theme(String nom, int texte, int texteDiscret, int bouton, int boutonSurvol,
              int accentTaches, int accentMinuteur, int accentAnneau, int champ,
              int ligneEnCours, int ligneTermine, int ligneChoix,
              int carteFond, int carteBord, int grille, int cercleFond,
              int enteteTable, int degradeHaut, int degradeBas, String fond) {
            this.nom = nom;
            this.texte = c(texte);
            this.texteDiscret = c(texteDiscret);
            this.bouton = c(bouton);
            this.boutonSurvol = c(boutonSurvol);
            this.accentTaches = c(accentTaches);
            this.accentMinuteur = c(accentMinuteur);
            this.accentAnneau = c(accentAnneau);
            this.champ = c(champ);
            this.ligneEnCours = c(ligneEnCours);
            this.ligneTermine = c(ligneTermine);
            this.ligneChoix = c(ligneChoix);
            this.carteFond = c(carteFond);
            this.carteBord = c(carteBord);
            this.grille = c(grille);
            this.cercleFond = c(cercleFond);
            this.enteteTable = c(enteteTable);
            this.degradeHaut = c(degradeHaut);
            this.degradeBas = c(degradeBas);
            this.fond = fond;
        }

        void activer() {
            TEXTE = texte;
            TEXTE_DISCRET = texteDiscret;
            BOUTON = bouton;
            BOUTON_SURVOL = boutonSurvol;
            ACCENT_TACHES = accentTaches;
            ACCENT_MINUTEUR = accentMinuteur;
            ACCENT_ANNEAU = accentAnneau;
            CHAMP = champ;
            LIGNE_EN_COURS = ligneEnCours;
            LIGNE_TERMINE = ligneTermine;
            LIGNE_CHOIX = ligneChoix;
            CARTE_FOND = carteFond;
            CARTE_BORD = carteBord;
            GRILLE = grille;
            CERCLE_FOND = cercleFond;
            ENTETE_TABLE = enteteTable;
            DEGRADE_HAUT = degradeHaut;
            DEGRADE_BAS = degradeBas;
            FOND_THEME = fond;
        }
    }

    // ================= Images =================

    private static BufferedImage chargerImage(String chemin) {
        try {
            URL url = TaskGUI.class.getResource(chemin);
            if (url != null) return ImageIO.read(url);
            File f = new File(chemin.substring(1));
            if (f.exists()) return ImageIO.read(f);
            f = new File("src" + chemin);
            if (f.exists()) return ImageIO.read(f);
        } catch (IOException ignoree) {
            // image absente : on utilise l'affichage de secours
        }
        return null;
    }

    /** Cherche base + .png, .jpg ou .jpeg (ex. "/images/pic1" -> pic1.jpg). */
    private static BufferedImage chargerImageAuto(String base) {
        for (String ext : new String[]{".png", ".jpg", ".jpeg"}) {
            BufferedImage img = chargerImage(base + ext);
            if (img != null) return img;
        }
        return null;
    }

    private static ImageIcon chargerIconeRatio(String chemin, int hauteur) {
        BufferedImage src = chargerImage(chemin);
        if (src == null) return null;
        int largeur = Math.max(1, (int) Math.round((double) src.getWidth() * hauteur / src.getHeight()));
        BufferedImage r = new BufferedImage(largeur, hauteur, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = r.createGraphics();
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g2.drawImage(src, 0, 0, largeur, hauteur, null);
        g2.dispose();
        return new ImageIcon(r);
    }

    private static ImageIcon chargerIconeVisible(String chemin, int hauteur) {
        BufferedImage src = chargerImage(chemin);
        if (src == null) return null;
        int minX = src.getWidth(), minY = src.getHeight(), maxX = -1, maxY = -1;
        for (int y = 0; y < src.getHeight(); y++) {
            for (int x = 0; x < src.getWidth(); x++) {
                if ((src.getRGB(x, y) >>> 24) > 16) {
                    minX = Math.min(minX, x); minY = Math.min(minY, y);
                    maxX = Math.max(maxX, x); maxY = Math.max(maxY, y);
                }
            }
        }
        BufferedImage visible = (maxX < minX || maxY < minY) ? src
                : src.getSubimage(minX, minY, maxX - minX + 1, maxY - minY + 1);
        int largeur = Math.max(1, (int) Math.round((double) visible.getWidth() * hauteur / visible.getHeight()));
        BufferedImage r = new BufferedImage(largeur, hauteur, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = r.createGraphics();
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g2.drawImage(visible, 0, 0, largeur, hauteur, null);
        g2.dispose();
        return new ImageIcon(r);
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new TaskGUI().setVisible(true));
    }
}