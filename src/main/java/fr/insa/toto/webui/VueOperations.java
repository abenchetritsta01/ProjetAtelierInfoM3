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
import com.vaadin.flow.component.textfield.NumberField;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.data.value.ValueChangeMode;
import fr.insa.beuvron.utils.database.ConnectionPool;
import fr.insa.toto.model.Atelier;
import fr.insa.toto.model.Equipement;
import fr.insa.toto.model.Machine;
import fr.insa.toto.model.Operation;
import fr.insa.toto.model.Poste;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

public class VueOperations extends VerticalLayout {

    private final Atelier atelier;
    private final Grid<Operation> grid = new Grid<>(Operation.class, false);
    private final TextField filtre = new TextField();

    private final TextField champRef = new TextField("Réf. Opération");
    private final TextField champDes = new TextField("Désignation");
    private final TextField champType = new TextField("Type (ex: Découpe)");
    private final NumberField champDuree = new NumberField("Durée (heures)");
    private final ComboBox<Equipement> champEquipement = new ComboBox<>("Équipement");
    private final VerticalLayout form = new VerticalLayout();

    private Operation operationSelectionnee = null;

    public VueOperations(Atelier atelier) {
        this.atelier = atelier;
        setSizeFull();
        setPadding(true);
        setSpacing(true);

        H2 titre = new H2("Opérations");

        // Filtre
        filtre.setPlaceholder("Rechercher une opération...");
        filtre.setClearButtonVisible(true);
        filtre.setValueChangeMode(ValueChangeMode.LAZY);
        filtre.addValueChangeListener(e -> rafraichir());

        champDuree.setMin(0);
        champDuree.setStep(0.5);

        champEquipement.setItemLabelGenerator(eq ->
                eq.getRefEquipement() + " - " + (eq.getdEquipement() != null ? eq.getdEquipement() : "")
        );

        // Tableau
        grid.setWidthFull();
        setFlexGrow(1, grid);
        grid.addColumn(Operation::getRefOperation).setHeader("Réf.").setSortable(true);
        grid.addColumn(Operation::getdOperation).setHeader("Désignation").setSortable(true);
        grid.addColumn(Operation::getType).setHeader("Type").setSortable(true);
        grid.addColumn(op -> op.getEquipement() != null ? op.getEquipement().getRefEquipement() : "-")
                .setHeader("Équipement").setSortable(true);
        grid.addColumn(op -> String.format("%.2f h", op.getDureeOperation()))
                .setHeader("Durée").setSortable(true);
        grid.addColumn(op -> String.format("%.2f €", op.getCout()))
                .setHeader("Coût").setSortable(true);

        grid.asSingleSelect().addValueChangeListener(e -> {
            operationSelectionnee = e.getValue();
            if (operationSelectionnee != null) {
                champRef.setValue(operationSelectionnee.getRefOperation() != null ? operationSelectionnee.getRefOperation() : "");
                champRef.setEnabled(false); // clé primaire non modifiable
                champDes.setValue(operationSelectionnee.getdOperation() != null ? operationSelectionnee.getdOperation() : "");
                champType.setValue(operationSelectionnee.getType() != null ? operationSelectionnee.getType() : "");
                champDuree.setValue((double) operationSelectionnee.getDureeOperation());
                champEquipement.setValue(operationSelectionnee.getEquipement());
            } else {
                viderFormulaire();
            }
        });

        // Formulaire CRUD
        Button btnAjouter = new Button("Ajouter", e -> ajouterOperation());
        btnAjouter.addThemeVariants(ButtonVariant.LUMO_PRIMARY);

        Button btnModifier = new Button("Modifier", e -> modifierOperation());
        Button btnSupprimer = new Button("Supprimer", e -> confirmerSuppression());
        btnSupprimer.addThemeVariants(ButtonVariant.LUMO_ERROR);

        Button btnVider = new Button("Nouveau / Vider", e -> {
            grid.deselectAll();
            viderFormulaire();
        });

        HorizontalLayout ligneChamps = new HorizontalLayout(champRef, champDes, champType, champDuree, champEquipement);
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
        List<Equipement> equipements = new ArrayList<>();
        List<Operation> operations = new ArrayList<>();

        try (Connection con = ConnectionPool.getConnection()) {
            // 1. Chargement des machines et postes depuis la BDD pour le ComboBox Équipement
            try (PreparedStatement pst = con.prepareStatement("SELECT RefEquipement FROM Equipement ORDER BY RefEquipement");
                 ResultSet rs = pst.executeQuery()) {
                while (rs.next()) {
                    String refEq = rs.getString("RefEquipement");
                    Equipement eq = Machine.findByRef(con, refEq);
                    if (eq == null) {
                        eq = Poste.findByRef(con, refEq);
                    }
                    if (eq != null) {
                        equipements.add(eq);
                    }
                }
            }

            // 2. Chargement des opérations depuis la BDD via Operation.findByRef
            try (PreparedStatement pst = con.prepareStatement("SELECT RefOperation FROM Operation ORDER BY RefOperation");
                 ResultSet rs = pst.executeQuery()) {
                while (rs.next()) {
                    Operation op = Operation.findByRef(con, rs.getString("RefOperation"));
                    if (op != null) {
                        operations.add(op);
                    }
                }
            }
        } catch (SQLException ex) {
            Notification.show("Erreur BDD : " + ex.getMessage(), 5000, Notification.Position.MIDDLE);
        }

        champEquipement.setItems(equipements);

        String texte = filtre.getValue() != null ? filtre.getValue().trim().toLowerCase() : "";
        List<Operation> filtres = operations.stream()
                .filter(op -> texte.isEmpty()
                        || (op.getRefOperation() != null && op.getRefOperation().toLowerCase().contains(texte))
                        || (op.getdOperation() != null && op.getdOperation().toLowerCase().contains(texte))
                        || (op.getType() != null && op.getType().toLowerCase().contains(texte)))
                .collect(Collectors.toList());
        grid.setItems(filtres);
    }

