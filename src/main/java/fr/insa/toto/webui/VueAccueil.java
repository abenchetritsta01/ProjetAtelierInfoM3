/*
Copyright 2000- Francois de Bertrand de Beuvron

This file is part of CoursBeuvron.

CoursBeuvron is free software: you can redistribute it and/or modify
it under the terms of the GNU General Public License as published by
the Free Software Foundation, either version 3 of the License, or
(at your option) any later version.

CoursBeuvron is distributed in the hope that it will be useful,
but WITHOUT ANY WARRANTY; without even the implied warranty of
MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
GNU General Public License for more details.

You should have received a copy of the GNU General Public License
along with CoursBeuvron.  If not, see <http://www.gnu.org/licenses/>.
 */
package fr.insa.toto.webui;

/**
 *
 * @author halla
 */
import com.vaadin.flow.component.Key;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.datepicker.DatePicker;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.component.orderedlayout.FlexLayout;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.tabs.Tab;
import com.vaadin.flow.component.tabs.Tabs;
import com.vaadin.flow.component.textfield.PasswordField;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.server.VaadinSession;
import fr.insa.beuvron.utils.database.ConnectionPool;
import fr.insa.toto.fiabilite.AnalyseFiabilite;
import fr.insa.toto.fiabilite.EvenementMachine;
import fr.insa.toto.fiabilite.ResultatFiabilite;
import fr.insa.toto.fiabilite.TypeEvenement;
import fr.insa.toto.model.Atelier;
import fr.insa.toto.model.EtatMachine;
import fr.insa.toto.model.EtatOperateur;
import fr.insa.toto.model.Gamme;
import fr.insa.toto.model.Machine;
import fr.insa.toto.model.Operateur;
import fr.insa.toto.model.Operation;
import fr.insa.toto.model.Produit;
import fr.insa.toto.model.StatistiquesAtelier;
import fr.insa.toto.recherches.Recherches;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;
import fr.insa.toto.fiabilite.EvenementMachine;
import fr.insa.toto.fiabilite.TypeEvenement;

public class VueAccueil extends VerticalLayout {

    private static final String MOT_DE_PASSE_ADMIN = "admin";
    private static final String SESSION_KEY_ADMIN = "adminConnecte";

    private final Atelier atelier;

    private final H2 titre = new H2();
    private final Span sousTitreAdresse = new Span();

    // Compteurs contenu de l'atelier
    private final Span nbProduits = new Span("0");
    private final Span nbGammes = new Span("0");
    private final Span nbOperations = new Span("0");
    private final Span nbMachines = new Span("0");
    private final Span nbPostes = new Span("0");
    private final Span nbOperateurs = new Span("0");

    // Cartes StatistiquesAtelier
    private final Span statDisponibles = new Span("0");
    private final Span statOccupees = new Span("0");
    private final Span statEnPanne = new Span("0");
    private final Span statEnMaintenance = new Span("0");
    private final Span statOperateursDispo = new Span("0");
    private final Span statTauxOp = new Span("0 %");

    // Bloc paramètres de l'atelier (dans l'onglet Tableau de bord uniquement)
    private final TextField champNom = new TextField("Nom de l'atelier");
    private final TextField champAdresse = new TextField("Adresse");
    private final VerticalLayout blocParametres = new VerticalLayout();

    // Données chargées pour les 4 recherches
    private List<Machine> toutesMachines = new ArrayList<>();
    private List<Operation> toutesOperations = new ArrayList<>();
    private List<Produit> tousProduits = new ArrayList<>();
    private List<Gamme> toutesGammes = new ArrayList<>();

    // Composants des 4 recherches
    private final ComboBox<Produit> cbProduit = new ComboBox<>("Produit (meilleures gammes)");
    private final Span resGammeMoinsChere = new Span("Sélectionnez un produit.");
    private final Span resGammePlusRapide = new Span("Sélectionnez un produit.");

    private final ComboBox<Machine> cbMachineSource = new ComboBox<>("Machine à remplacer");
    private final Span resRemplacements = new Span("Sélectionnez une machine.");

    private final Grid<Machine> gridCritiques = new Grid<>(Machine.class, false);

