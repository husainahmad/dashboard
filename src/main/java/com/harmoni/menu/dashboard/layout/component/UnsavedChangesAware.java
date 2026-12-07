package com.harmoni.menu.dashboard.layout.component;

/**
 * A component that holds editable state which can differ from what is saved.
 *
 * <p>Implemented by the editor forms and detail cards so the shell can warn
 * before a navigation throws that state away. The check is a plain {@code boolean}
 * rather than a reclaimable snapshot: the caller only ever needs to know whether
 * to ask for confirmation, and the form that owns the changes is the one that
 * discards them.</p>
 */
public interface UnsavedChangesAware {

    /**
     * Whether the component currently holds changes that are not yet saved.
     *
     * @return {@code true} when navigating away would lose edits
     */
    boolean hasUnsavedChanges();
}
