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
import com.vaadin.flow.component.combobox.MultiSelectComboBox;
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
import fr.insa.toto.model.Gamme;
import fr.insa.toto.model.Operation;
import fr.insa.toto.model.Produit;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.stream.Collectors;

public class VueGammes extends VerticalLayout {

    private final Atelier atelier;
    private final Grid<Gamme> grid = new Grid<>(Gamme.class, false);
    private final TextField filtre = new TextField();
    private final ComboBox<Produit> champProduit = new ComboBox<>("Produit");
    private final TextField champRefGamme = new TextField("Référence de la gamme");
    private final MultiSelectComboBox<Operation> mscOperations = new MultiSelectComboBox<>("Opérations de la gamme");
    private Gamme gammeSelectionnee = null;
    private List<Gamme> toutesGammes = new ArrayList<>();
    private final VerticalLayout form = new VerticalLayout();

    public VueGammes(Atelier atelier) {
        this.atelier = atelier;
        setSizeFull();
        setPadding(true);
        setSpacing(true);

        H2 titre = new H2("Gammes");

        filtre.setPlaceholder("Rechercher par réf. ou produit...");
        filtre.setClearButtonVisible(true);
        filtre.setValueChangeMode(ValueChangeMode.LAZY);
        filtre.setWidth("300px");
        filtre.addValueChangeListener(e -> appliquerFiltre());

        champProduit.setItemLabelGenerator(p ->
                p.getCodeProduit() + " - " + (p.getDproduit() != null ? p.getDproduit() : "")
        );

        mscOperations.setItemLabelGenerator(op ->
                op.getRefOperation() + " - " + (op.getdOperation() != null ? op.getdOperation() : "")
        );
        mscOperations.setWidth("360px");

        // Tableau
        grid.setWidthFull();
        setFlexGrow(1, grid);
        grid.addColumn(Gamme::getRefGamme).setHeader("Réf. Gamme").setSortable(true);
        grid.addColumn(g -> g.getProduit() != null ? g.getProduit().getDproduit() : "-")
                .setHeader("Produit").setSortable(true);
        grid.addColumn(g -> g.getListeOperations() != null ? g.getListeOperations().size() : 0)
                .setHeader("Étapes").setSortable(true);
        grid.addColumn(g -> String.format("%.1f h", g.dureeGamme()))
                .setHeader("Durée").setSortable(true);
        grid.addColumn(g -> String.format("%.2f €", g.coutGamme()))
                .setHeader("Coût").setSortable(true);

        grid.asSingleSelect().addValueChangeListener(e -> {
            gammeSelectionnee = e.getValue();
            if (gammeSelectionnee != null) {
                champRefGamme.setValue(gammeSelectionnee.getRefGamme() != null ? gammeSelectionnee.getRefGamme() : "");
                champRefGamme.setEnabled(false);
                champProduit.setValue(gammeSelectionnee.getProduit());
                mscOperations.setValue(new HashSet<>(gammeSelectionnee.getListeOperations()));
            } else {
                viderFormulaire();
            }
        });

        // Formulaire CRUD
        Button btnAjouter = new Button("Ajouter", e -> ajouterGamme());
        btnAjouter.addThemeVariants(ButtonVariant.LUMO_PRIMARY);

        Button btnModifier = new Button("Modifier", e -> modifierGamme());
        Button btnSupprimer = new Button("Supprimer", e -> confirmerSuppression());
        btnSupprimer.addThemeVariants(ButtonVariant.LUMO_ERROR);

        Button btnVider = new Button("Nouveau / Vider", e -> {
            grid.deselectAll();
            viderFormulaire();
        });

        HorizontalLayout ligneChamps = new HorizontalLayout(champRefGamme, champProduit, mscOperations);
        ligneChamps.setDefaultVerticalComponentAlignment(Alignment.END);
        ligneChamps.setWidthFull();

        HorizontalLayout ligneBoutons = new HorizontalLayout(btnAjouter, btnModifier, btnSupprimer, btnVider);

        form.add(ligneChamps, ligneBoutons);
        form.setWidthFull();
        form.setSpacing(true);
        form.setPadding(true);

        add(titre, filtre, grid, form);
        rafraichir();
    }

