package cu.uho.workers.controller.common;

public enum Theme {

    LIGHT("light-theme", "#cecece"), DARK("dark-theme", "rgba(60,63,65,255)");

    private final String styleClass, base;

    private Theme(String styleClass, String base) {
        this.styleClass = styleClass;
        this.base = base;
    }

    public String getStyleClass() {
        return styleClass;
    }

    public String getBase() {
        return String.format("-fx-base: %s;", base);
    }

}
