package sch.api.dto.gis;

import java.util.List;

public class OccupancyCurve {

    // Array di 24 elementi: l'indice 0 rappresenta le 00:00, l'indice 23 le 23:00
    public List<Double> hourlyPercentages;

    public OccupancyCurve() {}

    public OccupancyCurve(List<Double> hourlyPercentages) {
        this.hourlyPercentages = hourlyPercentages;
    }

    /**
     * Simula una funzione continua tramite Interpolazione Lineare.
     * @param hour Ora (0-23)
     * @param minute Minuto (0-59)
     * @return Percentuale di occupazione esatta calcolata al minuto
     */
    public double getExactOccupancy(int hour, int minute) {
        if (hourlyPercentages == null || hourlyPercentages.size() != 24) {
            return 0.0; // Fallback di sicurezza
        }

        double currentHourValue = hourlyPercentages.get(hour);
        // Usiamo il modulo % 24 in modo che l'ora successiva alle 23:00 sia le 00:00 del giorno dopo
        double nextHourValue = hourlyPercentages.get((hour + 1) % 24);

        // Formula di interpolazione lineare
        double fractionOfHour = minute / 60.0;
        return currentHourValue + ((nextHourValue - currentHourValue) * fractionOfHour);
    }
}