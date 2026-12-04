package th.ac.ipm.auth.plant.model;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.Objects;

public class FieldChange {

    @JsonProperty("old")
    private Object oldVal;

    @JsonProperty("new")
    private Object newVal;

    public FieldChange() {
    }

    public FieldChange(Object oldVal, Object newVal) {
        this.oldVal = oldVal;
        this.newVal = newVal;
    }

    public Object getOldVal() { return oldVal; }
    public void setOldVal(Object oldVal) { this.oldVal = oldVal; }

    public Object getNewVal() { return newVal; }
    public void setNewVal(Object newVal) { this.newVal = newVal; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof FieldChange that)) return false;
        return Objects.equals(oldVal, that.oldVal) && Objects.equals(newVal, that.newVal);
    }

    @Override
    public int hashCode() {
        return Objects.hash(oldVal, newVal);
    }
}
