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
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;


public class AnalyseFiabilite {

    public static final LocalTime OUVERTURE = LocalTime.of(6, 0);
    public static final LocalTime FERMETURE = LocalTime.of(20, 0);
    public static final long MINUTES_PAR_JOUR = Duration.between(OUVERTURE, FERMETURE).toMinutes();

    public static List<ResultatFiabilite> calculer(List<String> refsMachines,
            List<EvenementMachine> evenements, LocalDate debut, LocalDate fin) {

        if (fin.isBefore(debut)) {
            throw new IllegalArgumentException("La date de fin est avant la date de début.");
        }
        long minutesObservation = (ChronoUnit.DAYS.between(debut, fin) + 1) * MINUTES_PAR_JOUR;
        LocalDateTime debutPeriode = debut.atTime(OUVERTURE);
        LocalDateTime finPeriode = fin.atTime(FERMETURE);
        List<ResultatFiabilite> resultats = new ArrayList<>();

        // Inclure les arrêts commencés avant la période.
        Map<String, List<EvenementMachine>> journal = new HashMap<>();
        for (EvenementMachine e : evenements) {
            journal.computeIfAbsent(e.getRefMachine(), ref -> new ArrayList<>()).add(e);
        }

        for (String ref : refsMachines) {
            List<EvenementMachine> historique = journal.get(ref);
            long arret = historique == null ? 0 : minutesArret(historique, debutPeriode, finPeriode);
            double fiabilite = Math.max(0, 1.0 - (double) arret / minutesObservation);
            resultats.add(new ResultatFiabilite(ref, arret, fiabilite));
        }
        trierParFiabiliteDecroissante(resultats);
        return resultats;
    }

    private static long minutesArret(List<EvenementMachine> historique,
                                     LocalDateTime debut, LocalDateTime fin) {
        historique.sort(Comparator.naturalOrder());
        long total = 0;
        LocalDateTime arret = null;
        for (EvenementMachine e : historique) {
            if (e.getType() == TypeEvenement.ARRET && arret == null) {
                arret = e.getDateHeure();
            } else if (e.getType() == TypeEvenement.DEMARRAGE && arret != null) {
                total += minutesDansPeriode(arret, e.getDateHeure(), debut, fin);
                arret = null;
            }
        }
        // Compter les arrêts sans redémarrage jusqu’à la fin de la période.
        if (arret != null) total += minutesDansPeriode(arret, fin, debut, fin);
        return total;
    }

    public static List<ResultatFiabilite> calculerMois(List<String> refsMachines,
            List<EvenementMachine> evenements, int annee, int mois) {
        if (mois < 1 || mois > 12) {
            throw new IllegalArgumentException("Le mois doit être compris entre 1 et 12.");
        }
        LocalDate debut = LocalDate.of(annee, mois, 1);
        LocalDate fin = debut.withDayOfMonth(debut.lengthOfMonth());
        return calculer(refsMachines, evenements, debut, fin);
    }

    public static List<ResultatFiabilite> calculerAnnee(List<String> refsMachines,
            List<EvenementMachine> evenements, int annee) {
        return calculer(refsMachines, evenements, LocalDate.of(annee, 1, 1), LocalDate.of(annee, 12, 31));
    }

    private static long minutesDansPeriode(LocalDateTime a, LocalDateTime b,
                                           LocalDateTime debutP, LocalDateTime finP) {
        LocalDateTime de = a.isAfter(debutP) ? a : debutP;
        LocalDateTime jusqua = b.isBefore(finP) ? b : finP;
        return jusqua.isAfter(de) ? minutesOuvertes(de, jusqua) : 0;
    }

    public static void trierParFiabiliteDecroissante(List<ResultatFiabilite> liste) {
        liste.sort(Comparator.comparingDouble(ResultatFiabilite::getFiabilite).reversed());
    }

    // Compter uniquement les heures d’ouverture.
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