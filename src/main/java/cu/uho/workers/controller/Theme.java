package cu.uho.workers.controller;

public enum Theme {

    LIGHT("light-theme"), DARK("dark-theme");

    private final String styleClass;

    private Theme(String styleClass) {
        this.styleClass = styleClass;
    }

    public String getStyleClass() {
        return styleClass;
    }

}