    // Historique des machines chargé depuis la BDD.
    private final Map<String, TreeMap<LocalDateTime, Boolean>> historique = new HashMap<>();
    private final Span bilan = new Span();

    // Composants Fiabilité
    private final DatePicker dpDebut = new DatePicker("Date de début");
    private final DatePicker dpFin = new DatePicker("Date de fin");
    private final Grid<ResultatFiabilite> gridFiabilite = new Grid<>(ResultatFiabilite.class, false);

    public VueAccueil(Atelier atelier) {
        this.atelier = atelier;
        setSizeFull();
        setPadding(true);
        setSpacing(true);

        // Titre en grand tout en haut
        titre.getStyle().set("margin", "0");
        sousTitreAdresse.getStyle()
                .set("color", "var(--lumo-secondary-text-color)")
                .set("font-size", "0.95rem");

        VerticalLayout entete = new VerticalLayout(titre, sousTitreAdresse);
        entete.setPadding(false);
        entete.setSpacing(false);

        // Bloc de modification de l'atelier (masqué en lecture seule)
        H3 titreParams = new H3("Paramètres de l'atelier");
        titreParams.getStyle().set("margin", "0");

        champNom.setValue(atelier.getNom() != null ? atelier.getNom() : "");
        champNom.setWidth("260px");
        champAdresse.setValue(atelier.getAdresse() != null ? atelier.getAdresse() : "");
        champAdresse.setWidth("360px");

        Button btnEnregistrer = new Button("Enregistrer", e -> enregistrerAtelier());
        btnEnregistrer.addThemeVariants(ButtonVariant.LUMO_PRIMARY);

        HorizontalLayout ligneParams = new HorizontalLayout(champNom, champAdresse, btnEnregistrer);
        ligneParams.setDefaultVerticalComponentAlignment(Alignment.END);
        ligneParams.setWidthFull();

        blocParametres.add(titreParams, ligneParams);
        blocParametres.setPadding(true);
        blocParametres.setSpacing(true);
        blocParametres.setWidthFull();
        blocParametres.getStyle()
                .set("background-color", "#F5F5F5")
                .set("border", "1px solid #E0E0E0")
                .set("border-radius", "6px");

        // 3 onglets
        Tab tabApercu = new Tab("Tableau de bord");
        Tab tabAnalyses = new Tab("Analyses & Recherches");
        Tab tabFiabilite = new Tab("Fiabilité");
        Tabs tabs = new Tabs(tabApercu, tabAnalyses, tabFiabilite);
        tabs.setWidthFull();

        // Onglet 1 : Paramètres + cubes Contenu + cubes État en temps réel
        VerticalLayout contenuApercu = new VerticalLayout();
        contenuApercu.setPadding(false);
        contenuApercu.setSpacing(true);
        contenuApercu.setWidthFull();

        H3 titreContenu = new H3("Contenu de l'atelier");
        titreContenu.getStyle().set("margin", "12px 0 4px 0");

        FlexLayout cartesContenu = new FlexLayout();
        cartesContenu.setFlexWrap(FlexLayout.FlexWrap.WRAP);
        cartesContenu.setWidthFull();
        cartesContenu.getStyle().set("gap", "16px");
        cartesContenu.add(
                creerCarte("Produits", nbProduits),
                creerCarte("Gammes", nbGammes),
                creerCarte("Opérations", nbOperations),
                creerCarte("Machines", nbMachines),
                creerCarte("Postes", nbPostes),
                creerCarte("Opérateurs", nbOperateurs)
        );

        H3 titreStats = new H3("État en temps réel");
        titreStats.getStyle().set("margin", "16px 0 4px 0");

        FlexLayout cartesStats = new FlexLayout();
        cartesStats.setFlexWrap(FlexLayout.FlexWrap.WRAP);
        cartesStats.setWidthFull();
        cartesStats.getStyle().set("gap", "16px");
        cartesStats.add(
                creerCarte("Machines disponibles", statDisponibles),
                creerCarte("Machines occupées", statOccupees),
                creerCarte("En panne", statEnPanne),
                creerCarte("En maintenance", statEnMaintenance),
                creerCarte("Opérateurs disponibles", statOperateursDispo),
                creerCarte("Taux opérationnel", statTauxOp)
        );

        contenuApercu.add(blocParametres, titreContenu, cartesContenu, titreStats, cartesStats);

        // Onglet 2 : les 4 recherches
        VerticalLayout contenuAnalyses = construireBlocRecherches();
        contenuAnalyses.setVisible(false);

        // Onglet 3 : Fiabilité des machines
        VerticalLayout contenuFiabilite = construireBlocFiabilite();
        contenuFiabilite.setVisible(false);

        tabs.addSelectedChangeListener(e -> {
            Tab selection = e.getSelectedTab();
            contenuApercu.setVisible(selection.equals(tabApercu));
            contenuAnalyses.setVisible(selection.equals(tabAnalyses));
            contenuFiabilite.setVisible(selection.equals(tabFiabilite));
            if (selection.equals(tabFiabilite)) {
                calculerFiabilite();
            }
        });

        add(entete, tabs, contenuApercu, contenuAnalyses, contenuFiabilite);
        rafraichir();
    }

