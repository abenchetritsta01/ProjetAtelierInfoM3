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
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.FlexLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import fr.insa.beuvron.utils.database.ConnectionPool;
import fr.insa.toto.model.Atelier;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class VueAccueil extends VerticalLayout {

    private final Atelier atelier;

    private final Span nbProduits = new Span("0");
    private final Span nbGammes = new Span("0");
    private final Span nbOperations = new Span("0");
    private final Span nbMachines = new Span("0");
    private final Span nbPostes = new Span("0");
    private final Span nbOperateurs = new Span("0");

    public VueAccueil(Atelier atelier) {
        this.atelier = atelier;
        setSizeFull();
        setPadding(true);
        setSpacing(true);

        H2 titre = new H2("Tableau de bord — " + atelier.getNom());
        titre.getStyle().set("margin", "0");

        Paragraph sousTitre = new Paragraph(
                "Bienvenue dans l'application de gestion de l'atelier de fabrication. "
                + "Utilisez le menu à gauche pour accéder à chaque entité."
        );
        sousTitre.getStyle().set("margin", "0");

        H3 titreContenu = new H3("Contenu de l'atelier");
        titreContenu.getStyle().set("margin-top", "16px").set("margin-bottom", "8px");

        FlexLayout cartes = new FlexLayout();
        cartes.setFlexWrap(FlexLayout.FlexWrap.WRAP);
        cartes.setWidthFull();
        cartes.getStyle().set("gap", "16px");

        cartes.add(
                creerCarte("Produits", nbProduits),
                creerCarte("Gammes", nbGammes),
                creerCarte("Opérations", nbOperations),
                creerCarte("Machines", nbMachines),
                creerCarte("Postes", nbPostes),
                creerCarte("Opérateurs", nbOperateurs)
        );

        add(titre, sousTitre, titreContenu, cartes);
        rafraichir();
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
        try (Connection con = ConnectionPool.getConnection()) {
            nbProduits.setText(String.valueOf(compterTable(con, "Produit")));
            nbGammes.setText(String.valueOf(compterTable(con, "Gamme")));
            nbOperations.setText(String.valueOf(compterTable(con, "Operation")));
            nbMachines.setText(String.valueOf(compterTable(con, "Machine")));
            nbPostes.setText(String.valueOf(compterTable(con, "Poste")));
            nbOperateurs.setText(String.valueOf(compterTable(con, "Operateur")));
        } catch (SQLException ex) {
            nbProduits.setText("-");
            nbGammes.setText("-");
            nbOperations.setText("-");
            nbMachines.setText("-");
            nbPostes.setText("-");
            nbOperateurs.setText("-");
        }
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