    public void rafraichir() {
        List<Produit> produits = new ArrayList<>();
        List<Operation> operations = new ArrayList<>();
        toutesGammes = new ArrayList<>();

        try (Connection con = ConnectionPool.getConnection()) {
            // 1. Chargement des produits depuis la BDD
            try (PreparedStatement pst = con.prepareStatement("SELECT CodeProduit FROM Produit ORDER BY CodeProduit");
                 ResultSet rs = pst.executeQuery()) {
                while (rs.next()) {
                    Produit p = Produit.findByRef(con, rs.getString("CodeProduit"));
                    if (p != null) {
                        produits.add(p);
                    }
                }
            }

            // 2. Chargement des opérations depuis la BDD
            try (PreparedStatement pst = con.prepareStatement("SELECT RefOperation FROM Operation ORDER BY RefOperation");
                 ResultSet rs = pst.executeQuery()) {
                while (rs.next()) {
                    Operation op = Operation.findByRef(con, rs.getString("RefOperation"));
                    if (op != null) {
                        operations.add(op);
                    }
                }
            }

            // 3. Chargement des gammes depuis la BDD via Gamme.findByRef
            try (PreparedStatement pst = con.prepareStatement("SELECT RefGamme FROM Gamme ORDER BY RefGamme");
                 ResultSet rs = pst.executeQuery()) {
                while (rs.next()) {
                    Gamme g = Gamme.findByRef(con, rs.getString("RefGamme"));
                    if (g != null) {
                        toutesGammes.add(g);
                    }
                }
            }
        } catch (SQLException ex) {
            Notification.show("Erreur BDD : " + ex.getMessage(), 5000, Notification.Position.MIDDLE);
        }

        champProduit.setItems(produits);
        mscOperations.setItems(operations);
        appliquerFiltre();
    }

    private void appliquerFiltre() {
        String texte = filtre.getValue() != null ? filtre.getValue().trim().toLowerCase() : "";
        if (texte.isEmpty()) {
            grid.setItems(toutesGammes);
            return;
        }
        List<Gamme> filtrees = toutesGammes.stream()
                .filter(g -> (g.getRefGamme() != null && g.getRefGamme().toLowerCase().contains(texte))
                        || (g.getProduit() != null && g.getProduit().getDproduit() != null
                                && g.getProduit().getDproduit().toLowerCase().contains(texte))
                        || (g.getProduit() != null && g.getProduit().getCodeProduit() != null
                                && g.getProduit().getCodeProduit().toLowerCase().contains(texte)))
                .collect(Collectors.toList());
        grid.setItems(filtrees);
    }

    private void viderFormulaire() {
        gammeSelectionnee = null;
        champRefGamme.clear();
        champRefGamme.setEnabled(true);
        champProduit.clear();
        mscOperations.clear();
    }

    private void ajouterGamme() {
        String ref = champRefGamme.getValue().trim();
        Produit p = champProduit.getValue();
        if (ref.isEmpty() || p == null) {
            Notification.show("Saisissez une référence et choisissez un produit.");
            return;
        }
        try (Connection con = ConnectionPool.getConnection()) {
            if (mscOperations.getValue().isEmpty()) {
                Notification.show("Sélectionnez au moins une opération.");
                return;
            }
            Gamme g = new Gamme(ref);
            g.setProduit(p);
            for (Operation op : mscOperations.getValue()) {
                g.ajouterOperation(op);
            }
            g.saveInDB(con);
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
            if (mscOperations.getValue().isEmpty()) {
                Notification.show("Sélectionnez au moins une opération.");
                return;
            }
            gammeSelectionnee.setProduit(p);
            gammeSelectionnee.getListeOperations().clear();
            gammeSelectionnee.getListeEquipements().clear();
            for (Operation op : mscOperations.getValue()) {
                gammeSelectionnee.ajouterOperation(op);
            }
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
    public void setLectureSeule(boolean lectureSeule) {
    form.setVisible(!lectureSeule);
}
}