    private VerticalLayout construireBlocRecherches() {
        cbProduit.setItemLabelGenerator(p -> p.getCodeProduit() + " - " + p.getDproduit());
        cbProduit.setWidthFull();
        cbProduit.setClearButtonVisible(true);
        cbProduit.addValueChangeListener(e -> mettreAJourMeilleuresGammes(e.getValue()));

        VerticalLayout blocGammes = new VerticalLayout(cbProduit, resGammeMoinsChere, resGammePlusRapide);
        blocGammes.setPadding(true);
        blocGammes.setSpacing(false);
        blocGammes.getStyle()
                .set("background-color", "#F5F5F5")
                .set("border", "1px solid #E0E0E0")
                .set("border-radius", "6px")
                .set("gap", "8px");

        cbMachineSource.setItemLabelGenerator(m -> m.getRefMachine() + " - " + m.getdMachine() + " (" + m.getType() + ")");
        cbMachineSource.setWidthFull();
        cbMachineSource.setClearButtonVisible(true);
        cbMachineSource.addValueChangeListener(e -> mettreAJourRemplacements(e.getValue()));

        VerticalLayout blocRemplacement = new VerticalLayout(cbMachineSource, resRemplacements);
        blocRemplacement.setPadding(true);
        blocRemplacement.setSpacing(false);
        blocRemplacement.getStyle()
                .set("background-color", "#F5F5F5")
                .set("border", "1px solid #E0E0E0")
                .set("border-radius", "6px")
                .set("gap", "8px");

        HorizontalLayout ligneAnalyses = new HorizontalLayout(blocGammes, blocRemplacement);
        ligneAnalyses.setWidthFull();
        ligneAnalyses.setFlexGrow(1, blocGammes, blocRemplacement);

        H3 titreCritiques = new H3("Machines critiques");
        titreCritiques.getStyle().set("margin", "12px 0 0 0");
        Span descCritiques = new Span("Seul exemplaire d'un type utilisé par une opération.");
        descCritiques.getStyle().set("color", "var(--lumo-secondary-text-color)").set("font-size", "0.9rem");

        gridCritiques.addColumn(Machine::getRefMachine).setHeader("Référence").setSortable(true);
        gridCritiques.addColumn(Machine::getdMachine).setHeader("Désignation").setSortable(true);
        gridCritiques.addColumn(Machine::getType).setHeader("Type").setSortable(true);
        gridCritiques.addColumn(Machine::getEtat).setHeader("État").setSortable(true);
        gridCritiques.setAllRowsVisible(true);
        gridCritiques.setWidthFull();

        VerticalLayout container = new VerticalLayout(ligneAnalyses, titreCritiques, descCritiques, gridCritiques);
        container.setPadding(false);
        container.setSpacing(true);
        container.setWidthFull();
        return container;
    }

