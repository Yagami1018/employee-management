package cu.uho.workers.controller.common;

import javafx.application.ColorScheme;
import javafx.application.Platform;
import javafx.scene.Parent;

public final class ThemeManager {

    private static final ColorScheme COLOR_SCHEME_SYSTEM = Platform.getPreferences().getColorScheme();
    private static Theme currentTheme = COLOR_SCHEME_SYSTEM == ColorScheme.LIGHT ? Theme.LIGHT : Theme.DARK;

    private ThemeManager() {
    }

    public static Theme getCurrentTheme() {
        return currentTheme;
    }

    public static void switchTheme(Parent parent, Theme theme) {
        if (currentTheme != theme) {
            ThemeManager.currentTheme = theme;
            parent.getStyleClass().removeAll(Theme.LIGHT.getStyleClass(), Theme.DARK.getStyleClass());
            parent.getStyleClass().add(theme.getStyleClass());
        }
    }

    public static void switchTheme(Parent parent) {
        parent.getStyleClass().removeAll(Theme.LIGHT.getStyleClass(), Theme.DARK.getStyleClass());
        parent.getStyleClass().add(currentTheme.getStyleClass());
    }

}
