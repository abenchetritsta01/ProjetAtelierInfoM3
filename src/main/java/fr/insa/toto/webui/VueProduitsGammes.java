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
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.NumberField;
import com.vaadin.flow.component.textfield.TextField;
import fr.insa.beuvron.utils.database.ConnectionPool;
import fr.insa.toto.model.*;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class VueProduitsGammes extends VerticalLayout {

    private final Atelier atelier;

    // --- Section Produits ---
    private final Grid<Produit> gridProduits = new Grid<>(Produit.class, false);
    private final TextField tfCodeProduit = new TextField("Code produit");
    private final TextField tfDProduit = new TextField("Désignation");

    // --- Section Gammes ---
    private final Grid<Gamme> gridGammes = new Grid<>(Gamme.class, false);
    private final TextField tfRefGamme = new TextField("Réf. gamme");
    private final ComboBox<Produit> cbProduitGamme = new ComboBox<>("Produit associé");
    private Gamme gammeSelectionnee = null;

    // --- Section Opérations de la gamme sélectionnée ---
    private final H3 titreOperations = new H3("Opérations (sélectionnez une gamme)");
    private final Grid<Operation> gridOperations = new Grid<>(Operation.class, false);
    private final TextField tfRefOp = new TextField("Réf. opération");
    private final TextField tfDOp = new TextField("Désignation");
    private final TextField tfTypeOp = new TextField("Type (ex: Découpe)");
    private final ComboBox<Equipement> cbEquipementOp = new ComboBox<>("Équipement (Machine / Poste)");
    private final NumberField nfDureeOp = new NumberField("Durée (h)");

    public VueProduitsGammes(Atelier atelier) {
        this.atelier = atelier;
        this.setWidthFull();

        // ========================
        // 1. SECTION PRODUITS
        // ========================
        gridProduits.addColumn(Produit::getCodeProduit).setHeader("Code").setSortable(true);
        gridProduits.addColumn(Produit::getDproduit).setHeader("Désignation").setSortable(true);
        gridProduits.setHeight("200px");
        gridProduits.setWidthFull();

        gridProduits.addSelectionListener(event -> {
            event.getFirstSelectedItem().ifPresentOrElse(p -> {
                tfCodeProduit.setValue(p.getCodeProduit());
                tfCodeProduit.setEnabled(false);
                tfDProduit.setValue(p.getDproduit());
            }, this::viderProduit);
        });

        Button btnAddProd = new Button("Ajouter", e -> ajouterProduit());
        Button btnModProd = new Button("Modifier", e -> modifierProduit());
        Button btnSupProd = new Button("Supprimer", e -> supprimerProduit());
        Button btnVidProd = new Button("Nouveau / Vider", e -> {
            gridProduits.deselectAll();
            viderProduit();
        });

        HorizontalLayout formProduit = new HorizontalLayout(tfCodeProduit, tfDProduit, btnAddProd, btnModProd, btnSupProd, btnVidProd);
        formProduit.setDefaultVerticalComponentAlignment(Alignment.END);

        // ========================
        // 2. SECTION GAMMES
        // ========================
        gridGammes.addColumn(Gamme::getRefGamme).setHeader("Référence").setSortable(true);
        gridGammes.addColumn(g -> g.getProduit() != null
                ? g.getProduit().getCodeProduit() + " - " + g.getProduit().getDproduit()
                : "Aucun")
                .setHeader("Produit");
        gridGammes.addColumn(g -> String.format("%.2f h", g.dureeGamme()))
                .setHeader("Durée totale");
        gridGammes.addColumn(g -> String.format("%.2f €", g.coutGamme()))
                .setHeader("Coût total");
        gridGammes.setHeight("200px");
        gridGammes.setWidthFull();

        cbProduitGamme.setItemLabelGenerator(p -> p.getCodeProduit() + " - " + p.getDproduit());
        cbProduitGamme.setWidth("250px");

        gridGammes.addSelectionListener(event -> {
            event.getFirstSelectedItem().ifPresentOrElse(g -> {
                gammeSelectionnee = g;
                tfRefGamme.setValue(g.getRefGamme());
                tfRefGamme.setEnabled(false);
                cbProduitGamme.setValue(g.getProduit());
                titreOperations.setText("Opérations de la gamme : " + g.getRefGamme());
                rafraichirOperations();
            }, () -> {
                gammeSelectionnee = null;
                viderGamme();
                titreOperations.setText("Opérations (sélectionnez une gamme)");
                gridOperations.setItems();
            });
        });

        Button btnAddGamme = new Button("Ajouter", e -> ajouterGamme());
        Button btnModGamme = new Button("Modifier", e -> modifierGamme());
        Button btnSupGamme = new Button("Supprimer", e -> supprimerGamme());
        Button btnVidGamme = new Button("Nouveau / Vider", e -> {
            gridGammes.deselectAll();
            viderGamme();
        });

        HorizontalLayout formGamme = new HorizontalLayout(tfRefGamme, cbProduitGamme, btnAddGamme, btnModGamme, btnSupGamme, btnVidGamme);
        formGamme.setDefaultVerticalComponentAlignment(Alignment.END);

        // ========================
        // 3. SECTION OPÉRATIONS
        // ========================
        gridOperations.addColumn(Operation::getRefOperation).setHeader("Réf.");
        gridOperations.addColumn(Operation::getdOperation).setHeader("Désignation");
        gridOperations.addColumn(Operation::getType).setHeader("Type");
        gridOperations.addColumn(op -> op.getEquipement() != null
                ? op.getEquipement().getRefEquipement()
                : "Aucun")
                .setHeader("Équipement");
        gridOperations.addColumn(op -> String.format("%.2f h", op.getDureeOperation())).setHeader("Durée");
        gridOperations.addColumn(op -> String.format("%.2f €", op.getCout())).setHeader("Coût");
        gridOperations.setHeight("220px");
        gridOperations.setWidthFull();

        cbEquipementOp.setItemLabelGenerator(eq -> eq.getRefEquipement() + " - " + eq.getdEquipement());
        cbEquipementOp.setWidth("250px");
        nfDureeOp.setMin(0);
        nfDureeOp.setStep(0.25);

        Button btnAddOp = new Button("Ajouter à la gamme", e -> ajouterOperation());
        Button btnSupOp = new Button("Retirer la sélection", e -> supprimerOperation());

        HorizontalLayout formOp1 = new HorizontalLayout(tfRefOp, tfDOp, tfTypeOp);
        HorizontalLayout formOp2 = new HorizontalLayout(cbEquipementOp, nfDureeOp, btnAddOp, btnSupOp);
        formOp2.setDefaultVerticalComponentAlignment(Alignment.END);

        this.add(
                new H3("Produits"),
                gridProduits,
                formProduit,
                new H3("Gammes de fabrication"),
                gridGammes,
                formGamme,
                titreOperations,
                gridOperations,
                formOp1,
                formOp2
        );

        rafraichir();
    }

    // --- Méthodes Produits ---
    private void ajouterProduit() {
        try {
            Produit p = new Produit(tfCodeProduit.getValue().trim(), tfDProduit.getValue().trim());
            atelier.ajouterProduit(p);

            try (Connection con = ConnectionPool.getConnection()) {
                p.saveInDB(con);
            }

            rafraichir();
            viderProduit();
            Notification.show("Produit ajouté en BDD !");
        } catch (IllegalArgumentException | SQLException ex) {
            Notification.show("Erreur : " + ex.getMessage());
        }
    }

    private void modifierProduit() {
        try {
            String code = tfCodeProduit.getValue().trim();
            atelier.modifierProduit(code, tfDProduit.getValue().trim());

            Produit p = atelier.trouverProduit(code);
            if (p != null) {
                try (Connection con = ConnectionPool.getConnection()) {
                    p.updateInDB(con);
                }
            }

            rafraichir();
            Notification.show("Produit modifié en BDD !");
        } catch (IllegalArgumentException | SQLException ex) {
            Notification.show("Erreur : " + ex.getMessage());
        }
    }

    private void supprimerProduit() {
        try {
            Produit p = gridProduits.asSingleSelect().getValue();
            if (p == null) {
                Notification.show("Sélectionnez d'abord un produit à supprimer.");
                return;
            }
            atelier.supprimerProduit(p.getCodeProduit());

            try (Connection con = ConnectionPool.getConnection()) {
                p.deleteInDB(con);
            }

            rafraichir();
            viderProduit();
            Notification.show("Produit supprimé de la BDD !");
        } catch (IllegalArgumentException | SQLException ex) {
            Notification.show("Erreur : " + ex.getMessage());
        }
    }

    private void viderProduit() {
        tfCodeProduit.clear();
        tfCodeProduit.setEnabled(true);
        tfDProduit.clear();
    }

    // --- Méthodes Gammes ---
    private void ajouterGamme() {
        try {
            String ref = tfRefGamme.getValue().trim();
            if (ref.isEmpty()) {
                Notification.show("Référence de gamme obligatoire.");
                return;
            }
            Gamme g = new Gamme(ref);
            g.setProduit(cbProduitGamme.getValue());

            try (Connection con = ConnectionPool.getConnection()) {
                g.saveInDB(con);
            }

            rafraichir();
            viderGamme();
            Notification.show("Gamme ajoutée en BDD !");
        } catch (IllegalArgumentException | SQLException ex) {
            Notification.show("Erreur : " + ex.getMessage());
        }
    }

    private void modifierGamme() {
        try {
            if (gammeSelectionnee == null) {
                return;
            }
            Produit produit = cbProduitGamme.getValue();
            if (produit == null) {
                Notification.show("Sélectionnez un produit associé.");
                return;
            }
            atelier.modifierGamme(gammeSelectionnee.getRefGamme(), produit.getCodeProduit());

            try (Connection con = ConnectionPool.getConnection()) {
                gammeSelectionnee.updateInDB(con);
            }

            rafraichir();
            Notification.show("Gamme modifiée en BDD !");
        } catch (IllegalArgumentException | SQLException ex) {
            Notification.show("Erreur : " + ex.getMessage());
        }
    }

    private void supprimerGamme() {
        try {
            if (gammeSelectionnee == null) {
                return;
            }
            Gamme g = gammeSelectionnee;
            atelier.supprimerGamme(g.getRefGamme());

            try (Connection con = ConnectionPool.getConnection()) {
                g.deleteInDB(con);
            }

            gammeSelectionnee = null;
            rafraichir();
            viderGamme();
            Notification.show("Gamme supprimée de la BDD !");
        } catch (IllegalArgumentException | SQLException ex) {
            Notification.show("Erreur : " + ex.getMessage());
        }
    }

    private void viderGamme() {
        tfRefGamme.clear();
        tfRefGamme.setEnabled(true);
        cbProduitGamme.clear();
    }

    // --- Méthodes Opérations ---
    private void ajouterOperation() {
        if (gammeSelectionnee == null) {
            Notification.show("Sélectionnez d'abord une gamme.");
            return;
        }
        try {
            String ref = tfRefOp.getValue().trim();
            String des = tfDOp.getValue().trim();
            String type = tfTypeOp.getValue().trim();
            Equipement eq = cbEquipementOp.getValue();
            float duree = nfDureeOp.getValue() != null ? nfDureeOp.getValue().floatValue() : 0f;

            if (eq == null) {
                Notification.show("Sélectionnez un équipement.");
                return;
            }

            Operation op = atelier.creerOperation(ref, des, type, eq.getRefEquipement(), duree);
            atelier.ajouterOperationALaGamme(gammeSelectionnee.getRefGamme(), op.getRefOperation());

            try (Connection con = ConnectionPool.getConnection()) {
                op.saveInDB(con);
                gammeSelectionnee.updateInDB(con);
            }

            rafraichirOperations();
            gridGammes.getDataProvider().refreshItem(gammeSelectionnee);
            tfRefOp.clear();
            tfDOp.clear();
            tfTypeOp.clear();
            cbEquipementOp.clear();
            nfDureeOp.clear();
            Notification.show("Opération ajoutée en BDD !");
        } catch (IllegalArgumentException | SQLException ex) {
            Notification.show("Erreur : " + ex.getMessage());
        }
    }

    private void supprimerOperation() {
        if (gammeSelectionnee == null) {
            return;
        }
        Operation op = gridOperations.asSingleSelect().getValue();
        if (op == null) {
            return;
        }
        try {
            atelier.retirerOperationDeLaGamme(gammeSelectionnee.getRefGamme(), op.getRefOperation());

            try (Connection con = ConnectionPool.getConnection()) {
                gammeSelectionnee.updateInDB(con);
            }

            rafraichirOperations();
            gridGammes.getDataProvider().refreshItem(gammeSelectionnee);
            Notification.show("Opération retirée !");
        } catch (IllegalArgumentException | SQLException ex) {
            Notification.show("Erreur : " + ex.getMessage());
        }
    }

    private void rafraichirOperations() {
        if (gammeSelectionnee != null) {
            gridOperations.setItems(gammeSelectionnee.getListeOperations());
        } else {
            gridOperations.setItems();
        }
    }

    public void rafraichir() {
        gridProduits.setItems(atelier.getProduits());
        cbProduitGamme.setItems(atelier.getProduits());
        gridGammes.setItems(atelier.getGammes());

        List<Equipement> equipements = new ArrayList<>();
        equipements.addAll(atelier.getMachines());
        equipements.addAll(atelier.getPostes());
        cbEquipementOp.setItems(equipements);

        rafraichirOperations();
    }
}