    private VerticalLayout construireBlocFiabilite() {
        H3 titreFiab = new H3("Analyse de fiabilité des machines");
        titreFiab.getStyle().set("margin", "12px 0 0 0");

        Span info = new Span("Suivi des machines de 6 h à 20 h, enregistré en BDD.");
        info.getStyle().set("color", "var(--lumo-secondary-text-color)").set("font-size", "0.9rem");

        LocalDate aujourdHui = LocalDate.now();
        dpDebut.setValue(aujourdHui.withDayOfMonth(1));
        dpFin.setValue(aujourdHui);

        Button btnCalculer = new Button("Calculer", e -> calculerFiabilite());
        btnCalculer.addThemeVariants(ButtonVariant.LUMO_PRIMARY);

        HorizontalLayout filtres = new HorizontalLayout(dpDebut, dpFin, btnCalculer);
        filtres.setDefaultVerticalComponentAlignment(Alignment.END);

        gridFiabilite.addColumn(ResultatFiabilite::getRefMachine).setHeader("Référence machine").setSortable(true);
        gridFiabilite.addColumn(ResultatFiabilite::getMinutesArret).setHeader("Minutes d'arrêt").setSortable(true);
        gridFiabilite.addColumn(r -> String.format("%.2f %%", r.getFiabilite() * 100.0))
                .setHeader("Fiabilité")
                .setSortable(true);
        gridFiabilite.setAllRowsVisible(true);
        gridFiabilite.setWidthFull();

        VerticalLayout container = new VerticalLayout(titreFiab, info, filtres, bilan, gridFiabilite);
        container.setPadding(false);
        container.setSpacing(true);
        container.setWidthFull();
        return container;
    }

    // Conserver les fractions de minute pour les arrêts courts.
    private static long millisecondesOuvertes(LocalDateTime debut, LocalDateTime fin) {
        long total = 0;
        for (LocalDate jour = debut.toLocalDate(); !jour.isAfter(fin.toLocalDate()); jour = jour.plusDays(1)) {
            LocalDateTime a = jour.atTime(AnalyseFiabilite.OUVERTURE);
            LocalDateTime b = jour.atTime(AnalyseFiabilite.FERMETURE);
            if (a.isBefore(debut)) a = debut;
            if (b.isAfter(fin)) b = fin;
            if (a.isBefore(b)) total += Duration.between(a, b).toMillis();
        }
        return total;
    }

    private void calculerFiabilite() {
        LocalDate debut = dpDebut.getValue();
        LocalDate fin = dpFin.getValue();
        gridFiabilite.setItems(List.<ResultatFiabilite>of());
        if (debut == null || fin == null || fin.isBefore(debut)) {
            bilan.setText("Sélectionnez une période valide.");
            return;
        }
        try (Connection con = ConnectionPool.getConnection()) {
            historique.clear();

            for (EvenementMachine e : EvenementMachine.findAll(con)) {
                historique.computeIfAbsent(e.getRefMachine(),
                        ref -> new TreeMap<>())
                        .put(e.getDateHeure(),
                             e.getType() == TypeEvenement.ARRET);
            }
        } catch (SQLException ex) {
            bilan.setText("Erreur BDD : " + ex.getMessage());
            return;
        }
        LocalDateTime maintenant = LocalDateTime.now();
        LocalDateTime limite = fin.atTime(AnalyseFiabilite.FERMETURE);
        if (limite.isAfter(maintenant)) limite = maintenant;
        List<ResultatFiabilite> res = new ArrayList<>();
        for (Machine m : toutesMachines) {
            var etats = historique.get(m.getRefMachine());
            if (etats == null) continue;
            LocalDateTime depuis = debut.atTime(AnalyseFiabilite.OUVERTURE);
            if (depuis.isBefore(etats.firstKey())) depuis = etats.firstKey();
            if (!depuis.isBefore(limite)) continue;
            long total = millisecondesOuvertes(depuis, limite);
            if (total == 0) continue;
            long arret = 0;
            for (var entree : etats.entrySet()) {
                if (!entree.getValue() || !entree.getKey().isBefore(limite)) continue;
                LocalDateTime a = entree.getKey().isBefore(depuis) ? depuis : entree.getKey();
                LocalDateTime b = etats.higherKey(entree.getKey());
                if (b == null || b.isAfter(limite)) b = limite;
                if (a.isBefore(b)) arret += millisecondesOuvertes(a, b);
            }
            res.add(new ResultatFiabilite(m.getRefMachine(), arret / 60000, 1.0 - (double) arret / total));
        }
        AnalyseFiabilite.trierParFiabiliteDecroissante(res);
        gridFiabilite.setItems(res);
        bilan.setText(res.isEmpty() ? "Fiabilité indisponible : aucune durée observée sur cette période."
                : "Estimation sur le temps observé en BDD. Arrêts affichés en minutes entières.");
    }

