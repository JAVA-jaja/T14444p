package th.ac.ipm.auth.platform.master;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Table "Country" of the combined database diagram: CountryId (PK), CountryName, CountryCode. */
@Entity
@Table(name = "countries")
public class CountryRecord {
    @Id public String id; // CountryId (UUID)
    public String countryName;
    @Column(unique = true) public String countryCode;
}
