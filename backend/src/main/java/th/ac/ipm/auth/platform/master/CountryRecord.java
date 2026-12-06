package th.ac.ipm.auth.platform.master;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

/** Table "Country" of the combined database diagram: CountryId (PK), CountryName, CountryCode.
 *  RuleScope.CountryId and CheckRecord.destinationCountry_Id point to CountryId. Web pages use CountryCode (CN, JP …).
 *  Central platform data — demo list (ข้อมูลสาธิต) until the platform has one. */
@Document("countries")
public class CountryRecord {
    @Id public String id; // CountryId (UUID)
    public String countryName;
    @Indexed(unique = true) public String countryCode;
}
