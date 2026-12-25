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
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.listbox.MultiSelectListBox;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.tabs.Tab;
import com.vaadin.flow.component.tabs.Tabs;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.data.value.ValueChangeMode;
import fr.insa.beuvron.utils.database.ConnectionPool;
import fr.insa.toto.model.Atelier;
import fr.insa.toto.model.Gamme;
import fr.insa.toto.model.Machine;
import fr.insa.toto.model.Operateur;
import fr.insa.toto.model.Operation;
import fr.insa.toto.model.Poste;
import fr.insa.toto.model.Produit;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

public class VueRequetes extends VerticalLayout {

    private final Atelier atelier;
    private final VerticalLayout contenuOnglet = new VerticalLayout();

    public VueRequetes(Atelier atelier) {
        this.atelier = atelier;
        setSizeFull();
        setPadding(true);
        setSpacing(true);

        H2 titre = new H2("Requêtes métier");
        titre.getStyle().set("color", "#4A4E69").set("margin", "0");

        Tab tab1 = new Tab("1. Produits");
        Tab tab2 = new Tab("2. Coût gamme");
        Tab tab3 = new Tab("3. Durée gamme");
        Tab tab4 = new Tab("4. Machines / op.");
        Tab tab5 = new Tab("5. Créer poste");
        Tab tab6 = new Tab("6. Opérateurs / machine");

        Tabs tabs = new Tabs(tab1, tab2, tab3, tab4, tab5, tab6);
        tabs.setWidthFull();

        contenuOnglet.setSizeFull();
        contenuOnglet.setPadding(true);
        contenuOnglet.getStyle()
                .set("background-color", "#FFFFFF")
                .set("border-radius", "12px")
                .set("border", "1px solid #EAE4E9");

        tabs.addSelectedChangeListener(e -> {
            Tab selected = e.getSelectedTab();
            contenuOnglet.removeAll();
            if (selected == tab1) {
                contenuOnglet.add(creerOngletProduits());
            } else if (selected == tab2) {
                contenuOnglet.add(creerOngletCoutGamme());
            } else if (selected == tab3) {
                contenuOnglet.add(creerOngletDureeGamme());
            } else if (selected == tab4) {
                contenuOnglet.add(creerOngletMachinesPourOp());
            } else if (selected == tab5) {
                contenuOnglet.add(creerOngletCreerPoste());
            } else if (selected == tab6) {
                contenuOnglet.add(creerOngletOperateursPourMachine());
            }
        });

        add(titre, tabs, contenuOnglet);
        setFlexGrow(1, contenuOnglet);

        // Afficher le premier onglet par défaut
        contenuOnglet.add(creerOngletProduits());
    }

    public void rafraichir() {
        // Les onglets relisent directement depuis atelier à chaque clic
    }

    // --- 1. Rechercher des produits (par critères) ---
    private VerticalLayout creerOngletProduits() {
        VerticalLayout layout = new VerticalLayout();
        layout.setSizeFull();
        layout.setPadding(false);

        TextField critereCode = new TextField("Code contient");
        critereCode.setClearButtonVisible(true);
        critereCode.setValueChangeMode(ValueChangeMode.LAZY);

        TextField critereDes = new TextField("Désignation contient");
        critereDes.setClearButtonVisible(true);
        critereDes.setValueChangeMode(ValueChangeMode.LAZY);

        Grid<Produit> grid = new Grid<>(Produit.class, false);
        grid.setWidthFull();
        grid.addColumn(Produit::getCodeProduit).setHeader("Code").setSortable(true);
        grid.addColumn(Produit::getDproduit).setHeader("Désignation").setSortable(true);

        Runnable filtrer = () -> {
            String c = critereCode.getValue() != null ? critereCode.getValue().trim().toLowerCase() : "";
            String d = critereDes.getValue() != null ? critereDes.getValue().trim().toLowerCase() : "";
            List<Produit> res = atelier.getProduits().stream()
                    .filter(p -> (c.isEmpty() || (p.getCodeProduit() != null && p.getCodeProduit().toLowerCase().contains(c)))
                            && (d.isEmpty() || (p.getDproduit() != null && p.getDproduit().toLowerCase().contains(d))))
                    .collect(Collectors.toList());
            grid.setItems(res);
        };

        critereCode.addValueChangeListener(e -> filtrer.run());
        critereDes.addValueChangeListener(e -> filtrer.run());
        filtrer.run();

        Button btnReset = new Button("Réinitialiser", e -> {
            critereCode.clear();
            critereDes.clear();
        });

        HorizontalLayout filtres = new HorizontalLayout(critereCode, critereDes, btnReset);
        filtres.setDefaultVerticalComponentAlignment(Alignment.END);

        layout.add(filtres, grid);
        layout.setFlexGrow(1, grid);
        return layout;
    }

