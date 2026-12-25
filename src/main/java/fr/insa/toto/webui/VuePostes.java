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
import fr.insa.toto.model.Machine;
import fr.insa.toto.model.Poste;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

public class VuePostes extends VerticalLayout {

    private final Atelier atelier;
    private final Grid<Poste> grid = new Grid<>(Poste.class, false);
    private final TextField tfFiltre = new TextField("Filtrer par référence ou désignation");

    private final TextField tfRef = new TextField("Référence");
    private final TextField tfDesignation = new TextField("Désignation");
    private final MultiSelectComboBox<Machine> mscMachines = new MultiSelectComboBox<>("Machines du poste");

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

        this.add(tfFiltre, grid, ligne1, ligne2, boutons);
        rafraichir();
    }

    private void ajouterPoste() {
        try {
            String ref = tfRef.getValue().trim();
            String des = tfDesignation.getValue().trim();
            List<String> refsMachines = mscMachines.getValue().stream()
                    .map(Machine::getRefMachine)
                    .collect(Collectors.toList());

            Poste p = atelier.creerPoste(ref, des, refsMachines);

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
        try {
            String ref = tfRef.getValue().trim();
            atelier.modifierPoste(ref, tfDesignation.getValue().trim());

            Poste p = atelier.trouverPoste(ref);
            if (p != null) {
                Set<Machine> selection = mscMachines.getValue();
                List<String> aRetirer = p.getListeMachines().stream()
                        .filter(m -> !selection.contains(m))
                        .map(Machine::getRefMachine)
                        .collect(Collectors.toList());
                for (String refM : aRetirer) {
                    atelier.retirerMachineDuPoste(ref, refM);
                }
                for (Machine m : selection) {
                    if (!p.getListeMachines().contains(m)) {
                        atelier.ajouterMachineAuPoste(ref, m.getRefMachine());
                    }
                }

                try (Connection con = ConnectionPool.getConnection()) {
                    p.updateInDB(con);
                }
            }

            rafraichir();
            Notification.show("Poste modifié en BDD !");
        } catch (IllegalArgumentException | SQLException ex) {
            Notification.show("Erreur : " + ex.getMessage());
        }
    }

    private void supprimerPoste() {
        try {
            String ref = tfRef.getValue().trim();
            Poste p = atelier.trouverPoste(ref);

            atelier.supprimerPoste(ref);

            if (p != null) {
                try (Connection con = ConnectionPool.getConnection()) {
                    p.deleteInDB(con);
                }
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
        mscMachines.setItems(atelier.getMachines());

        List<Poste> liste = atelier.getPostes();
        String filtre = tfFiltre.getValue() != null ? tfFiltre.getValue().trim().toLowerCase() : "";
        if (!filtre.isEmpty()) {
            liste = liste.stream()
                    .filter(p -> p.getRefPoste().toLowerCase().contains(filtre)
                            || p.getdPoste().toLowerCase().contains(filtre))
                    .collect(Collectors.toList());
        }
        grid.setItems(liste);
    }
}
