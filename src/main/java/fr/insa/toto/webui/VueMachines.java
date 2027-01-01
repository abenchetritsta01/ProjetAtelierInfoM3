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
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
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
    private final VerticalLayout form = new VerticalLayout();

    private java.util.function.BiConsumer<String, EtatMachine> suivi = (ref, etat) -> {};

    void suivreEtats(java.util.function.BiConsumer<String, EtatMachine> suivi) {
        this.suivi = suivi;
    }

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
        form.setPadding(false);
        form.add(ligne1, ligne2, boutons);

        this.add(filtreDisponibles, grid, form);
        rafraichir();
    }

    private void verifierMachine(float cout) {
        if (tfRef.getValue().isBlank() || tfDesignation.getValue().isBlank()
                || tfType.getValue().isBlank() || cbEtat.getValue() == null) {
            throw new IllegalArgumentException("Référence, désignation, type et état obligatoires.");
        }
        if (!Float.isFinite(cout) || cout < 0) {
            throw new IllegalArgumentException("Le coût horaire doit être positif ou nul.");
        }
    }

    // Vérifier les opérations de la machine et celles des postes qui en dépendent.
    private void verifierChangementType(Connection con, String ref, String type) throws SQLException {
        String sql = "SELECT o.RefOperation, o.Type FROM Operation o "
                + "LEFT JOIN Poste_Machine pm ON pm.RefPoste = o.RefEquipement AND pm.RefMachine = ? "
                + "WHERE o.RefEquipement = ? OR (pm.RefPoste IS NOT NULL AND NOT EXISTS ("
                + "SELECT 1 FROM Poste_Machine autre JOIN Machine m ON m.RefEquipement = autre.RefMachine "
                + "WHERE autre.RefPoste = pm.RefPoste AND autre.RefMachine <> ? "
                + "AND LOWER(TRIM(m.Type)) = LOWER(TRIM(o.Type))))";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            for (int i = 1; i <= 3; i++) ps.setString(i, ref);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    if (!type.equalsIgnoreCase(rs.getString("Type"))) {
                        throw new IllegalArgumentException("Type incompatible avec l'opération " + rs.getString("RefOperation"));
                    }
                }
            }
        }
    }

    private void ajouterMachine() {
        try {
            float cout = nfCout.getValue() != null ? nfCout.getValue().floatValue() : -1f;
            verifierMachine(cout);
            float x = nfX.getValue() != null ? nfX.getValue().floatValue() : 0f;
            float y = nfY.getValue() != null ? nfY.getValue().floatValue() : 0f;

            Machine m = new Machine(
                    tfRef.getValue().trim(),
                    tfDesignation.getValue().trim(),
                    tfType.getValue().trim(),
                    cout, x, y,
                    cbEtat.getValue()
            );

            try (Connection con = ConnectionPool.getConnection()) {
                con.setAutoCommit(false);
                m.saveInDB(con);
                con.commit();
            }
            suivi.accept(m.getRefMachine(), m.getEtat());

            rafraichir();
            viderFormulaire();
            Notification.show("Machine ajoutée en BDD !");
        } catch (IllegalArgumentException | SQLException ex) {
            Notification.show("Erreur : " + ex.getMessage());
        }
    }

    private void modifierMachine() {
        try {
            Machine m = grid.asSingleSelect().getValue();
            if (m == null) {
                Notification.show("Sélectionnez une machine à modifier.");
                return;
            }
            float cout = nfCout.getValue() != null ? nfCout.getValue().floatValue() : -1f;
            verifierMachine(cout);
            float x = nfX.getValue() != null ? nfX.getValue().floatValue() : 0f;
            float y = nfY.getValue() != null ? nfY.getValue().floatValue() : 0f;

            try (Connection con = ConnectionPool.getConnection()) {
                con.setAutoCommit(false);

                if (!tfType.getValue().trim().equalsIgnoreCase(m.getType())) {
                    verifierChangementType(con, m.getRefMachine(), tfType.getValue().trim());
                }
                m.setdMachine(tfDesignation.getValue().trim());
                m.setType(tfType.getValue().trim());
                m.setCout(cout);
                m.setX(x);
                m.setY(y);
                m.setEtat(cbEtat.getValue());
                m.updateInDB(con);

                con.commit();
            }
            suivi.accept(m.getRefMachine(), m.getEtat());

            rafraichir();
            Notification.show("Machine modifiée en BDD !");
        } catch (IllegalArgumentException | SQLException ex) {
            Notification.show("Erreur : " + ex.getMessage());
        }
    }

    private void supprimerMachine() {
        try {
            Machine m = grid.asSingleSelect().getValue();
            if (m == null) {
                Notification.show("Sélectionnez une machine à supprimer.");
                return;
            }

            try (Connection con = ConnectionPool.getConnection()) {
                m.deleteInDB(con);
            }
            suivi.accept(m.getRefMachine(), null);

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
        List<Machine> liste = new ArrayList<>();
        String sql = "SELECT e.RefEquipement, e.dEquipement, m.Type, m.Cout, m.X, m.Y, m.Etat "
                + "FROM Machine m "
                + "JOIN Equipement e ON m.RefEquipement = e.RefEquipement "
                + "ORDER BY e.RefEquipement";
        try (Connection con = ConnectionPool.getConnection();
             PreparedStatement pst = con.prepareStatement(sql);
             ResultSet rs = pst.executeQuery()) {
            while (rs.next()) {
                String etatStr = rs.getString("Etat");
                EtatMachine etat = etatStr != null ? EtatMachine.valueOf(etatStr) : EtatMachine.DISPONIBLE;
                liste.add(new Machine(
                        rs.getString("RefEquipement"),
                        rs.getString("dEquipement"),
                        rs.getString("Type"),
                        rs.getFloat("Cout"),
                        rs.getFloat("X"),
                        rs.getFloat("Y"),
                        etat
                ));
            }
        } catch (SQLException ex) {
            Notification.show("Erreur BDD : " + ex.getMessage());
        }
        if (Boolean.TRUE.equals(filtreDisponibles.getValue())) {
            liste = liste.stream()
                    .filter(m -> m.getEtat() == EtatMachine.DISPONIBLE)
                    .collect(Collectors.toList());
        }
        grid.setItems(liste);
    }

    public void setLectureSeule(boolean lectureSeule) {
        form.setVisible(!lectureSeule);
    }
}