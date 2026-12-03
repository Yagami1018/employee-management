package cu.uho.workers.controller.main;

import cu.uho.workers.i18n.I18n;
import cu.uho.workers.model.Category;

/**
 * CategoryFilter record used at the categoryFilterCB as a wrapper for
 * enumerated categories, if the wrapped category is null then the value of
 * categoryFilter is all, using toString for this behavior.
 *
 * @param category
 *                     the category to be wrapped, if its null then the bundle
 *                     will provide a name.
 */
public record CategoryFilter(Category category) {

    @Override
    public String toString() {
        return category == null ? I18n.get("combobox.category.all") : I18n.label(category);
    }

}