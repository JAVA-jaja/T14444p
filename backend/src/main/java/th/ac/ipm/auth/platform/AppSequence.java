package th.ac.ipm.auth.platform;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "app_sequences")
public class AppSequence {
    @Id
    public String name;
    @Column(name = "seq_value")
    public int value;

    public AppSequence() {
    }

    public AppSequence(String name, int value) {
        this.name = name;
        this.value = value;
    }
}
