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
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.FlexComponent.Alignment;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.Route;
import fr.insa.beuvron.utils.database.ConnectionPool;
import fr.insa.toto.model.Atelier;
import java.sql.Connection;
import java.sql.SQLException;

@Route("")
public class VuePrincipale extends AppLayout {

    private final Atelier atelier;

    // Toutes les vues de l'application
    private final VueAccueil vueAccueil;
    private final VueProduits vueProduits;
    private final VueGammes vueGammes;
    private final VueOperations vueOperations;
    private final VueTypesOperations vueTypesOperations;
    private final VueMachines vueMachines;
    private final VuePostes vuePostes;
    private final VueOperateurs vueOperateurs;
    private final VueRequetes vueRequetes;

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
        this.vuePostes = new VuePostes(atelier);
        this.vueOperateurs = new VueOperateurs(atelier);
        this.vueRequetes = new VueRequetes(atelier);

        // 3. Interface principale
        construireNavbar();
        construireMenu();

        // 4. Vue affichée au démarrage
        setContent(vueAccueil);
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
        toggle.getStyle().set("color", "#4A4E69");

        H1 titre = new H1("Gestion d'Atelier");
        titre.getStyle()
                .set("font-size", "1.2rem")
                .set("margin", "0")
                .set("color", "#4A4E69")
                .set("font-weight", "700");

        Span badgeBdd = new Span();
        try (Connection con = ConnectionPool.getConnection()) {
            badgeBdd.setText("● MySQL connecté");
            badgeBdd.getStyle()
                    .set("background-color", "#D8F3DC")
                    .set("color", "#2D6A4F");
        } catch (SQLException ex) {
            badgeBdd.setText("● BDD hors ligne");
            badgeBdd.getStyle()
                    .set("background-color", "#FAD2E1")
                    .set("color", "#9D174D");
        }
        badgeBdd.getStyle()
                .set("padding", "4px 12px")
                .set("border-radius", "16px")
                .set("font-size", "0.85rem")
                .set("font-weight", "600")
                .set("margin-left", "auto");

        HorizontalLayout header = new HorizontalLayout(toggle, titre, badgeBdd);
        header.setDefaultVerticalComponentAlignment(Alignment.CENTER);
        header.setWidthFull();
        header.getStyle()
                .set("padding", "0 16px")
                .set("background-color", "#FFFFFF")
                .set("border-bottom", "1px solid #EAE4E9");

        addToNavbar(header);
    }

    private void construireMenu() {
        VerticalLayout menu = new VerticalLayout();
        menu.setPadding(true);
        menu.setSpacing(false);
        menu.setSizeFull();
        menu.getStyle()
                .set("background-color", "#FFF1F2")
                .set("gap", "6px");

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
                .set("border-radius", "10px")
                .set("color", "#4A4E69")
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
                    .set("color", "#4A4E69")
                    .set("font-weight", "500");
        }
        boutonActif = btn;
        boutonActif.getStyle()
                .set("background-color", "#A8DADC")
                .set("color", "#1D3557")
                .set("font-weight", "700");
    }

    private void afficherVue(Component vue) {
        setContent(vue);
    }
}