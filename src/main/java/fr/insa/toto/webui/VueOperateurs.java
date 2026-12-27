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
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.combobox.MultiSelectComboBox;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.TextField;
import fr.insa.beuvron.utils.database.ConnectionPool;
import fr.insa.toto.model.Atelier;
import fr.insa.toto.model.EtatMachine;
import fr.insa.toto.model.EtatOperateur;
import fr.insa.toto.model.Machine;
import fr.insa.toto.model.Operateur;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.stream.Collectors;

public class VueOperateurs extends VerticalLayout {

    private final Atelier atelier;
    private final Grid<Operateur> grid = new Grid<>(Operateur.class, false);
    private final ComboBox<Machine> filtreMachine = new ComboBox<>("Filtrer par machine compétente");

    private final TextField tfCode = new TextField("Code");
    private final TextField tfNom = new TextField("Nom");
    private final TextField tfPrenom = new TextField("Prénom");
    private final ComboBox<EtatOperateur> cbEtat = new ComboBox<>("État");
    private final MultiSelectComboBox<Machine> mscCompetences = new MultiSelectComboBox<>("Machines compétentes");
    private final VerticalLayout form = new VerticalLayout();

    public VueOperateurs(Atelier atelier) {
        this.atelier = atelier;
        this.setWidthFull();

        filtreMachine.setItemLabelGenerator(m -> m.getRefMachine() + " - " + m.getdMachine());
        filtreMachine.setClearButtonVisible(true);
        filtreMachine.setWidth("320px");
        filtreMachine.addValueChangeListener(e -> rafraichir());

        grid.addColumn(Operateur::getCode).setHeader("Code").setSortable(true);
        grid.addColumn(Operateur::getNom).setHeader("Nom").setSortable(true);
        grid.addColumn(Operateur::getPrenom).setHeader("Prénom").setSortable(true);
        grid.addColumn(Operateur::getEtat).setHeader("État").setSortable(true);
        grid.addColumn(o -> o.getMachinesCompetentes().stream()
                .map(Machine::getRefMachine)
                .collect(Collectors.joining(", ")))
                .setHeader("Compétences (machines)");
        grid.setWidthFull();

        cbEtat.setItems(EtatOperateur.values());
        cbEtat.setValue(EtatOperateur.DISPONIBLE);

        mscCompetences.setItemLabelGenerator(m -> m.getRefMachine() + " - " + m.getdMachine());
        mscCompetences.setWidth("350px");

        HorizontalLayout ligne1 = new HorizontalLayout(tfCode, tfNom, tfPrenom, cbEtat);
        HorizontalLayout ligne2 = new HorizontalLayout(mscCompetences);

        grid.addSelectionListener(event -> {
            event.getFirstSelectedItem().ifPresentOrElse(o -> {
                tfCode.setValue(o.getCode());
                tfCode.setEnabled(false);
                tfNom.setValue(o.getNom());
                tfPrenom.setValue(o.getPrenom());
                cbEtat.setValue(o.getEtat());
                mscCompetences.setValue(new HashSet<>(o.getMachinesCompetentes()));
            }, this::viderFormulaire);
        });

        Button btnAjouter = new Button("Ajouter", e -> ajouterOperateur());
        Button btnModifier = new Button("Modifier", e -> modifierOperateur());
        Button btnSupprimer = new Button("Supprimer", e -> supprimerOperateur());
        Button btnVider = new Button("Nouveau / Vider", e -> {
            grid.deselectAll();
            viderFormulaire();
        });

        HorizontalLayout boutons = new HorizontalLayout(btnAjouter, btnModifier, btnSupprimer, btnVider);
        form.setPadding(false);
        form.add(ligne1, ligne2, boutons);

        this.add(filtreMachine, grid, form);
        rafraichir();
    }