    private void mettreAJourMeilleuresGammes(Produit produit) {
        if (produit == null) {
            resGammeMoinsChere.setText("Sélectionnez un produit.");
            resGammePlusRapide.setText("Sélectionnez un produit.");
            return;
        }
        Gamme moinsChere = Recherches.gammeMoinsChere(produit, toutesGammes);
        Gamme plusRapide = Recherches.gammePlusRapide(produit, toutesGammes);

        resGammeMoinsChere.setText(moinsChere != null
                ? String.format("Moins chère : %s (%.2f €)", moinsChere.getRefGamme(), moinsChere.coutGamme())
                : "Moins chère : aucune gamme disponible.");

        resGammePlusRapide.setText(plusRapide != null
                ? String.format("Plus rapide : %s (%.2f h)", plusRapide.getRefGamme(), plusRapide.dureeGamme())
                : "Plus rapide : aucune gamme disponible.");
    }

    private void mettreAJourRemplacements(Machine source) {
        if (source == null) {
            resRemplacements.setText("Sélectionnez une machine.");
            return;
        }
        List<Machine> remplacements = Recherches.machinesRemplacement(source, toutesMachines);
        if (remplacements.isEmpty()) {
            resRemplacements.setText("Aucune autre machine disponible du type « " + source.getType() + " ».");
        } else {
            String liste = remplacements.stream()
                    .map(m -> m.getRefMachine() + " (" + m.getdMachine() + ")")
                    .collect(Collectors.joining(", "));
            resRemplacements.setText("Remplacement(s) disponible(s) : " + liste);
        }
    }

    public void setLectureSeule(boolean lectureSeule) {
        if (lectureSeule) {
            blocParametres.setVisible(false);
            return;
        }

        Boolean estConnecte = (Boolean) VaadinSession.getCurrent().getAttribute(SESSION_KEY_ADMIN);
        if (Boolean.TRUE.equals(estConnecte)) {
            blocParametres.setVisible(true);
            return;
        }

        // Tant que le mot de passe n'est pas validé, le bloc reste masqué
        blocParametres.setVisible(false);
        demanderMotDePasseAdmin();
    }

    private void demanderMotDePasseAdmin() {
        Dialog dialog = new Dialog();
        dialog.setHeaderTitle("Accès Administrateur");
        dialog.setCloseOnOutsideClick(false);
        dialog.setCloseOnEsc(false);

        PasswordField champMdp = new PasswordField("Mot de passe");
        champMdp.setPlaceholder("Entrez le mot de passe admin");
        champMdp.setRevealButtonVisible(true);
        champMdp.setWidthFull();

        Runnable verifier = () -> {
            if (MOT_DE_PASSE_ADMIN.equals(champMdp.getValue())) {
                VaadinSession.getCurrent().setAttribute(SESSION_KEY_ADMIN, true);
                blocParametres.setVisible(true);
                dialog.close();
                Notification.show("Mode administrateur activé.");
            } else {
                champMdp.clear();
                champMdp.setInvalid(true);
                champMdp.setErrorMessage("Mot de passe incorrect");
                Notification.show("Accès refusé", 2500, Notification.Position.MIDDLE)
                        .addThemeVariants(NotificationVariant.LUMO_ERROR);
            }
        };

        Button btnValider = new Button("Valider", e -> verifier.run());
        btnValider.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        champMdp.addKeyPressListener(Key.ENTER, e -> verifier.run());

        Button btnAnnuler = new Button("Annuler", e -> {
            blocParametres.setVisible(false);
            dialog.close();
        });

        dialog.add(champMdp);
        dialog.getFooter().add(btnAnnuler, btnValider);
        dialog.open();
    }

