/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package fr.insa.toto.recherches;

/**
 *
 * @author Anne-Rose
 */
import fr.insa.toto.model.EtatMachine;
import fr.insa.toto.model.EtatOperateur;
import fr.insa.toto.model.Gamme;
import fr.insa.toto.model.Machine;
import fr.insa.toto.model.Operateur;
import fr.insa.toto.model.Operation;
import fr.insa.toto.model.Produit;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.ToDoubleFunction;

public class Recherches {

    // Garder la première gamme en cas d'égalité. Renvoyer null si aucune ne convient.
    public static Gamme gammeMoinsChere(Produit produit, List<Gamme> gammes) {
        return meilleureGamme(produit, gammes, Gamme::coutGamme);
    }

    public static Gamme gammePlusRapide(Produit produit, List<Gamme> gammes) {
        return meilleureGamme(produit, gammes, Gamme::dureeGamme);
    }

    private static Gamme meilleureGamme(Produit produit, List<Gamme> gammes,
                                         ToDoubleFunction<Gamme> critere) {
        return gammes.stream()
                .filter(g -> g.getProduit() != null && !g.getListeOperations().isEmpty())
                .filter(g -> produit.getCodeProduit().equalsIgnoreCase(g.getProduit().getCodeProduit()))
                .min(Comparator.comparingDouble(critere)).orElse(null);
    }

    // Une autre machine libre du même type, même si les objets viennent de lectures SQL distinctes.
    public static List<Machine> machinesRemplacement(Machine source, List<Machine> machines) {
        List<Machine> resultat = disponiblesDuType(source.getType(), machines);
        resultat.removeIf(m -> m.getRefMachine().equalsIgnoreCase(source.getRefMachine()));
        return resultat;
    }

    // Criticité structurelle : un seul exemplaire d'un type utilisé par une opération.
    // Les machines occupées ou arrêtées comptent aussi dans le parc.
    public static List<Machine> machinesCritiques(List<Machine> machines, List<Operation> operations) {
        Map<String, Integer> effectifs = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        for (Operation op : operations) {
            String type = op.getType();
            if (type != null && !type.isBlank()) effectifs.put(type, 0);
        }
        for (Machine m : machines) {
            if (m.getType() != null) effectifs.computeIfPresent(m.getType(), (type, n) -> n + 1);
        }

        // Conserver l'ordre des machines de l'atelier.
        List<Machine> resultat = new ArrayList<>();
        for (Machine m : machines) {
            if (m.getType() != null && effectifs.getOrDefault(m.getType(), 0) == 1) {
                resultat.add(m);
            }
        }
        return resultat;
    }

    // Machines disponibles pour une opération : même type que l'opération, et état DISPONIBLE
    public static List<Machine> machinesDisponibles(Operation operation, List<Machine> machines) {
        return disponiblesDuType(operation.getType(), machines);
    }

    private static List<Machine> disponiblesDuType(String type, List<Machine> machines) {
        List<Machine> resultat = new ArrayList<>();
        for (Machine m : machines) {
            boolean memeType = m.getType() != null && m.getType().equalsIgnoreCase(type);
            if (memeType && m.getEtat() == EtatMachine.DISPONIBLE) {
                resultat.add(m);
            }
        }
        return resultat;
    }

    // Opérateurs compétents pour une machine (option : seulement ceux qui sont disponibles)
    public static List<Operateur> operateursPour(Machine machine, List<Operateur> operateurs,
                                                 boolean seulementDisponibles) {
        List<Operateur> resultat = new ArrayList<>();
        for (Operateur o : operateurs) {
            if (o.estCompetentSur(machine)
                    && (!seulementDisponibles || o.getEtat() == EtatOperateur.DISPONIBLE)) {
                resultat.add(o);
            }
        }
        return resultat;
    }

    // Produits dont le code ou la désignation contient le texte (majuscules et minuscules ignorées)
    public static List<Produit> rechercherProduits(List<Produit> produits, String texte) {
        String t = (texte == null) ? "" : texte.trim().toLowerCase();
        List<Produit> resultat = new ArrayList<>();
        for (Produit p : produits) {
            String code = (p.getCodeProduit() == null) ? "" : p.getCodeProduit().toLowerCase();
            String designation = (p.getDproduit() == null) ? "" : p.getDproduit().toLowerCase();
            if (code.contains(t) || designation.contains(t)) {
                resultat.add(p);
            }
        }
        return resultat;
    }

    public static List<Produit> produitsParCoutMax(List<Gamme> gammes, float coutMax) {
        return produitsSousSeuil(gammes, coutMax, Gamme::coutGamme);
    }

    public static List<Produit> produitsParDureeMax(List<Gamme> gammes, float dureeMax) {
        return produitsSousSeuil(gammes, dureeMax, Gamme::dureeGamme);
    }

