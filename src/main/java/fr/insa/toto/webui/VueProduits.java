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
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.data.value.ValueChangeMode;
import fr.insa.beuvron.utils.database.ConnectionPool;
import fr.insa.toto.model.Atelier;
import fr.insa.toto.model.Produit;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

public class VueProduits extends VerticalLayout {

    private final Atelier atelier;
    private final Grid<Produit> grid = new Grid<>(Produit.class, false);
    private final TextField filtre = new TextField();

    private final TextField champCode = new TextField("Code produit");
    private final TextField champDesignation = new TextField("Désignation");
    private Produit produitSelectionne = null;
    private final HorizontalLayout form = new HorizontalLayout();

    public VueProduits(Atelier atelier) {
        this.atelier = atelier;
        setSizeFull();
        setPadding(true);
        setSpacing(true);

        H2 titre = new H2("Produits");
        titre.getStyle().set("margin", "0");

        // Filtre de recherche
        filtre.setPlaceholder("Rechercher un produit...");
        filtre.setClearButtonVisible(true);
        filtre.setValueChangeMode(ValueChangeMode.LAZY);
        filtre.addValueChangeListener(e -> rafraichir());

        // Tableau
        grid.setWidthFull();
        setFlexGrow(1, grid);
        grid.addColumn(Produit::getCodeProduit).setHeader("Code").setSortable(true);
        grid.addColumn(Produit::getDproduit).setHeader("Désignation").setSortable(true);

        grid.asSingleSelect().addValueChangeListener(e -> {
            produitSelectionne = e.getValue();
            if (produitSelectionne != null) {
                champCode.setValue(produitSelectionne.getCodeProduit() != null ? produitSelectionne.getCodeProduit() : "");
                champDesignation.setValue(produitSelectionne.getDproduit() != null ? produitSelectionne.getDproduit() : "");
            } else {
                champCode.clear();
                champDesignation.clear();
            }
        });

        // Formulaire CRUD
        Button btnAjouter = new Button("Ajouter", e -> ajouterProduit());
        btnAjouter.addThemeVariants(ButtonVariant.LUMO_PRIMARY);

        Button btnModifier = new Button("Modifier", e -> modifierProduit());
        Button btnSupprimer = new Button("Supprimer", e -> confirmerSuppression());
        btnSupprimer.addThemeVariants(ButtonVariant.LUMO_ERROR);

        Button btnVider = new Button("Nouveau / Vider", e -> {
            grid.deselectAll();
            champCode.clear();
            champDesignation.clear();
            produitSelectionne = null;
        });

        form.add(champCode, champDesignation, btnAjouter, btnModifier, btnSupprimer, btnVider);
        form.setDefaultVerticalComponentAlignment(Alignment.END);
        form.setWidthFull();
        form.setPadding(true);

        add(titre, filtre, grid, form);
        rafraichir();
    }

    public void rafraichir() {
        String texte = filtre.getValue() != null ? filtre.getValue().trim().toLowerCase() : "";
        List<Produit> liste = new ArrayList<>();
        try (Connection con = ConnectionPool.getConnection();
             PreparedStatement pst = con.prepareStatement("SELECT CodeProduit, dProduit FROM Produit ORDER BY CodeProduit");
             ResultSet rs = pst.executeQuery()) {
            while (rs.next()) {
                liste.add(new Produit(
                        rs.getString("CodeProduit"),
                        rs.getString("dProduit")
                ));
            }
        } catch (SQLException ex) {
            Notification.show("Erreur BDD : " + ex.getMessage(), 5000, Notification.Position.MIDDLE);
        }
        List<Produit> filtres = liste.stream()
                .filter(p -> texte.isEmpty()
                        || (p.getDproduit() != null && p.getDproduit().toLowerCase().contains(texte))
                        || (p.getCodeProduit() != null && p.getCodeProduit().toLowerCase().contains(texte)))
                .collect(Collectors.toList());
        grid.setItems(filtres);
    }

    private void ajouterProduit() {
        String code = champCode.getValue().trim();
        String des = champDesignation.getValue().trim();
        if (code.isEmpty() || des.isEmpty()) {
            Notification.show("Veuillez saisir un code et une désignation.");
            return;
        }
        try (Connection con = ConnectionPool.getConnection()) {
            Produit p = new Produit(code, des);
            if (Produit.findByRef(con, code) != null) {
                Notification.show("Ce code produit existe déjà.");
                return;
            }
            p.saveInDB(con);
            rafraichir();
            champCode.clear();
            champDesignation.clear();
            Notification.show("Produit ajouté.");
        } catch (SQLException ex) {
            Notification.show("Erreur BDD : " + ex.getMessage(), 5000, Notification.Position.MIDDLE);
        }
    }

    private void modifierProduit() {
        if (produitSelectionne == null) {
            Notification.show("Sélectionnez un produit à modifier.");
            return;
        }
        String code = champCode.getValue().trim();
        String des = champDesignation.getValue().trim();
        if (des.isEmpty()) {
            Notification.show("Veuillez saisir une désignation.");
            return;
        }
        try (Connection con = ConnectionPool.getConnection()) {
            if (!code.equals(produitSelectionne.getCodeProduit())) {
                Notification.show("Conservez le code du produit sélectionné.");
                return;
            }
            produitSelectionne.setCodeProduit(code);
            produitSelectionne.setDproduit(des);
            produitSelectionne.updateInDB(con);
            rafraichir();
            Notification.show("Produit modifié.");
        } catch (SQLException ex) {
            Notification.show("Erreur BDD : " + ex.getMessage(), 5000, Notification.Position.MIDDLE);
        }
    }

    private void confirmerSuppression() {
        if (produitSelectionne == null) {
            Notification.show("Sélectionnez un produit à supprimer.");
            return;
        }
        Dialog dialog = new Dialog();
        dialog.setHeaderTitle("Supprimer « " + produitSelectionne.getDproduit() + " » ?");
        Button confirmer = new Button("Oui, supprimer", e -> {
            try (Connection con = ConnectionPool.getConnection()) {
                produitSelectionne.deleteInDB(con);
                rafraichir();
                champCode.clear();
                champDesignation.clear();
                produitSelectionne = null;
                Notification.show("Produit supprimé.");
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
    public void setLectureSeule(boolean lectureSeule) {
    form.setVisible(!lectureSeule);
}
}