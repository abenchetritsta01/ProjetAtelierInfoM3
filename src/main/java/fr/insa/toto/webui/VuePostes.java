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
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.combobox.MultiSelectComboBox;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.TextField;
import fr.insa.beuvron.utils.database.ConnectionPool;
import fr.insa.toto.model.Atelier;
import fr.insa.toto.model.EtatMachine;
import fr.insa.toto.model.Machine;
import fr.insa.toto.model.Poste;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.stream.Collectors;

public class VuePostes extends VerticalLayout {

    private final Atelier atelier;
    private final Grid<Poste> grid = new Grid<>(Poste.class, false);
    private final TextField tfFiltre = new TextField("Filtrer par référence ou désignation");
    private final TextField tfRef = new TextField("Référence");
    private final TextField tfDesignation = new TextField("Désignation");
    private final MultiSelectComboBox<Machine> mscMachines = new MultiSelectComboBox<>("Machines du poste");
    private final VerticalLayout form = new VerticalLayout();

    public VuePostes(Atelier atelier) {
        this.atelier = atelier;
        this.setWidthFull();

        tfFiltre.setClearButtonVisible(true);
        tfFiltre.setWidth("320px");
        tfFiltre.addValueChangeListener(e -> rafraichir());

        grid.addColumn(Poste::getRefPoste).setHeader("Référence").setSortable(true);
        grid.addColumn(Poste::getdPoste).setHeader("Désignation").setSortable(true);
        grid.addColumn(p -> String.format("%.2f €/h", p.getCoutHoraire()))
                .setHeader("Coût horaire")
                .setSortable(true);
        grid.addColumn(p -> p.getListeMachines().stream()
                .map(Machine::getRefMachine)
                .collect(Collectors.joining(", ")))
                .setHeader("Machines");
        grid.setWidthFull();

        mscMachines.setItemLabelGenerator(m -> m.getRefMachine() + " - " + m.getdMachine());
        mscMachines.setWidth("380px");

        HorizontalLayout ligne1 = new HorizontalLayout(tfRef, tfDesignation);
        HorizontalLayout ligne2 = new HorizontalLayout(mscMachines);

        grid.addSelectionListener(event -> {
            event.getFirstSelectedItem().ifPresentOrElse(p -> {
                tfRef.setValue(p.getRefPoste());
                tfRef.setEnabled(false);
                tfDesignation.setValue(p.getdPoste());
                mscMachines.setValue(new HashSet<>(p.getListeMachines()));
            }, this::viderFormulaire);
        });

        Button btnAjouter = new Button("Ajouter", e -> ajouterPoste());
        Button btnModifier = new Button("Modifier", e -> modifierPoste());
        Button btnSupprimer = new Button("Supprimer", e -> supprimerPoste());
        Button btnVider = new Button("Nouveau / Vider", e -> {
            grid.deselectAll();
            viderFormulaire();
        });

        HorizontalLayout boutons = new HorizontalLayout(btnAjouter, btnModifier, btnSupprimer, btnVider);
        form.setPadding(false);
        form.add(ligne1, ligne2, boutons);

        this.add(tfFiltre, grid, form);
        rafraichir();
    }

    private void ajouterPoste() {
        String ref = tfRef.getValue().trim();
        String des = tfDesignation.getValue().trim();
        if (ref.isEmpty() || des.isEmpty()) {
            Notification.show("Veuillez renseigner la référence et la désignation.");
            return;
        }
        try {
            if (mscMachines.getValue().isEmpty()) {
                throw new IllegalArgumentException("Sélectionnez au moins une machine.");
            }
            Poste p = new Poste(ref, des);
            for (Machine m : mscMachines.getValue()) {
                p.ajouterMachine(m);
            }
            try (Connection con = ConnectionPool.getConnection()) {
                p.saveInDB(con);
            }

            rafraichir();
            viderFormulaire();
            Notification.show("Poste ajouté en BDD !");
        } catch (IllegalArgumentException | SQLException ex) {
            Notification.show("Erreur : " + ex.getMessage());
        }
    }