    private void enregistrerAtelier() {
        try {
            atelier.setNom(champNom.getValue());
            atelier.setAdresse(champAdresse.getValue());
        } catch (IllegalArgumentException ex) {
            Notification.show(ex.getMessage(), 4000, Notification.Position.MIDDLE);
            return;
        }

        try (Connection con = ConnectionPool.getConnection()) {
            atelier.updateInDB(con);
            titre.setText(atelier.getNom());
            sousTitreAdresse.setText(atelier.getAdresse());
            Notification.show("Paramètres de l'atelier mis à jour.");
        } catch (SQLException ex) {
            Notification.show("Erreur BDD : " + ex.getMessage(), 5000, Notification.Position.MIDDLE);
        }
    }

    private Div creerCarte(String label, Span valeur) {
        Div carte = new Div();
        carte.getStyle()
                .set("background-color", "#F5F5F5")
                .set("border", "1px solid #E0E0E0")
                .set("border-radius", "6px")
                .set("padding", "20px 28px")
                .set("min-width", "160px");

        valeur.getStyle()
                .set("display", "block")
                .set("font-size", "2rem")
                .set("font-weight", "700")
                .set("line-height", "1.1");

        Span texte = new Span(label);
        texte.getStyle()
                .set("display", "block")
                .set("font-size", "0.95rem")
                .set("margin-top", "4px");

        carte.add(valeur, texte);
        return carte;
    }

    public void rafraichir() {
        titre.setText(atelier.getNom());
        sousTitreAdresse.setText(atelier.getAdresse() != null ? atelier.getAdresse() : "");
        champNom.setValue(atelier.getNom() != null ? atelier.getNom() : "");
        champAdresse.setValue(atelier.getAdresse() != null ? atelier.getAdresse() : "");

        try (Connection con = ConnectionPool.getConnection()) {
            nbProduits.setText(String.valueOf(compterTable(con, "Produit")));
            nbGammes.setText(String.valueOf(compterTable(con, "Gamme")));
            nbOperations.setText(String.valueOf(compterTable(con, "Operation")));
            nbMachines.setText(String.valueOf(compterTable(con, "Machine")));
            nbPostes.setText(String.valueOf(compterTable(con, "Poste")));
            nbOperateurs.setText(String.valueOf(compterTable(con, "Operateur")));

            toutesMachines = chargerMachines(con);
            List<Operateur> operateurs = chargerOperateurs(con);
            toutesOperations = chargerOperations(con);
            tousProduits = chargerProduits(con);
            toutesGammes = chargerGammes(con);

            StatistiquesAtelier stats = StatistiquesAtelier.calculer(toutesMachines, operateurs);
            statDisponibles.setText(String.valueOf(stats.disponibles()));
            statOccupees.setText(String.valueOf(stats.occupees()));
            statEnPanne.setText(String.valueOf(stats.enPanne()));
            statEnMaintenance.setText(String.valueOf(stats.enMaintenance()));
            statOperateursDispo.setText(String.valueOf(stats.operateursDisponibles()));
            statTauxOp.setText(String.format("%.1f %%", stats.tauxOperationnel()));

            // Mise à jour des 4 recherches
            Produit pSel = cbProduit.getValue();
            cbProduit.setItems(tousProduits);
            if (pSel != null) {
                tousProduits.stream()
                        .filter(p -> p.getCodeProduit().equalsIgnoreCase(pSel.getCodeProduit()))
                        .findFirst()
                        .ifPresent(cbProduit::setValue);
            }
            mettreAJourMeilleuresGammes(cbProduit.getValue());

            Machine mSel = cbMachineSource.getValue();
            cbMachineSource.setItems(toutesMachines);
            if (mSel != null) {
                toutesMachines.stream()
                        .filter(m -> m.getRefMachine().equalsIgnoreCase(mSel.getRefMachine()))
                        .findFirst()
                        .ifPresent(cbMachineSource::setValue);
            }
            mettreAJourRemplacements(cbMachineSource.getValue());

            gridCritiques.setItems(Recherches.machinesCritiques(toutesMachines, toutesOperations));
            calculerFiabilite();
        } catch (SQLException ex) {
            historique.clear();
            gridFiabilite.setItems(List.<ResultatFiabilite>of());
            bilan.setText("Suivi indisponible.");
            nbProduits.setText("-");
            nbGammes.setText("-");
            nbOperations.setText("-");
            nbMachines.setText("-");
            nbPostes.setText("-");
            nbOperateurs.setText("-");

            statDisponibles.setText("-");
            statOccupees.setText("-");
            statEnPanne.setText("-");
            statEnMaintenance.setText("-");
            statOperateursDispo.setText("-");
            statTauxOp.setText("-");
        }
    }

