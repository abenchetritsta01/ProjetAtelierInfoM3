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
package fr.insa.toto.fiabilite;

/**
 *
 * @author Anne-Rose
 */
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class AnalyseFiabilite {

    // Heures d'ouverture de l'atelier (énoncé : 06h00 - 20h00)
    public static final LocalTime OUVERTURE = LocalTime.of(6, 0);
    public static final LocalTime FERMETURE = LocalTime.of(20, 0);
    public static final long MINUTES_PAR_JOUR = Duration.between(OUVERTURE, FERMETURE).toMinutes(); // 840

    /**
     * Calcule la fiabilité de chaque machine sur la période [debut ; fin] (jours inclus).
     * fiabilité = 1 - (minutes d'arrêt / minutes d'observation), en ne comptant que les heures d'ouverture.
     * Un arrêt qui commence avant la période ou finit après est compté pour sa part qui tombe dans la période.
     * Le résultat est classé par fiabilité décroissante.
     */
    public static List<ResultatFiabilite> calculer(List<String> refsMachines,
            List<EvenementMachine> evenements, LocalDate debut, LocalDate fin) {

        if (fin.isBefore(debut)) {
            throw new IllegalArgumentException("La date de fin est avant la date de début.");
        }
        long minutesObservation = (ChronoUnit.DAYS.between(debut, fin) + 1) * MINUTES_PAR_JOUR;
        LocalDateTime debutPeriode = debut.atTime(OUVERTURE);
        LocalDateTime finPeriode = fin.atTime(FERMETURE);
        List<ResultatFiabilite> resultats = new ArrayList<>();

        for (String ref : refsMachines) {

            // 1) TOUS les événements de cette machine (même hors période : un arrêt peut être à cheval)
            List<EvenementMachine> evts = new ArrayList<>();
            for (EvenementMachine e : evenements) {
                if (e.getRefMachine().equals(ref)) {
                    evts.add(e);
                }
            }
            // 2) Dans l'ordre chronologique
            Collections.sort(evts);

            // 3) On additionne la part de chaque arrêt (d'un ARRET jusqu'au DEMARRAGE suivant) qui tombe dans la période
            long minutesArret = 0;
            LocalDateTime debutArret = null;     // null = la machine tourne

            for (EvenementMachine e : evts) {
                if (e.getType() == TypeEvenement.ARRET && debutArret == null) {
                    debutArret = e.getDateHeure();                                   // début d'un arrêt
                } else if (e.getType() == TypeEvenement.DEMARRAGE && debutArret != null) {
                    minutesArret += minutesDansPeriode(debutArret, e.getDateHeure(), debutPeriode, finPeriode);
                    debutArret = null;                                               // fin d'un arrêt
                }
            }
            if (debutArret != null) {
                // Arrêt jamais terminé : on le compte jusqu'à la fin de la période
                minutesArret += minutesDansPeriode(debutArret, finPeriode, debutPeriode, finPeriode);
            }

            // 4) La fiabilité : part du temps pendant laquelle la machine a tourné
            double fiabilite = 1.0 - (double) minutesArret / minutesObservation;
            if (fiabilite < 0) {
                fiabilite = 0;
            }
            resultats.add(new ResultatFiabilite(ref, minutesArret, fiabilite));
        }

        trierParFiabiliteDecroissante(resultats);
        return resultats;
    }

    // La fiabilité sur un mois entier (mois de 1 à 12)
    public static List<ResultatFiabilite> calculerMois(List<String> refsMachines,
            List<EvenementMachine> evenements, int annee, int mois) {
        if (mois < 1 || mois > 12) {
            throw new IllegalArgumentException("Le mois doit être compris entre 1 et 12.");
        }
        LocalDate debut = LocalDate.of(annee, mois, 1);
        LocalDate fin = debut.withDayOfMonth(debut.lengthOfMonth());
        return calculer(refsMachines, evenements, debut, fin);
    }

    // La fiabilité sur une année entière
    public static List<ResultatFiabilite> calculerAnnee(List<String> refsMachines,
            List<EvenementMachine> evenements, int annee) {
        return calculer(refsMachines, evenements, LocalDate.of(annee, 1, 1), LocalDate.of(annee, 12, 31));
    }

    // Minutes d'ouverture de l'arrêt [a ; b] qui tombent dans la période [debutP ; finP]
    private static long minutesDansPeriode(LocalDateTime a, LocalDateTime b,
                                           LocalDateTime debutP, LocalDateTime finP) {
        LocalDateTime de = a.isAfter(debutP) ? a : debutP;
        LocalDateTime jusqua = b.isBefore(finP) ? b : finP;
        if (!jusqua.isAfter(de)) {
            return 0;
        }
        return minutesOuvertes(de, jusqua);
    }

    // Tri à bulles : on échange deux voisins tant que le premier est moins fiable que le second
    public static void trierParFiabiliteDecroissante(List<ResultatFiabilite> liste) {
        boolean echange = true;
        while (echange) {
            echange = false;
            for (int i = 0; i < liste.size() - 1; i++) {
                if (liste.get(i).getFiabilite() < liste.get(i + 1).getFiabilite()) {
                    ResultatFiabilite temp = liste.get(i);
                    liste.set(i, liste.get(i + 1));
                    liste.set(i + 1, temp);
                    echange = true;
                }
            }
        }
    }

    /** Nombre de minutes entre a et b qui tombent dans les heures d'ouverture (06h-20h). */
    public static long minutesOuvertes(LocalDateTime a, LocalDateTime b) {
        long total = 0;
        for (LocalDate jour = a.toLocalDate(); !jour.isAfter(b.toLocalDate()); jour = jour.plusDays(1)) {
            LocalDateTime debutJour = jour.atTime(OUVERTURE);
            LocalDateTime finJour = jour.atTime(FERMETURE);
            LocalDateTime de = a.isAfter(debutJour) ? a : debutJour;
            LocalDateTime jusqua = b.isBefore(finJour) ? b : finJour;
            if (jusqua.isAfter(de)) {
                total += Duration.between(de, jusqua).toMinutes();
            }
        }
        return total;
    }
}
