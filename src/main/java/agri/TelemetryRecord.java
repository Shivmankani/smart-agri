package agri;
import java.util.List;
/**
 * Immutable sensor reading.
 * Precondition: zoneId non-blank, moisture in [0,100], temperature finite, tags non-null without nulls.
 * Postcondition: the record is immutable; tags is a private copy.
 * @param zoneId zone name
 * @param moisture soil moisture in percent
 * @param temperature degrees Celsius
 * @param tags labels
 */
public record TelemetryRecord(String zoneId, double moisture, double temperature, List<String> tags) {
    /**
     * Precondition: as stated on the record. Postcondition: fields validated, tags copied.
 * @throws IllegalArgumentException if a value is out of range
 * @throws NullPointerException if zoneId, tags or a tag is null
     */
    public TelemetryRecord {
        if (zoneId.isBlank()) throw new IllegalArgumentException("blank zoneId");
        if (!(moisture >= 0 && moisture <= 100)) throw new IllegalArgumentException("moisture: " + moisture);
        if (!Double.isFinite(temperature)) throw new IllegalArgumentException("temperature: " + temperature);
        tags = List.copyOf(tags);
    }
}
