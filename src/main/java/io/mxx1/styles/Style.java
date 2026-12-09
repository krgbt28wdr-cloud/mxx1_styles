package io.mxx1.styles;

/**
 * Ein Style = ein eingebautes Resource Pack unter
 * resources/resourcepacks/<id>/ . Pro Kategorie ist nur ein Style aktiv.
 */
public record Style(String id, String name, String category) {}
