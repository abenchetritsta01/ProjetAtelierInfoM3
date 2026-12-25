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
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.TextField;
import fr.insa.beuvron.utils.database.ConnectionPool;
import fr.insa.toto.model.Atelier;
import fr.insa.toto.model.Gamme;
import fr.insa.toto.model.Produit;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class VueGammes extends VerticalLayout {

    private final Atelier atelier;
    private final Grid<Gamme> grid = new Grid<>(Gamme.class, false);
    private final ComboBox<Produit> champProduit = new ComboBox<>("Produit");
    private final TextField champRefGamme = new TextField("Référence de la gamme");
    private Gamme gammeSelectionnee = null;

    public VueGammes(Atelier atelier) {
        this.atelier = atelier;
        setSizeFull();
        setPadding(true);
        setSpacing(true);

        H2 titre = new H2("Gammes");
        titre.getStyle().set("color", "#4A4E69").set("margin", "0");

        champProduit.setItemLabelGenerator(p ->
                p.getCodeProduit() + " - " + (p.getDproduit() != null ? p.getDproduit() : "")
        );

        // Tableau
        grid.setWidthFull();
        setFlexGrow(1, grid);
        grid.addColumn(Gamme::getRefGamme).setHeader("Réf. Gamme").setSortable(true);
        grid.addColumn(g -> g.getProduit() != null ? g.getProduit().getDproduit() : "-")
                .setHeader("Produit").setSortable(true);
        grid.addColumn(g -> g.getListeOperations() != null ? g.getListeOperations().size() : 0)
                .setHeader("Étapes").setSortable(true);
        grid.addColumn(g -> String.format("%.1f min", g.dureeGamme()))
                .setHeader("Durée").setSortable(true);
        grid.addColumn(g -> String.format("%.2f €", g.coutGamme()))
                .setHeader("Coût").setSortable(true);

        grid.asSingleSelect().addValueChangeListener(e -> {
            gammeSelectionnee = e.getValue();
            if (gammeSelectionnee != null) {
                champRefGamme.setValue(gammeSelectionnee.getRefGamme() != null ? gammeSelectionnee.getRefGamme() : "");
                champRefGamme.setEnabled(false); // clé primaire : non modifiable
                champProduit.setValue(gammeSelectionnee.getProduit());
            } else {
                viderFormulaire();
            }
        });

        // Formulaire CRUD
        Button btnAjouter = new Button("Ajouter", e -> ajouterGamme());
        btnAjouter.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        btnAjouter.getStyle().set("background-color", "#A8DADC").set("color", "#1D3557");

        Button btnModifier = new Button("Modifier", e -> modifierGamme());
        Button btnSupprimer = new Button("Supprimer", e -> confirmerSuppression());
        btnSupprimer.addThemeVariants(ButtonVariant.LUMO_ERROR);

        Button btnVider = new Button("Nouveau / Vider", e -> {
            grid.deselectAll();
            viderFormulaire();
        });

        HorizontalLayout form = new HorizontalLayout(champRefGamme, champProduit, btnAjouter, btnModifier, btnSupprimer, btnVider);
        form.setDefaultVerticalComponentAlignment(Alignment.END);
        form.setWidthFull();
        form.getStyle()
                .set("background-color", "#FFF1F2")
                .set("padding", "16px")
                .set("border-radius", "12px");

        add(titre, grid, form);
        rafraichir();
    }

    public void rafraichir() {
        champProduit.setItems(atelier.getProduits());
        List<Gamme> toutesGammes = new ArrayList<>();
        if (atelier.getGammes() != null) {
            toutesGammes.addAll(atelier.getGammes());
        }
        grid.setItems(toutesGammes);
    }

    private void viderFormulaire() {
        champRefGamme.clear();
        champRefGamme.setEnabled(true);
        champProduit.clear();
        gammeSelectionnee = null;
    }

    private void ajouterGamme() {
        String ref = champRefGamme.getValue().trim();
        Produit p = champProduit.getValue();
        if (ref.isEmpty() || p == null) {
            Notification.show("Saisissez une référence et choisissez un produit.");
            return;
        }
        try (Connection con = ConnectionPool.getConnection()) {
            Gamme g = new Gamme(ref);
            g.setProduit(p);
            g.saveInDB(con);
            atelier.getGammes().add(g);
            rafraichir();
            viderFormulaire();
            Notification.show("Gamme ajoutée.");
        } catch (SQLException ex) {
            Notification.show("Erreur BDD : " + ex.getMessage(), 5000, Notification.Position.MIDDLE);
        }
    }

    private void modifierGamme() {
        if (gammeSelectionnee == null) {
            Notification.show("Sélectionnez une gamme à modifier.");
            return;
        }
        Produit p = champProduit.getValue();
        if (p == null) {
            Notification.show("Veuillez sélectionner un produit.");
            return;
        }
        try (Connection con = ConnectionPool.getConnection()) {
            gammeSelectionnee.setProduit(p);
            gammeSelectionnee.updateInDB(con);
            rafraichir();
            Notification.show("Gamme modifiée.");
        } catch (SQLException ex) {
            Notification.show("Erreur BDD : " + ex.getMessage(), 5000, Notification.Position.MIDDLE);
        }
    }

    private void confirmerSuppression() {
        if (gammeSelectionnee == null) {
            Notification.show("Sélectionnez une gamme à supprimer.");
            return;
        }
        Dialog dialog = new Dialog();
        dialog.setHeaderTitle("Supprimer « " + gammeSelectionnee.getRefGamme() + " » ?");
        Button confirmer = new Button("Oui, supprimer", e -> {
            try (Connection con = ConnectionPool.getConnection()) {
                gammeSelectionnee.deleteInDB(con);
                atelier.getGammes().remove(gammeSelectionnee);
                rafraichir();
                viderFormulaire();
                Notification.show("Gamme supprimée.");
            } catch (SQLException ex) {
                Notification.show("Erreur BDD : " + ex.getMessage(), 5000, Notification.Position.MIDDLE);
            }
            dialog.close();
        });
        confirmer.addThemeVariants(ButtonVariant.LUMO_PRIMARY, ButtonVariant.LUMO_ERROR);
        Button annuler = new Button("Annuler", e -> dialog.close());
        dialog.getFooter().add(annuler, confirmer);
        dialog.open();
    }
}