    private void viderFormulaire() {
        champRef.clear();
        champRef.setEnabled(true);
        champDes.clear();
        champType.clear();
        champDuree.clear();
        champEquipement.clear();
        operationSelectionnee = null;
    }

    private boolean operationValide(String type, Double duree, Equipement eq) {
        if (type.isBlank() || eq == null) {
            Notification.show("Renseignez le type et choisissez un équipement.");
            return false;
        }
        if (duree == null || !Float.isFinite(duree.floatValue()) || duree.floatValue() <= 0) {
            Notification.show("La durée doit être strictement positive.");
            return false;
        }
        boolean compatible = eq instanceof Machine machine && type.equalsIgnoreCase(machine.getType())
                || eq instanceof Poste poste && poste.getListeMachines().stream()
                        .anyMatch(m -> type.equalsIgnoreCase(m.getType()));
        if (!compatible) Notification.show("Cet équipement ne réalise pas ce type d'opération.");
        return compatible;
    }

    private void ajouterOperation() {
        String ref = champRef.getValue().trim();
        String des = champDes.getValue().trim();
        String type = champType.getValue().trim();
        Double dureeVal = champDuree.getValue();
        Equipement eq = champEquipement.getValue();

        if (ref.isEmpty() || des.isEmpty() || dureeVal == null) {
            Notification.show("Veuillez renseigner la référence, la désignation et la durée.");
            return;
        }
        if (!operationValide(type, dureeVal, eq)) return;
        try (Connection con = ConnectionPool.getConnection()) {
            Operation op = new Operation(ref, des, type, eq, dureeVal.floatValue());
            op.saveInDB(con);
            rafraichir();
            viderFormulaire();
            Notification.show("Opération ajoutée.");
        } catch (SQLException ex) {
            Notification.show("Erreur BDD : " + ex.getMessage(), 5000, Notification.Position.MIDDLE);
        }
    }

    private void modifierOperation() {
        if (operationSelectionnee == null) {
            Notification.show("Sélectionnez une opération à modifier.");
            return;
        }
        String des = champDes.getValue().trim();
        String type = champType.getValue().trim();
        Double dureeVal = champDuree.getValue();
        Equipement eq = champEquipement.getValue();

        if (des.isEmpty() || dureeVal == null) {
            Notification.show("Veuillez renseigner la désignation et la durée.");
            return;
        }
        if (!operationValide(type, dureeVal, eq)) return;
        try (Connection con = ConnectionPool.getConnection()) {
            operationSelectionnee.setdOperation(des);
            operationSelectionnee.setType(type);
            operationSelectionnee.setDureeOperation(dureeVal.floatValue());
            operationSelectionnee.setEquipement(eq);
            operationSelectionnee.updateInDB(con);
            rafraichir();
            Notification.show("Opération modifiée.");
        } catch (SQLException ex) {
            Notification.show("Erreur BDD : " + ex.getMessage(), 5000, Notification.Position.MIDDLE);
        }
    }

    private void confirmerSuppression() {
        if (operationSelectionnee == null) {
            Notification.show("Sélectionnez une opération à supprimer.");
            return;
        }
        Dialog dialog = new Dialog();
        dialog.setHeaderTitle("Supprimer « " + operationSelectionnee.getRefOperation() + " » ?");
        Button confirmer = new Button("Oui, supprimer", e -> {
            try (Connection con = ConnectionPool.getConnection()) {
                operationSelectionnee.deleteInDB(con);
                rafraichir();
                viderFormulaire();
                Notification.show("Opération supprimée.");
            } catch (SQLException ex) {
                Notification.show("Erreur BDD : " + ex.getMessage(), 5000, Notification.Position.MIDDLE);
            }
            dialog.close();
        });
        confirmer.addThemeVariants(ButtonVariant.LUMO_PRIMARY, ButtonVariant.LUMO_ERROR);
        dialog.getFooter().add(new Button("Annuler", e -> dialog.close()), confirmer);
        dialog.open();
    }

    public void setLectureSeule(boolean lectureSeule) {
        form.setVisible(!lectureSeule);
        }
}
        