    private void modifierPoste() {
        if (grid.asSingleSelect().getValue() == null) {
            Notification.show("Sélectionnez un poste à modifier.");
            return;
        }
        String ref = tfRef.getValue().trim();
        String des = tfDesignation.getValue().trim();
        if (ref.isEmpty() || des.isEmpty()) {
            Notification.show("Sélectionnez un poste et renseignez la désignation.");
            return;
        }
        try {
            if (mscMachines.getValue().isEmpty()) {
                throw new IllegalArgumentException("Sélectionnez au moins une machine.");
            }
            Poste p = new Poste(ref, des);
            for (Machine m : mscMachines.getValue()) {
                p.ajouterMachine(m);
            }
            try (Connection con = ConnectionPool.getConnection()) {
                try (PreparedStatement ps = con.prepareStatement(
                        "SELECT RefOperation, Type FROM Operation WHERE RefEquipement = ?")) {
                    ps.setString(1, ref);
                    try (ResultSet rs = ps.executeQuery()) {
                        while (rs.next()) {
                            String type = rs.getString("Type");
                            if (p.getListeMachines().stream().noneMatch(m -> m.getType().equalsIgnoreCase(type))) {
                                throw new IllegalArgumentException("Gardez une machine de type " + type
                                        + " pour l'opération " + rs.getString("RefOperation"));
                            }
                        }
                    }
                }
                p.updateInDB(con);
            }

            rafraichir();
            Notification.show("Poste modifié en BDD !");
        } catch (IllegalArgumentException | SQLException ex) {
            Notification.show("Erreur : " + ex.getMessage());
        }
    }

    private void supprimerPoste() {
        try {
            Poste p = grid.asSingleSelect().getValue();
            if (p == null) {
                Notification.show("Sélectionnez un poste à supprimer.");
                return;
            }
            try (Connection con = ConnectionPool.getConnection()) {
                p.deleteInDB(con);
            }

            rafraichir();
            viderFormulaire();
            Notification.show("Poste supprimé de la BDD !");
        } catch (IllegalArgumentException | SQLException ex) {
            Notification.show("Erreur : " + ex.getMessage());
        }
    }

    private void viderFormulaire() {
        tfRef.clear();
        tfRef.setEnabled(true);
        tfDesignation.clear();
        mscMachines.clear();
    }
public void rafraichir() {
        List<Machine> machines = new ArrayList<>();
        List<Poste> liste = new ArrayList<>();

        try (Connection con = ConnectionPool.getConnection()) {
            // 1. Chargement des machines depuis la BDD pour le menu déroulant
            String sqlMachines = "SELECT e.RefEquipement, e.dEquipement, m.Type, m.Cout, m.X, m.Y, m.Etat "
                    + "FROM Machine m "
                    + "JOIN Equipement e ON m.RefEquipement = e.RefEquipement "
                    + "ORDER BY e.RefEquipement";
            try (PreparedStatement pst = con.prepareStatement(sqlMachines);
                 ResultSet rs = pst.executeQuery()) {
                while (rs.next()) {
                    String etatStr = rs.getString("Etat");
                    EtatMachine etat = etatStr != null ? EtatMachine.valueOf(etatStr) : EtatMachine.DISPONIBLE;
                    machines.add(new Machine(
                            rs.getString("RefEquipement"),
                            rs.getString("dEquipement"),
                            rs.getString("Type"),
                            rs.getFloat("Cout"),
                            rs.getFloat("X"),
                            rs.getFloat("Y"),
                            etat
                    ));
                }
            }

            // 2. Chargement des postes avec leurs machines via Poste.findByRef
            try (PreparedStatement pst = con.prepareStatement("SELECT RefEquipement FROM Poste ORDER BY RefEquipement");
                 ResultSet rs = pst.executeQuery()) {
                while (rs.next()) {
                    Poste p = Poste.findByRef(con, rs.getString("RefEquipement"));
                    if (p != null) {
                        liste.add(p);
                    }
                }
            }
        } catch (SQLException ex) {
            Notification.show("Erreur BDD : " + ex.getMessage());
        }

        mscMachines.setItems(machines);

        String filtre = tfFiltre.getValue() != null ? tfFiltre.getValue().trim().toLowerCase() : "";
        if (!filtre.isEmpty()) {
            liste = liste.stream()
                    .filter(p -> p.getRefPoste().toLowerCase().contains(filtre)
                            || p.getdPoste().toLowerCase().contains(filtre))
                    .collect(Collectors.toList());
        }
        grid.setItems(liste);
    }

    public void setLectureSeule(boolean lectureSeule) {
        form.setVisible(!lectureSeule);
    }
}