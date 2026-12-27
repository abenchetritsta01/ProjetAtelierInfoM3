package fr.insa.toto.webui;
/**
 *
 * @author halla
 */
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.applayout.AppLayout;
import com.vaadin.flow.component.applayout.DrawerToggle;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.FlexComponent.Alignment;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.Route;
import fr.insa.beuvron.utils.database.ConnectionPool;
import fr.insa.toto.model.Atelier;
import fr.insa.toto.model.Utilisateur;
import java.sql.Connection;
import java.sql.SQLException;

@Route("")
public class VuePrincipale extends AppLayout {

    private final Atelier atelier;
    private Utilisateur utilisateurActuel;
    private final VueAccueil vueAccueil;
    private final VueProduits vueProduits;
    private final VueGammes vueGammes;
    private final VueOperations vueOperations;
    private final VueTypesOperations vueTypesOperations;
    private final VueMachines vueMachines;
    private final VuePostes vuePostes;
    private final VueOperateurs vueOperateurs;
    private final VueRequetes vueRequetes;

    private final Span badgeProfil = new Span();
    private Button boutonActif = null;

    public VuePrincipale() {
        // 1. Chargement de l'atelier depuis MySQL
        this.atelier = chargerAtelier();

        // 2. Instanciation des 9 vues
        this.vueAccueil = new VueAccueil(atelier);
        this.vueProduits = new VueProduits(atelier);
        this.vueGammes = new VueGammes(atelier);
        this.vueOperations = new VueOperations(atelier);
        this.vueTypesOperations = new VueTypesOperations(atelier);
        this.vueMachines = new VueMachines(atelier);
        this.vueMachines.suivreEtats(vueAccueil::noterEtat);
        this.vuePostes = new VuePostes(atelier);
        this.vueOperateurs = new VueOperateurs(atelier);
        this.vueRequetes = new VueRequetes(atelier);

        // 3. Interface principale
        construireNavbar();
        construireMenu();

        // 4. Vue affichée au démarrage
        setContent(vueAccueil);

        // 5. Fenêtre de choix du profil (Admin / Lecture seule)
        ouvrirDialogConnexion();
    }

    private Atelier chargerAtelier() {
        try (Connection con = ConnectionPool.getConnection()) {
            Atelier a = Atelier.findById(con, 1);
            if (a != null) {
                return a;
            }
            return new Atelier("Mon Atelier", "Adresse non renseignée");
        } catch (SQLException ex) {
            return new Atelier("Atelier (hors ligne)", "Connexion BDD impossible");
        }
    }

    private void construireNavbar() {
        DrawerToggle toggle = new DrawerToggle();

        H1 titre = new H1("Gestion d'Atelier");
        titre.getStyle()
                .set("font-size", "1.2rem")
                .set("margin", "0")
                .set("font-weight", "700");

        badgeProfil.getStyle().set("margin-left", "12px");

        Span badgeBdd = new Span();
        try (Connection con = ConnectionPool.getConnection()) {
            badgeBdd.setText("● MySQL connecté");
            badgeBdd.getElement().getThemeList().add("badge success");
        } catch (SQLException ex) {
            badgeBdd.setText("● BDD hors ligne");
            badgeBdd.getElement().getThemeList().add("badge error");
        }
        badgeBdd.getStyle().set("margin-left", "auto");

        Button btnProfil = new Button("Changer de profil", e -> ouvrirDialogConnexion());
        btnProfil.addThemeVariants(ButtonVariant.LUMO_TERTIARY_INLINE);

        HorizontalLayout header = new HorizontalLayout(toggle, titre, badgeProfil, badgeBdd, btnProfil);
        header.setDefaultVerticalComponentAlignment(Alignment.CENTER);
        header.setWidthFull();
        header.getStyle()
                .set("padding", "0 16px")
                .set("border-bottom", "1px solid var(--lumo-contrast-10pct)");

        addToNavbar(header);
    }

