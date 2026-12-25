package fr.insa.toto.webui;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.applayout.AppLayout;
import com.vaadin.flow.component.applayout.DrawerToggle;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.Route;
import fr.insa.beuvron.utils.database.ConnectionPool;
import fr.insa.toto.model.Atelier;
import java.sql.Connection;
import java.sql.SQLException;

@Route("")
public class VuePrincipale extends AppLayout {

    private final VerticalLayout menuLateral = new VerticalLayout();
    private Button boutonActif = null;

    private Atelier atelier;
    private final VueMachines vueMachines;
    private final VueOperateurs vueOperateurs;
    private final VuePostes vuePostes;
    private final VueProduitsGammes vueProduitsGammes;

    public VuePrincipale() {
        // 1. Chargement ou création de l'atelier depuis la BDD MySQL
        chargerAtelierDepuisBDD();

        // 2. Initialisation des 4 vues avec l'objet atelier
        this.vueMachines = new VueMachines(atelier);
        this.vueOperateurs = new VueOperateurs(atelier);
        this.vuePostes = new VuePostes(atelier);
        this.vueProduitsGammes = new VueProduitsGammes(atelier);

        // 3. Barre du haut (Navbar)
        DrawerToggle toggle = new DrawerToggle();
        H1 titre = new H1("Atelier de Fabrication");
        titre.getStyle()
                .set("font-size", "1.25rem")
                .set("margin", "0")
                .set("color", "#4A4E69");

        Span badge = new Span("Connecté MySQL");
        badge.getStyle()
                .set("background-color", "#E2ECE9") // vert pastel
                .set("color", "#2D6A4F")
                .set("padding", "6px 14px")
                .set("border-radius", "20px")
                .set("font-size", "0.85rem")
                .set("font-weight", "600");

        HorizontalLayout navbar = new HorizontalLayout(toggle, titre, badge);
        navbar.setWidthFull();
        navbar.setDefaultVerticalComponentAlignment(FlexComponent.Alignment.CENTER);
        navbar.expand(titre); // pousse le badge tout à droite
        navbar.getStyle()
                .set("padding", "8px 20px")
                .set("background-color", "#FFFFFF")
                .set("border-bottom", "1px solid #EAE4E9");

        addToNavbar(navbar);

        // 4. Menu latéral (Drawer)
        menuLateral.setPadding(true);
        menuLateral.setSpacing(true);
        menuLateral.setWidthFull();
        menuLateral.getStyle()
                .set("background-color", "#FFF1F2") // fond pastel doux
                .set("height", "100%");

        Button btnProduits = creerBoutonMenu("Produits & Gammes", VaadinIcon.PACKAGE, vueProduitsGammes);
        Button btnMachines = creerBoutonMenu("Machines", VaadinIcon.COGS, vueMachines);
        Button btnPostes = creerBoutonMenu("Postes", VaadinIcon.GRID_SMALL, vuePostes);
        Button btnOperateurs = creerBoutonMenu("Opérateurs", VaadinIcon.USERS, vueOperateurs);

        menuLateral.add(btnProduits, btnMachines, btnPostes, btnOperateurs);
        addToDrawer(menuLateral);

        // 5. Vue affichée au démarrage
        setContent(vueProduitsGammes);
        activerBouton(btnProduits);
    }

    private void chargerAtelierDepuisBDD() {
        try (Connection con = ConnectionPool.getConnection()) {
            Atelier a = Atelier.findById(con, 1);
            if (a != null) {
                this.atelier = a;
            } else {
                this.atelier = new Atelier("Atelier Principal", "INSA Strasbourg");
                this.atelier.saveInDB(con);
            }
        } catch (SQLException ex) {
            Notification.show("Erreur BDD : " + ex.getMessage(), 5000, Notification.Position.MIDDLE);
            this.atelier = new Atelier("Atelier (hors ligne)", "Local");
        }
    }

    private Button creerBoutonMenu(String libelle, VaadinIcon icone, Component vueCible) {
        Button btn = new Button(libelle, icone.create());
        btn.setWidthFull();
        btn.addThemeVariants(ButtonVariant.LUMO_TERTIARY);
        btn.getStyle()
                .set("justify-content", "flex-start")
                .set("border-radius", "12px")
                .set("padding", "12px 16px")
                .set("color", "#4A4E69")
                .set("font-weight", "500");

        btn.addClickListener(e -> {
            setContent(vueCible);
            activerBouton(btn);
            // Décommente si tes vues ont une méthode rafraichir() :
            // if (vueCible == vueMachines) vueMachines.rafraichir();
            // else if (vueCible == vueOperateurs) vueOperateurs.rafraichir();
            // else if (vueCible == vuePostes) vuePostes.rafraichir();
            // else if (vueCible == vueProduitsGammes) vueProduitsGammes.rafraichir();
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
                .set("background-color", "#FDE2E4") // surbrillance pastel
                .set("color", "#9D174D")
                .set("font-weight", "700");
    }
}