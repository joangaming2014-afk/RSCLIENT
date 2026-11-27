package dev.rsclient.setting;

public class BoolSetting extends Setting<Boolean> {
    public BoolSetting(String name, boolean def) { super(name, def); }

    @Override public void click(boolean right) { value = !value; }
    @Override public String display() { return value ? "ON" : "OFF"; }
    @Override public String serialize() { return Boolean.toString(value); }
    @Override public void load(String s) { value = Boolean.parseBoolean(s); }
}