    // --- 2. Calculer le coût d'une gamme ---
    private VerticalLayout creerOngletCoutGamme() {
        VerticalLayout layout = new VerticalLayout();
        layout.setPadding(false);

        ComboBox<Gamme> combo = new ComboBox<>("Choisir une gamme");
        combo.setItemLabelGenerator(g -> g.getRefGamme()
                + (g.getProduit() != null ? " — " + g.getProduit().getDproduit() : ""));
        combo.setItems(atelier.getGammes());
        combo.setWidth("340px");

        Div resultat = creerCarteResultat("Sélectionnez une gamme", "#FDE2E4", "#9D174D");

        combo.addValueChangeListener(e -> {
            Gamme g = e.getValue();
            if (g != null) {
                resultat.removeAll();
                resultat.add(new Span(String.format("Coût total de la gamme %s : %.2f €",
                        g.getRefGamme(), g.coutGamme())));
            }
        });

        layout.add(combo, resultat);
        return layout;
    }

    // --- 3. Calculer la durée d'une gamme ---
    private VerticalLayout creerOngletDureeGamme() {
        VerticalLayout layout = new VerticalLayout();
        layout.setPadding(false);

        ComboBox<Gamme> combo = new ComboBox<>("Choisir une gamme");
        combo.setItemLabelGenerator(g -> g.getRefGamme()
                + (g.getProduit() != null ? " — " + g.getProduit().getDproduit() : ""));
        combo.setItems(atelier.getGammes());
        combo.setWidth("340px");

        Div resultat = creerCarteResultat("Sélectionnez une gamme", "#E2ECE9", "#2D6A4F");

        combo.addValueChangeListener(e -> {
            Gamme g = e.getValue();
            if (g != null) {
                resultat.removeAll();
                resultat.add(new Span(String.format("Durée totale de la gamme %s : %.1f h",
                        g.getRefGamme(), g.dureeGamme())));
            }
        });

        layout.add(combo, resultat);
        return layout;
    }

    // --- 4. Rechercher des machines disponibles pour une opération ---
    private VerticalLayout creerOngletMachinesPourOp() {
        VerticalLayout layout = new VerticalLayout();
        layout.setSizeFull();
        layout.setPadding(false);

        ComboBox<Operation> comboOp = new ComboBox<>("Choisir une opération");
        comboOp.setItems(atelier.getOperations());
        comboOp.setItemLabelGenerator(Operation::getRefOperation);
        comboOp.setWidth("320px");

        Grid<Machine> grid = new Grid<>(Machine.class, false);
        grid.setWidthFull();
        grid.addColumn(Machine::getRefEquipement).setHeader("Réf. Machine").setSortable(true);
        grid.addColumn(Machine::getdEquipement).setHeader("Désignation").setSortable(true);

        comboOp.addValueChangeListener(e -> {
            Operation op = e.getValue();
            if (op == null) {
                grid.setItems();
                return;
            }
            List<Machine> dispos = atelier.getMachines().stream()
                    .filter(m -> op.getEquipement() == null
                            || m.getRefEquipement().equals(op.getEquipement().getRefEquipement()))
                    .collect(Collectors.toList());
            grid.setItems(dispos);
        });

        layout.add(comboOp, grid);
        layout.setFlexGrow(1, grid);
        return layout;
    }

