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
package fr.insa.toto.model;

/**
 *
 * @author Anne-Rose
 */
import java.util.List;

/** État de l'atelier au moment du calcul. Recalculer après chaque changement. */
public record StatistiquesAtelier(int disponibles, int occupees, int enPanne,
                                 int enMaintenance, int operateursDisponibles) {

    public static StatistiquesAtelier calculer(List<Machine> machines, List<Operateur> operateurs) {
        int libres = 0, occupees = 0, pannes = 0, maintenance = 0;
        for (Machine m : machines) {
            switch (m.getEtat()) {
                case DISPONIBLE -> libres++;
                case OCCUPE -> occupees++;
                case PANNE -> pannes++;
                case MAINTENANCE -> maintenance++;
            }
        }
        int operateursLibres = 0;
        for (Operateur o : operateurs) {
            if (o.getEtat() == EtatOperateur.DISPONIBLE) {
                operateursLibres++;
            }
        }
        return new StatistiquesAtelier(libres, occupees, pannes, maintenance, operateursLibres);
    }

    // Pourcentage de machines en état de fonctionner, y compris celles déjà occupées.
    public double tauxOperationnel() {
        int total = disponibles + occupees + enPanne + enMaintenance;
        return total == 0 ? 0.0 : 100.0 * (disponibles + occupees) / total;
    }
}
