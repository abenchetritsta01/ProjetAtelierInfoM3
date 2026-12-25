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
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.FlexLayout;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import fr.insa.beuvron.utils.database.ConnectionPool;
import fr.insa.toto.model.Atelier;
import java.sql.Connection;
import java.sql.SQLException;

public class VueAccueil extends VerticalLayout {

    private final Atelier atelier;
    private final Span statutBdd = new Span();
    private final FlexLayout grilleCartes = new FlexLayout();

    public VueAccueil(Atelier atelier) {
        this.atelier = atelier;
        setSizeFull();
        setPadding(true);
        setSpacing(true);

        H2 titre = new H2("Tableau de bord — " + (atelier != null ? atelier.getNom() : "Atelier"));
        titre.getStyle().set("color", "#4A4E69").set("margin", "0");

        Paragraph intro = new Paragraph(
                "Bienvenue dans l'application de gestion de l'atelier de fabrication. "
                + "Utilisez le menu à gauche pour accéder à chaque entité."
        );
        intro.getStyle().set("color", "#6C757D").set("margin-top", "4px");

        // Section Base de données
        H3 titreBdd = new H3("Base de données MySQL");
        titreBdd.getStyle().set("color", "#4A4E69").set("margin-bottom", "4px");

        Button btnTester = new Button("Tester la connexion", VaadinIcon.REFRESH.create(), e -> testerConnexion());
        btnTester.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        btnTester.getStyle().set("background-color", "#A8DADC").set("color", "#1D3557");

        HorizontalLayout ligneBdd = new HorizontalLayout(btnTester, statutBdd);
        ligneBdd.setDefaultVerticalComponentAlignment(Alignment.CENTER);
        ligneBdd.getStyle()
                .set("background-color", "#FFFFFF")
                .set("padding", "14px 18px")
                .set("border-radius", "12px")
                .set("border", "1px solid #EAE4E9");

        // Section Compteurs
        H3 titreContenu = new H3("Contenu de l'atelier");
        titreContenu.getStyle().set("color", "#4A4E69").set("margin-bottom", "4px");

        grilleCartes.setFlexWrap(FlexLayout.FlexWrap.WRAP);
        grilleCartes.getStyle().set("gap", "16px").set("width", "100%");

        add(titre, intro, titreBdd, ligneBdd, titreContenu, grilleCartes);

        testerConnexion();
        rafraichir();
    }

    private void testerConnexion() {
        try (Connection con = ConnectionPool.getConnection()) {
            String version = con.getMetaData().getDatabaseProductVersion();
            statutBdd.setText("Connexion réussie (MySQL " + version + ")");
            statutBdd.getStyle()
                    .set("background-color", "#D8F3DC")
                    .set("color", "#2D6A4F")
                    .set("padding", "6px 14px")
                    .set("border-radius", "16px")
                    .set("font-weight", "600");
        } catch (SQLException ex) {
            statutBdd.setText("Erreur de connexion : " + ex.getMessage());
            statutBdd.getStyle()
                    .set("background-color", "#FAD2E1")
                    .set("color", "#9D174D")
                    .set("padding", "6px 14px")
                    .set("border-radius", "16px")
                    .set("font-weight", "600");
        }
    }

    public void rafraichir() {
        grilleCartes.removeAll();

        int nbProduits = atelier.getProduits() != null ? atelier.getProduits().size() : 0;
        int nbGammes = atelier.getGammes() != null ? atelier.getGammes().size() : 0;
        int nbOperations = atelier.getOperations() != null ? atelier.getOperations().size() : 0;
        int nbMachines = atelier.getMachines() != null ? atelier.getMachines().size() : 0;
        int nbPostes = atelier.getPostes() != null ? atelier.getPostes().size() : 0;
        int nbOperateurs = atelier.getOperateurs() != null ? atelier.getOperateurs().size() : 0;

        grilleCartes.add(
                creerCarte(nbProduits, "Produits", "#FDE2E4", "#9D174D"),
                creerCarte(nbGammes, "Gammes", "#E2ECE9", "#2D6A4F"),
                creerCarte(nbOperations, "Opérations", "#FFF1E6", "#B45309"),
                creerCarte(nbMachines, "Machines", "#DFE7FD", "#1E3A8A"),
                creerCarte(nbPostes, "Postes", "#F0EFEB", "#4A4E69"),
                creerCarte(nbOperateurs, "Opérateurs", "#EAE4E9", "#6D28D9")
        );
    }

    private Div creerCarte(int valeur, String label, String couleurFond, String couleurTexte) {
        Div carte = new Div();
        carte.getStyle()
                .set("background-color", couleurFond)
                .set("border-radius", "14px")
                .set("padding", "20px 26px")
                .set("min-width", "150px")
                .set("box-shadow", "0 2px 6px rgba(0,0,0,0.05)");

        Span chiffre = new Span(String.valueOf(valeur));
        chiffre.getStyle()
                .set("display", "block")
                .set("font-size", "2rem")
                .set("font-weight", "700")
                .set("color", couleurTexte);

        Span titre = new Span(label);
        titre.getStyle()
                .set("font-size", "0.95rem")
                .set("color", "#4A4E69")
                .set("font-weight", "500");

        carte.add(chiffre, titre);
        return carte;
    }
}