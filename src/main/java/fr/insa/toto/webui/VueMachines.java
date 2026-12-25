package fr.insa.toto.webui;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.checkbox.Checkbox;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.NumberField;
import com.vaadin.flow.component.textfield.TextField;
import fr.insa.beuvron.utils.database.ConnectionPool;
import fr.insa.toto.model.Atelier;
import fr.insa.toto.model.EtatMachine;
import fr.insa.toto.model.Machine;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.stream.Collectors;

public class VueMachines extends VerticalLayout {

    private final Atelier atelier;
    private final Grid<Machine> grid = new Grid<>(Machine.class, false);
    private final Checkbox filtreDisponibles = new Checkbox("Afficher uniquement les machines disponibles");

    private final TextField tfRef = new TextField("Référence");
    private final TextField tfDesignation = new TextField("Désignation");
    private final TextField tfType = new TextField("Type");
    private final NumberField nfCout = new NumberField("Coût horaire");
    private final NumberField nfX = new NumberField("Position X");
    private final NumberField nfY = new NumberField("Position Y");
    private final ComboBox<EtatMachine> cbEtat = new ComboBox<>("État");

    public VueMachines(Atelier atelier) {
        this.atelier = atelier;
        this.setWidthFull();

        grid.addColumn(Machine::getRefMachine).setHeader("Référence").setSortable(true);
        grid.addColumn(Machine::getdMachine).setHeader("Désignation").setSortable(true);
        grid.addColumn(Machine::getType).setHeader("Type").setSortable(true);
        grid.addColumn(Machine::getCout).setHeader("Coût horaire (€/h)").setSortable(true);
        grid.addColumn(Machine::getX).setHeader("X");
        grid.addColumn(Machine::getY).setHeader("Y");
        grid.addColumn(Machine::getEtat).setHeader("État").setSortable(true);
        grid.setWidthFull();

        filtreDisponibles.addValueChangeListener(e -> rafraichir());

        cbEtat.setItems(EtatMachine.values());
        cbEtat.setValue(EtatMachine.DISPONIBLE);

        HorizontalLayout ligne1 = new HorizontalLayout(tfRef, tfDesignation, tfType, cbEtat);
        HorizontalLayout ligne2 = new HorizontalLayout(nfCout, nfX, nfY);

        grid.addSelectionListener(event -> {
            event.getFirstSelectedItem().ifPresentOrElse(m -> {
                tfRef.setValue(m.getRefMachine());
                tfRef.setEnabled(false);
                tfDesignation.setValue(m.getdMachine());
                tfType.setValue(m.getType());
                nfCout.setValue((double) m.getCout());
                nfX.setValue((double) m.getX());
                nfY.setValue((double) m.getY());
                cbEtat.setValue(m.getEtat());
            }, this::viderFormulaire);
        });

        Button btnAjouter = new Button("Ajouter", e -> ajouterMachine());
        Button btnModifier = new Button("Modifier", e -> modifierMachine());
        Button btnSupprimer = new Button("Supprimer", e -> supprimerMachine());
        Button btnVider = new Button("Nouveau / Vider", e -> {
            grid.deselectAll();
            viderFormulaire();
        });

        HorizontalLayout boutons = new HorizontalLayout(btnAjouter, btnModifier, btnSupprimer, btnVider);

        this.add(filtreDisponibles, grid, ligne1, ligne2, boutons);
        rafraichir();
    }

    private void ajouterMachine() {
        try {
            float cout = nfCout.getValue() != null ? nfCout.getValue().floatValue() : -1f;
            float x = nfX.getValue() != null ? nfX.getValue().floatValue() : 0f;
            float y = nfY.getValue() != null ? nfY.getValue().floatValue() : 0f;

            Machine m = new Machine(
                    tfRef.getValue(),
                    tfDesignation.getValue(),
                    tfType.getValue(),
                    cout, x, y,
                    cbEtat.getValue()
            );
            atelier.ajouterMachine(m);

            try (Connection con = ConnectionPool.getConnection()) {
                m.saveInDB(con);
            }

            rafraichir();
            viderFormulaire();
            Notification.show("Machine ajoutée en BDD !");
        } catch (IllegalArgumentException | SQLException ex) {
            Notification.show("Erreur : " + ex.getMessage());
        }
    }

    private void modifierMachine() {
        try {
            String ref = tfRef.getValue();
            float cout = nfCout.getValue() != null ? nfCout.getValue().floatValue() : -1f;
            float x = nfX.getValue() != null ? nfX.getValue().floatValue() : 0f;
            float y = nfY.getValue() != null ? nfY.getValue().floatValue() : 0f;

            atelier.modifierMachine(ref, tfDesignation.getValue(), tfType.getValue(), cout, x, y);
            atelier.changerEtatMachine(ref, cbEtat.getValue());

            Machine m = atelier.trouverMachine(ref);
            if (m != null) {
                try (Connection con = ConnectionPool.getConnection()) {
                    m.updateInDB(con);
                }
            }

            rafraichir();
            Notification.show("Machine modifiée en BDD !");
        } catch (IllegalArgumentException | SQLException ex) {
            Notification.show("Erreur : " + ex.getMessage());
        }
    }

    private void supprimerMachine() {
        try {
            String ref = tfRef.getValue();
            Machine m = atelier.trouverMachine(ref);

            atelier.supprimerMachine(ref);

            if (m != null) {
                try (Connection con = ConnectionPool.getConnection()) {
                    m.deleteInDB(con);
                }
            }

            rafraichir();
            viderFormulaire();
            Notification.show("Machine supprimée de la BDD !");
        } catch (IllegalArgumentException | SQLException ex) {
            Notification.show("Erreur : " + ex.getMessage());
        }
    }

    private void viderFormulaire() {
        tfRef.clear();
        tfRef.setEnabled(true);
        tfDesignation.clear();
        tfType.clear();
        nfCout.clear();
        nfX.clear();
        nfY.clear();
        cbEtat.setValue(EtatMachine.DISPONIBLE);
    }

    public void rafraichir() {
        List<Machine> liste = atelier.getMachines();
        if (Boolean.TRUE.equals(filtreDisponibles.getValue())) {
            liste = liste.stream()
                    .filter(m -> m.getEtat() == EtatMachine.DISPONIBLE)
                    .collect(Collectors.toList());
        }
        grid.setItems(liste);
    }
}
