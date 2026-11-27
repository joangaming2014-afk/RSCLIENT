package dev.rsclient.setting;

public class NumSetting extends Setting<Double> {
    public final double min, max, step;

    public NumSetting(String name, double def, double min, double max, double step) {
        super(name, def);
        this.min = min;
        this.max = max;
        this.step = step;
    }

    public int asInt() { return (int) Math.round(value); }
    public float asFloat() { return value.floatValue(); }

    /** Left click = increase, right click = decrease. */
    @Override public void click(boolean right) {
        double v = value + (right ? -step : step);
        if (v > max) v = min;       // wrap around so one button is enough
        if (v < min) v = max;
        value = Math.round(v / step) * step;
    }

    @Override public String display() {
        return step >= 1 ? Integer.toString((int) Math.round(value)) : String.format("%.2f", value);
    }
    @Override public String serialize() { return Double.toString(value); }
    @Override public void load(String s) {
        try { value = Math.max(min, Math.min(max, Double.parseDouble(s))); } catch (NumberFormatException ignored) {}
    }
}
