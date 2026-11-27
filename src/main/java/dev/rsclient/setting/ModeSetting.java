package dev.rsclient.setting;

public class ModeSetting extends Setting<String> {
    private final String[] modes;

    public ModeSetting(String name, String def, String... modes) {
        super(name, def);
        this.modes = modes;
    }

    @Override public void click(boolean right) {
        int i = 0;
        for (int k = 0; k < modes.length; k++) if (modes[k].equals(value)) i = k;
        i = (i + (right ? modes.length - 1 : 1)) % modes.length;
        value = modes[i];
    }
    @Override public String display() { return value; }
    @Override public String serialize() { return value; }
    @Override public void load(String s) {
        for (String m : modes) if (m.equals(s)) value = s;
    }
}
