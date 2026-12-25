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
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.data.value.ValueChangeMode;
import fr.insa.beuvron.utils.database.ConnectionPool;
import fr.insa.toto.model.Atelier;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

public class VueTypesOperations extends VerticalLayout {

    private final Atelier atelier;
    private final Grid<TypeOpRow> grid = new Grid<>(TypeOpRow.class, false);
    private final TextField filtre = new TextField();
    private final List<TypeOpRow> cache = new ArrayList<>();

    public record TypeOpRow(String type, int nbOperations) {}

    public VueTypesOperations(Atelier atelier) {
        this.atelier = atelier;
        setSizeFull();
        setPadding(true);
        setSpacing(true);

        H2 titre = new H2("Types d'opérations");
        titre.getStyle().set("color", "#4A4E69").set("margin", "0");

        Paragraph info = new Paragraph(
                "Liste des types distincts actuellement utilisés dans la table Operation. "
                + "Pour ajouter ou renommer un type, modifiez l'opération correspondante dans la vue Opérations."
        );
        info.getStyle().set("color", "#6C757D").set("margin", "0");

        filtre.setPlaceholder("Rechercher un type...");
        filtre.setClearButtonVisible(true);
        filtre.setValueChangeMode(ValueChangeMode.LAZY);
        filtre.addValueChangeListener(e -> appliquerFiltre());

        grid.setWidthFull();
        setFlexGrow(1, grid);
        grid.addColumn(TypeOpRow::type).setHeader("Type d'opération").setSortable(true);
        grid.addColumn(TypeOpRow::nbOperations).setHeader("Nb d'opérations").setSortable(true);

        add(titre, info, filtre, grid);
        rafraichir();
    }

    public void rafraichir() {
        cache.clear();
        String sql = "SELECT Type, COUNT(*) AS nb FROM Operation "
                + "WHERE Type IS NOT NULL AND Type <> '' "
                + "GROUP BY Type ORDER BY Type";
        try (Connection con = ConnectionPool.getConnection();
             PreparedStatement pst = con.prepareStatement(sql);
             ResultSet rs = pst.executeQuery()) {
            while (rs.next()) {
                cache.add(new TypeOpRow(rs.getString("Type"), rs.getInt("nb")));
            }
        } catch (SQLException ex) {
            Notification.show("Erreur BDD : " + ex.getMessage(), 5000, Notification.Position.MIDDLE);
        }
        appliquerFiltre();
    }

    private void appliquerFiltre() {
        String txt = filtre.getValue() != null ? filtre.getValue().trim().toLowerCase() : "";
        List<TypeOpRow> res = cache.stream()
                .filter(t -> txt.isEmpty() || t.type().toLowerCase().contains(txt))
                .collect(Collectors.toList());
        grid.setItems(res);
    }
}