    // Garder chaque produit une seule fois, dès qu'une gamme respecte le seuil.
    private static List<Produit> produitsSousSeuil(List<Gamme> gammes, float seuil,
                                                  ToDoubleFunction<Gamme> critere) {
        List<Produit> resultat = new ArrayList<>();
        for (Gamme g : gammes) {
            Produit produit = g.getProduit();
            if (produit != null && critere.applyAsDouble(g) <= seuil && !resultat.contains(produit)) {
                resultat.add(produit);
            }
        }
        return resultat;
    }

    // recherche des produits par code ou désignation
    public static List<Produit> rechercherProduits(Connection con, String texte)
            throws SQLException {

        List<Produit> resultat = new ArrayList<>();
        String critere = "%" + (texte == null ? "" : texte.trim()) + "%";

        try (PreparedStatement pst = con.prepareStatement(
                "SELECT CodeProduit FROM Produit "
                + "WHERE CodeProduit LIKE ? OR dProduit LIKE ?")) {

            pst.setString(1, critere);
            pst.setString(2, critere);

            try (ResultSet rs = pst.executeQuery()) {
                while (rs.next()) {
                    resultat.add(Produit.findByRef(con, rs.getString(1)));
                }
            }
        }

        return resultat;
    }
    // récup des machines dispo pour une opération
    public static List<Machine> machinesDisponibles(
            Connection con, Operation operation, int idAtelier)
            throws SQLException {

        List<Machine> resultat = new ArrayList<>();

        try (PreparedStatement pst = con.prepareStatement(
                "SELECT m.RefEquipement FROM Machine m "
                + "JOIN Equipement e ON m.RefEquipement = e.RefEquipement "
                + "WHERE m.Type = ? AND m.Etat = ? AND e.idAtelier = ?")) {

            pst.setString(1, operation.getType());
            pst.setString(2, "DISPONIBLE");
            pst.setInt(3, idAtelier);

            try (ResultSet rs = pst.executeQuery()) {
                while (rs.next()) {
                    resultat.add(Machine.findByRef(con, rs.getString(1)));
                }
            }
        }

        return resultat;
    }
    // récup des opérateurs compétents sur une machine
    public static List<Operateur> operateursPour(
            Connection con, Machine machine, boolean seulementDisponibles)
            throws SQLException {

        List<Operateur> resultat = new ArrayList<>();

        try (PreparedStatement pst = con.prepareStatement(
                "SELECT o.Code FROM Operateur o "
                + "JOIN Operateur_Machine om ON o.Code = om.CodeOperateur "
                + "WHERE om.RefMachine = ? "
                + "AND (? = FALSE OR COALESCE(o.Etat, "
                + "CASE WHEN o.Occupe = 1 THEN 'OCCUPE' "
                + "ELSE 'DISPONIBLE' END) = 'DISPONIBLE')")) {

            pst.setString(1, machine.getRefMachine());
            pst.setBoolean(2, seulementDisponibles);

            try (ResultSet rs = pst.executeQuery()) {
                while (rs.next()) {
                    resultat.add(Operateur.findByRef(con, rs.getString(1)));
                }
            }
        }

        return resultat;
    }
    // calcul de la durée totale en heures
    public static float dureeGamme(Connection con, String refGamme)
            throws SQLException {

        try (PreparedStatement pst = con.prepareStatement(
                "SELECT COALESCE(SUM(o.DureeOperation), 0) "
                + "FROM Gamme_Operation go "
                + "JOIN Operation o ON go.RefOperation = o.RefOperation "
                + "WHERE go.RefGamme = ?")) {

            pst.setString(1, refGamme);

            try (ResultSet rs = pst.executeQuery()) {
                if (rs.next()) {
                    return rs.getFloat(1);
                }
            }
        }

        return 0;
    }
    // calcul du coût total de la gamme
    public static float coutGamme(Connection con, String refGamme)
            throws SQLException {

        String sql = "SELECT COALESCE(SUM(o.DureeOperation "
                + "* COALESCE(m.Cout, pc.CoutPoste, 0)), 0) "
                + "FROM Gamme_Operation go "
                + "JOIN Operation o ON go.RefOperation = o.RefOperation "
                + "LEFT JOIN Machine m ON o.RefEquipement = m.RefEquipement "
                + "LEFT JOIN ("
                + "SELECT pm.RefPoste, SUM(m2.Cout) AS CoutPoste "
                + "FROM Poste_Machine pm "
                + "JOIN Machine m2 ON pm.RefMachine = m2.RefEquipement "
                + "GROUP BY pm.RefPoste"
                + ") pc ON o.RefEquipement = pc.RefPoste "
                + "WHERE go.RefGamme = ?";

        try (PreparedStatement pst = con.prepareStatement(sql)) {

            pst.setString(1, refGamme);

            try (ResultSet rs = pst.executeQuery()) {
                if (rs.next()) {
                    return rs.getFloat(1);
                }
            }
        }

        return 0;
    }
}