    private void construireMenu() {
        VerticalLayout menu = new VerticalLayout();
        menu.setPadding(true);
        menu.setSpacing(false);
        menu.setSizeFull();
        menu.getStyle().set("gap", "4px");

        Button btnAccueil = creerBoutonMenu("Accueil", VaadinIcon.HOME, () -> {
            vueAccueil.rafraichir();
            afficherVue(vueAccueil);
        });
        Button btnProduits = creerBoutonMenu("Produits", VaadinIcon.PACKAGE, () -> {
            vueProduits.rafraichir();
            afficherVue(vueProduits);
        });
        Button btnGammes = creerBoutonMenu("Gammes", VaadinIcon.LIST_OL, () -> {
            vueGammes.rafraichir();
            afficherVue(vueGammes);
        });
        Button btnOperations = creerBoutonMenu("Opérations", VaadinIcon.COG, () -> {
            vueOperations.rafraichir();
            afficherVue(vueOperations);
        });
        Button btnTypesOp = creerBoutonMenu("Types d'opérations", VaadinIcon.TAGS, () -> {
            vueTypesOperations.rafraichir();
            afficherVue(vueTypesOperations);
        });
        Button btnMachines = creerBoutonMenu("Machines", VaadinIcon.FACTORY, () -> {
            vueMachines.rafraichir();
            afficherVue(vueMachines);
        });
        Button btnPostes = creerBoutonMenu("Postes", VaadinIcon.GRID_SMALL, () -> {
            vuePostes.rafraichir();
            afficherVue(vuePostes);
        });
        Button btnOperateurs = creerBoutonMenu("Opérateurs", VaadinIcon.USERS, () -> {
            vueOperateurs.rafraichir();
            afficherVue(vueOperateurs);
        });
        Button btnRequetes = creerBoutonMenu("Requêtes", VaadinIcon.SEARCH, () -> {
            vueRequetes.rafraichir();
            afficherVue(vueRequetes);
        });

        menu.add(
                btnAccueil,
                btnProduits,
                btnGammes,
                btnOperations,
                btnTypesOp,
                btnMachines,
                btnPostes,
                btnOperateurs,
                btnRequetes
        );

        activerBouton(btnAccueil);
        addToDrawer(menu);
    }

    private Button creerBoutonMenu(String label, VaadinIcon icone, Runnable action) {
        Button btn = new Button(label, icone.create());
        btn.addThemeVariants(ButtonVariant.LUMO_TERTIARY);
        btn.setWidthFull();
        btn.getStyle()
                .set("justify-content", "flex-start")
                .set("font-weight", "500")
                .set("padding", "10px 14px");

        btn.addClickListener(e -> {
            activerBouton(btn);
            action.run();
        });
        return btn;
    }

    private void activerBouton(Button btn) {
        if (boutonActif != null) {
            boutonActif.getStyle()
                    .set("background-color", "transparent")
                    .set("font-weight", "500");
        }
        boutonActif = btn;
        boutonActif.getStyle()
                .set("background-color", "var(--lumo-contrast-10pct)")
                .set("font-weight", "700");
    }

    private void ouvrirDialogConnexion() {
        Dialog dialog = new Dialog();
        dialog.setHeaderTitle("Connexion");
        dialog.setCloseOnOutsideClick(false);
        dialog.setCloseOnEsc(false);

        ComboBox<Utilisateur> comboUser = new ComboBox<>("Choisir un profil");
        comboUser.setItems(
                new Utilisateur("admin", "Admin", "Atelier", Utilisateur.Profil.ADMINISTRATEUR),
                new Utilisateur("user", "Invite", "Lecture", Utilisateur.Profil.STANDARD)
        );
        comboUser.setItemLabelGenerator(u ->
                u.prenom() + " " + u.nom() + " (" + u.profil() + ")"
        );
        comboUser.setWidthFull();

        Button btnValider = new Button("Accéder", e -> {
            if (comboUser.getValue() == null) {
                Notification.show("Veuillez sélectionner un profil.");
                return;
            }
            appliquerUtilisateur(comboUser.getValue());
            dialog.close();
        });
        btnValider.addThemeVariants(ButtonVariant.LUMO_PRIMARY);

        dialog.add(comboUser);
        dialog.getFooter().add(btnValider);
        dialog.open();
    }

    private void appliquerUtilisateur(Utilisateur u) {
        this.utilisateurActuel = u;
        boolean admin = u.peutModifier();

        badgeProfil.setText(admin ? "Admin" : "Lecture seule");
        badgeProfil.getElement().getThemeList().clear();
        badgeProfil.getElement().getThemeList().add(admin ? "badge contrast" : "badge");

        vueAccueil.setLectureSeule(!admin);
        vueProduits.setLectureSeule(!admin);
        vueGammes.setLectureSeule(!admin);
        vueOperations.setLectureSeule(!admin);
        vueMachines.setLectureSeule(!admin);
        vuePostes.setLectureSeule(!admin);
        vueOperateurs.setLectureSeule(!admin);
        vueRequetes.setLectureSeule(!admin);
    }

    private void afficherVue(Component vue) {
        setContent(vue);
    }
}