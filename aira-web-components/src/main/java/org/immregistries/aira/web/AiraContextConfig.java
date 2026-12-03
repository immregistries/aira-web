package org.immregistries.aira.web;

import java.util.List;

/**
 * Optional contextual title and navigation rendered below the global header.
 *
 * @param title contextual title
 * @param titleHref optional application-relative or absolute link for the title, usually the
 *     context's home page; {@code null} renders the title as plain text
 * @param navigationItems contextual navigation links
 */
public record AiraContextConfig(
    String title, String titleHref, List<AiraNavigationItem> navigationItems) {

  /**
   * Creates contextual shell configuration.
   *
   * @param title contextual title
   * @param titleHref optional title link; {@code null} or blank renders plain text
   * @param navigationItems contextual navigation links
   */
  public AiraContextConfig {
    title = Validation.requireText(title, "title");
    titleHref = titleHref == null || titleHref.isBlank() ? null : titleHref.trim();
    navigationItems = navigationItems == null ? List.of() : List.copyOf(navigationItems);
  }

  /**
   * Creates contextual shell configuration with a plain-text title.
   *
   * @param title contextual title
   * @param navigationItems contextual navigation links
   */
  public AiraContextConfig(String title, List<AiraNavigationItem> navigationItems) {
    this(title, null, navigationItems);
  }
}