    // --- 5. Créer un Poste (ensemble de machines) ---
    private VerticalLayout creerOngletCreerPoste() {
        VerticalLayout layout = new VerticalLayout();
        layout.setPadding(false);

        TextField champRef = new TextField("Référence du poste");
        TextField champDes = new TextField("Désignation");

        MultiSelectListBox<Machine> listeMachines = new MultiSelectListBox<>();
        listeMachines.setItems(atelier.getMachines());
        listeMachines.setItemLabelGenerator(m -> m.getRefEquipement() + " - " + m.getdEquipement());
        listeMachines.setMaxHeight("220px");
        listeMachines.getStyle()
                .set("border", "1px solid #EAE4E9")
                .set("border-radius", "8px")
                .set("padding", "6px");

        Button btnCreer = new Button("Créer le poste", e -> {
            String ref = champRef.getValue().trim();
            String des = champDes.getValue().trim();
            Set<Machine> choisies = listeMachines.getSelectedItems();
            if (ref.isEmpty() || des.isEmpty() || choisies.isEmpty()) {
                Notification.show("Renseignez la référence, la désignation et au moins une machine.");
                return;
            }
            try (Connection con = ConnectionPool.getConnection()) {
                Poste poste = new Poste(ref, des); // <-- adapte si constructeur différent
                for (Machine m : choisies) {
                    poste.ajouterMachine(m); // <-- adapte si nom différent
                }
                poste.saveInDB(con);
                atelier.getPostes().add(poste);
                champRef.clear();
                champDes.clear();
                listeMachines.deselectAll();
                Notification.show("Poste « " + ref + " » créé avec " + choisies.size() + " machine(s).");
            } catch (SQLException ex) {
                Notification.show("Erreur BDD : " + ex.getMessage(), 5000, Notification.Position.MIDDLE);
            }
        });
        btnCreer.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        btnCreer.getStyle().set("background-color", "#A8DADC").set("color", "#1D3557");

        layout.add(new HorizontalLayout(champRef, champDes), new Span("Machines à regrouper :"), listeMachines, btnCreer);
        return layout;
    }

    // --- 6. Rechercher les Opérateurs pour une machine donnée ---
    private VerticalLayout creerOngletOperateursPourMachine() {
        VerticalLayout layout = new VerticalLayout();
        layout.setSizeFull();
        layout.setPadding(false);

        ComboBox<Machine> comboMachine = new ComboBox<>("Choisir une machine");
        comboMachine.setItems(atelier.getMachines());
        comboMachine.setItemLabelGenerator(m -> m.getRefEquipement() + " - " + m.getdEquipement());
        comboMachine.setWidth("340px");

        Grid<Operateur> grid = new Grid<>(Operateur.class, false);
        grid.setWidthFull();
        grid.addColumn(Operateur::getNom).setHeader("Nom").setSortable(true);
        grid.addColumn(Operateur::getPrenom).setHeader("Prénom").setSortable(true);

        comboMachine.addValueChangeListener(e -> {
            Machine m = e.getValue();
            if (m == null) {
                grid.setItems();
                return;
            }
            List<Operateur> ops = atelier.getOperateurs().stream()
                    .filter(op -> op.estCompetentSur(m))
                    .collect(Collectors.toList());
            grid.setItems(ops);
        });

        layout.add(comboMachine, grid);
        layout.setFlexGrow(1, grid);
        return layout;
    }

    private Div creerCarteResultat(String texte, String fond, String couleur) {
        Div div = new Div(new Span(texte));
        div.getStyle()
                .set("background-color", fond)
                .set("color", couleur)
                .set("padding", "18px 24px")
                .set("border-radius", "12px")
                .set("font-size", "1.2rem")
                .set("font-weight", "600");
        return div;
    }
}