    private void ajouterOperateur() {
        try {
            if (tfCode.getValue().isBlank() || tfNom.getValue().isBlank()
                    || tfPrenom.getValue().isBlank() || cbEtat.getValue() == null) {
                throw new IllegalArgumentException("Code, nom, prénom et état obligatoires.");
            }
            Operateur o = new Operateur(
                    tfCode.getValue(),
                    tfNom.getValue(),
                    tfPrenom.getValue(),
                    cbEtat.getValue()
            );
            for (Machine m : mscCompetences.getValue()) {
                o.ajouterCompetence(m);
            }
            try (Connection con = ConnectionPool.getConnection()) {
                o.saveInDB(con);
            }

            rafraichir();
            viderFormulaire();
            Notification.show("Opérateur ajouté en BDD !");
        } catch (IllegalArgumentException | SQLException ex) {
            Notification.show("Erreur : " + ex.getMessage());
        }
    }

    private void modifierOperateur() {
        if (grid.asSingleSelect().getValue() == null) {
            Notification.show("Sélectionnez un opérateur à modifier.");
            return;
        }
        try {
            if (tfCode.getValue().isBlank() || tfNom.getValue().isBlank()
                    || tfPrenom.getValue().isBlank() || cbEtat.getValue() == null) {
                throw new IllegalArgumentException("Code, nom, prénom et état obligatoires.");
            }
            Operateur o = new Operateur(
                    tfCode.getValue(),
                    tfNom.getValue(),
                    tfPrenom.getValue(),
                    cbEtat.getValue()
            );
            for (Machine m : mscCompetences.getValue()) {
                o.ajouterCompetence(m);
            }
            try (Connection con = ConnectionPool.getConnection()) {
                o.updateInDB(con);
            }

            rafraichir();
            Notification.show("Opérateur modifié en BDD !");
        } catch (IllegalArgumentException | SQLException ex) {
            Notification.show("Erreur : " + ex.getMessage());
        }
    }

    private void supprimerOperateur() {
        try {
            Operateur o = grid.asSingleSelect().getValue();
            if (o == null) {
                Notification.show("Sélectionnez un opérateur à supprimer.");
                return;
            }
            try (Connection con = ConnectionPool.getConnection()) {
                o.deleteInDB(con);
            }

            rafraichir();
            viderFormulaire();
            Notification.show("Opérateur supprimé de la BDD !");
        } catch (IllegalArgumentException | SQLException ex) {
            Notification.show("Erreur : " + ex.getMessage());
        }
    }

    private void viderFormulaire() {
        tfCode.clear();
        tfCode.setEnabled(true);
        tfNom.clear();
        tfPrenom.clear();
        cbEtat.setValue(EtatOperateur.DISPONIBLE);
        mscCompetences.clear();
    }

    public void rafraichir() {
        List<Machine> machines = new ArrayList<>();
        List<Operateur> liste = new ArrayList<>();

        try (Connection con = ConnectionPool.getConnection()) {
            // 1. Chargement des machines depuis la BDD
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

            // 2. Chargement des opérateurs avec leurs compétences via findByRef
            try (PreparedStatement pst = con.prepareStatement("SELECT Code FROM Operateur ORDER BY Code");
                 ResultSet rs = pst.executeQuery()) {
                while (rs.next()) {
                    Operateur o = Operateur.findByRef(con, rs.getString("Code"));
                    if (o != null) {
                        liste.add(o);
                    }
                }
            }
        } catch (SQLException ex) {
            Notification.show("Erreur BDD : " + ex.getMessage());
        }

        Machine filtreActuel = filtreMachine.getValue();
        filtreMachine.setItems(machines);
        if (filtreActuel != null) {
            machines.stream()
                    .filter(m -> m.getRefMachine().equals(filtreActuel.getRefMachine()))
                    .findFirst()
                    .ifPresent(filtreMachine::setValue);
        }
        mscCompetences.setItems(machines);

        if (filtreMachine.getValue() != null) {
            Machine mFiltre = filtreMachine.getValue();
            liste = liste.stream()
                    .filter(o -> o.estCompetentSur(mFiltre))
                    .collect(Collectors.toList());
        }
        grid.setItems(liste);
    }

    public void setLectureSeule(boolean lectureSeule) {
        form.setVisible(!lectureSeule);
    }
}