package dev.rsclient.setting;

public abstract class Setting<T> {
    public final String name;
    protected T value;

    protected Setting(String name, T def) {
        this.name = name;
        this.value = def;
    }

    public T get() { return value; }
    public void set(T v) { value = v; }

    /** Called when the user clicks the setting row in the GUI. */
    public abstract void click(boolean rightButton);
    public abstract String display();
    public abstract String serialize();
    public abstract void load(String s);
}