    private List<Machine> chargerMachines(Connection con) throws SQLException {
        List<Machine> liste = new ArrayList<>();
        String sql = "SELECT e.RefEquipement, e.dEquipement, m.Type, m.Cout, m.X, m.Y, m.Etat "
                + "FROM Machine m JOIN Equipement e ON m.RefEquipement = e.RefEquipement";
        try (PreparedStatement pst = con.prepareStatement(sql);
             ResultSet rs = pst.executeQuery()) {
            while (rs.next()) {
                String etatStr = rs.getString("Etat");
                EtatMachine etat = etatStr != null ? EtatMachine.valueOf(etatStr) : EtatMachine.DISPONIBLE;
                liste.add(new Machine(
                        rs.getString("RefEquipement"),
                        rs.getString("dEquipement"),
                        rs.getString("Type"),
                        rs.getFloat("Cout"),
                        rs.getFloat("X"),
                        rs.getFloat("Y"),
                        etat
                ));
            }
        }
        return liste;
    }

    private List<Operateur> chargerOperateurs(Connection con) throws SQLException {
        List<Operateur> liste = new ArrayList<>();
        try (PreparedStatement pst = con.prepareStatement("SELECT Code, Nom, Prenom, Etat FROM Operateur");
             ResultSet rs = pst.executeQuery()) {
            while (rs.next()) {
                String etatStr = rs.getString("Etat");
                EtatOperateur etat = etatStr != null ? EtatOperateur.valueOf(etatStr) : EtatOperateur.DISPONIBLE;
                liste.add(new Operateur(
                        rs.getString("Code"),
                        rs.getString("Nom"),
                        rs.getString("Prenom"),
                        etat
                ));
            }
        }
        return liste;
    }

    private List<Operation> chargerOperations(Connection con) throws SQLException {
        List<Operation> liste = new ArrayList<>();
        try (PreparedStatement pst = con.prepareStatement("SELECT RefOperation FROM Operation ORDER BY RefOperation");
             ResultSet rs = pst.executeQuery()) {
            while (rs.next()) {
                Operation op = Operation.findByRef(con, rs.getString("RefOperation"));
                if (op != null) {
                    liste.add(op);
                }
            }
        }
        return liste;
    }

    private List<Produit> chargerProduits(Connection con) throws SQLException {
        List<Produit> liste = new ArrayList<>();
        try (PreparedStatement pst = con.prepareStatement("SELECT CodeProduit FROM Produit ORDER BY CodeProduit");
             ResultSet rs = pst.executeQuery()) {
            while (rs.next()) {
                Produit p = Produit.findByRef(con, rs.getString("CodeProduit"));
                if (p != null) {
                    liste.add(p);
                }
            }
        }
        return liste;
    }

    private List<Gamme> chargerGammes(Connection con) throws SQLException {
        List<Gamme> liste = new ArrayList<>();
        try (PreparedStatement pst = con.prepareStatement("SELECT RefGamme FROM Gamme ORDER BY RefGamme");
             ResultSet rs = pst.executeQuery()) {
            while (rs.next()) {
                Gamme g = Gamme.findByRef(con, rs.getString("RefGamme"));
                if (g != null) {
                    liste.add(g);
                }
            }
        }
        return liste;
    }

    private int compterTable(Connection con, String nomTable) {
        try (PreparedStatement pst = con.prepareStatement("SELECT COUNT(*) FROM " + nomTable);
             ResultSet rs = pst.executeQuery()) {
            if (rs.next()) {
                return rs.getInt(1);
            }
        } catch (SQLException ex) {
            return 0;
        }
        return 0;
    }
}