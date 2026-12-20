/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package fr.insa.toto.recherches;

/**
 *
 * @author Utilisateur
 */
import fr.insa.toto.model.EtatMachine;
import fr.insa.toto.model.EtatOperateur;
import fr.insa.toto.model.Gamme;
import fr.insa.toto.model.Machine;
import fr.insa.toto.model.Operateur;
import fr.insa.toto.model.Operation;
import fr.insa.toto.model.Produit;
import java.util.ArrayList;
import java.util.List;

// Les recherches demandées par la consigne. Chaque méthode reçoit les listes à parcourir
// (plus tard, ces listes viendront de la base de données).
public class Recherches {

    // Machines disponibles pour une opération : même type que l'opération, et état DISPONIBLE
    public static List<Machine> machinesDisponibles(Operation operation, List<Machine> machines) {
        List<Machine> resultat = new ArrayList<>();
        for (Machine m : machines) {
            boolean memeType = m.getType() != null && m.getType().equalsIgnoreCase(operation.getType());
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

    // Produits qui ont au moins une gamme dont le coût ne dépasse pas coutMax
    public static List<Produit> produitsParCoutMax(List<Gamme> gammes, float coutMax) {
        List<Produit> resultat = new ArrayList<>();
        for (Gamme g : gammes) {
            if (g.getProduit() != null && g.coutGamme() <= coutMax && !resultat.contains(g.getProduit())) {
                resultat.add(g.getProduit());
            }
        }
        return resultat;
    }

    // Produits qui ont au moins une gamme dont la durée ne dépasse pas dureeMax
    public static List<Produit> produitsParDureeMax(List<Gamme> gammes, float dureeMax) {
        List<Produit> resultat = new ArrayList<>();
        for (Gamme g : gammes) {
            if (g.getProduit() != null && g.dureeGamme() <= dureeMax && !resultat.contains(g.getProduit())) {
                resultat.add(g.getProduit());
            }
        }
        return resultat;
    }
}

