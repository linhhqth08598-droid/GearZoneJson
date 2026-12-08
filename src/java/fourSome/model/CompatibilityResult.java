package fourSome.model;

import java.util.ArrayList;
import java.util.List;

public class CompatibilityResult {
    private boolean compatible;
    private List<String> errors;
    private List<String> warnings;
    private int estimatedSystemWattage;
    private int recommendedPsuWattage;

    public CompatibilityResult() {
        this.compatible = true;
        this.errors = new ArrayList<>();
        this.warnings = new ArrayList<>();
    }

    public void addError(String message) {
        this.compatible = false;
        this.errors.add(message);
    }

    public void addWarning(String message) {
        this.warnings.add(message);
    }

    public boolean isCompatible() { return compatible; }
    public List<String> getErrors() { return errors; }
    public List<String> getWarnings() { return warnings; }
    public void setPowerEstimate(int estimatedSystemWattage, int recommendedPsuWattage) {
        this.estimatedSystemWattage = Math.max(0, estimatedSystemWattage);
        this.recommendedPsuWattage = Math.max(0, recommendedPsuWattage);
    }
    public int getEstimatedSystemWattage() { return estimatedSystemWattage; }
    public int getRecommendedPsuWattage() { return recommendedPsuWattage; }
}