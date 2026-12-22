package org.immregistries.aira.web;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.util.List;
import org.junit.jupiter.api.Test;

class AiraPageTest {

  @Test
  void sharedStylesheetAppearsBeforeLocalStylesheets() {
    String html = render(pageBuilder()
        .contextPath("/demo")
        .addLocalStylesheet("/css/application.css")
        .addLocalStylesheet("/css/extra.css")
        .build());

    assertTrue(html.indexOf("/demo" + AiraDefaults.STYLESHEET_PATH)
        < html.indexOf("/demo/css/application.css"));
    assertTrue(html.indexOf("/demo/css/application.css") < html.indexOf("/demo/css/extra.css"));
  }

  @Test
  void sharedStylesheetUrlCarriesTheAiraWebReleaseVersion() {
    String version = AiraWebVersion.get();
    assertFalse(version.isBlank());
    assertFalse("dev".equals(version), "aira-web-version.properties should be filtered by Maven");

    String html = render(pageBuilder().build());

    assertTrue(html.contains("href=\"" + AiraDefaults.STYLESHEET_PATH + "?v=" + version + "\""));
  }

  @Test
  void sharedScriptIsDeferredVersionedAndLoadedOnce() {
    String html = render(pageBuilder()
        .contextPath("/demo")
        .addSharedScript(AiraDefaults.MAP_SCRIPT_PATH)
        .addSharedScript(AiraDefaults.MAP_SCRIPT_PATH)
        .build());

    String tag = "<script src=\"/demo/aira/js/aira-map.js?v=" + AiraWebVersion.get() + "\" defer></script>";
    assertTrue(html.contains(tag));
    assertEquals(html.indexOf(tag), html.lastIndexOf(tag));
    assertTrue(html.indexOf(tag) < html.indexOf("</head>"));
  }

  @Test
  void noScriptIsRenderedByDefault() {
    assertFalse(render(pageBuilder().build()).contains("<script"));
  }

  @Test
  void localStylesheetUrlsCarryTheApplicationVersion() {
    String html = render(AiraPage.builder()
        .applicationName("Hub")
        .applicationVersion("1.2.3 beta")
        .documentTitle("Versioned")
        .addLocalStylesheet("/css/app.css")
        .addLocalStylesheet("/css/theme.css?mode=dark")
        .addLocalStylesheet("https://cdn.example.org/lib.css")
        .build());

    assertTrue(html.contains("href=\"/css/app.css?v=1.2.3+beta\""));
    assertTrue(html.contains("href=\"/css/theme.css?mode=dark&amp;v=1.2.3+beta\""));
    assertTrue(html.contains("href=\"https://cdn.example.org/lib.css\""));
  }

  @Test
  void emptyContextPathCreatesCorrectUrls() {
    String html = render(pageBuilder()
        .contextPath("")
        .addLocalStylesheet("/css/application.css")
        .context("Workspace", List.of(new AiraNavigationItem("Home", "/", true)))
        .build());

    assertTrue(html.contains("href=\"" + AiraDefaults.STYLESHEET_PATH + "?v=" + AiraWebVersion.get() + "\""));
    assertTrue(html.contains("href=\"/css/application.css?v=test\""));
    assertTrue(html.contains("href=\"/\" aria-current=\"page\""));
  }

  @Test
  void nonEmptyContextPathCreatesCorrectUrls() {
    String html = render(pageBuilder()
        .contextPath("/aira-web-demo")
        .addLocalStylesheet("/css/application.css")
        .context("Workspace", List.of(new AiraNavigationItem("Home", "/", true)))
        .build());

    assertTrue(html.contains("href=\"/aira-web-demo" + AiraDefaults.STYLESHEET_PATH + "?v=" + AiraWebVersion.get() + "\""));
    assertTrue(html.contains("href=\"/aira-web-demo/css/application.css?v=test\""));
    assertTrue(html.contains("href=\"/aira-web-demo/\" aria-current=\"page\""));
  }

  @Test
  void contextNavigationReceivesAriaCurrent() {
    String html = render(pageBuilder()
        .context("Emerging Standards", List.of(
            new AiraNavigationItem("Home", "/", true),
            new AiraNavigationItem("Topics", "/topics", false)))
        .build());

    assertTrue(html.contains("<section class=\"aira-context-header\""));
    assertTrue(html.contains("Emerging Standards"));
    assertTrue(html.contains("href=\"/\" aria-current=\"page\">Home</a>"));
    assertTrue(html.contains("href=\"/topics\">Topics</a>"));
  }

  @Test
  void contextTitleIsPlainTextWithoutTitleHref() {
    String html = render(pageBuilder()
        .context("Emerging Standards", List.of(new AiraNavigationItem("Home", "/", true)))
        .build());

    assertTrue(html.contains("<p class=\"aira-context-title\">Emerging Standards</p>"));
    assertFalse(html.contains("aira-context-title__link"));
  }

  @Test
  void contextTitleLinksWhenTitleHrefIsSupplied() {
    String html = render(pageBuilder()
        .contextPath("/demo")
        .context("Space <One>", "/spaces/one/topics?x=\"&",
            List.of(new AiraNavigationItem("Home", "/", true)))
        .build());

    assertTrue(html.contains("<p class=\"aira-context-title\"><a class=\"aira-context-title__link\" "
        + "href=\"/demo/spaces/one/topics?x=&quot;&amp;\">Space &lt;One&gt;</a></p>"));
  }

  @Test
  void blankContextTitleHrefRendersPlainText() {
    AiraContextConfig config = new AiraContextConfig("Workspace", "  ", List.of());
    String html = render(pageBuilder().context(config).build());

    assertNull(config.titleHref());
    assertTrue(html.contains("<p class=\"aira-context-title\">Workspace</p>"));
  }

  @Test
  void contextIsOmittedWhenNoContextIsSupplied() {
    String html = render(pageBuilder().build());

    assertFalse(html.contains("aira-context-header"));
    assertFalse(html.contains("aira-context-nav"));
  }

  @Test
  void optionalHeaderControlsRenderWhenConfigured() {
    String html = render(pageBuilder()
        .addGlobalAction("Explore", "/explore", "secondary")
        .search(new AiraSearchConfig("/search", "q", "Search InteropHub", "Search topics"))
        .account(new AiraAccountConfig("Nathan", "Sign out", "/logout"))
        .environment(new AiraEnvironmentConfig("Local", "Local development environment"))
        .build());

    assertTrue(html.contains("class=\"aira-global-search\""));
    assertTrue(html.contains("name=\"q\""));
    assertTrue(html.contains("placeholder=\"Search topics\""));
    assertTrue(html.contains("class=\"aira-button aira-button--secondary\" href=\"/explore\""));
    assertTrue(html.contains("class=\"aira-account-label\">Nathan</span>"));
    assertTrue(html.contains("href=\"/logout\">Sign out</a>"));
    assertTrue(html.contains("class=\"aira-environment-badge\" title=\"Local development environment\">Local</span>"));
  }

  @Test
  void tertiaryGlobalActionVariantIsAllowed() {
    String html = render(pageBuilder()
        .addGlobalAction("Details", "/details", "tertiary")
        .build());

    assertTrue(html.contains("class=\"aira-button aira-button--tertiary\" href=\"/details\""));
  }

  @Test
  void globalActionWithBadgeCountRendersBadgeMarkup() {
    String html = render(pageBuilder()
        .addGlobalAction("Action needed", "/welcome", "primary", 3)
        .build());

    assertTrue(html.contains(
        "class=\"aira-button aira-button--primary aira-button--has-badge\" href=\"/welcome\""));
    assertTrue(html.contains("aria-label=\"Action needed, 3 pending\""));
    assertTrue(html.contains("<span class=\"aira-badge-count\" aria-hidden=\"true\">3</span>"));
  }

  @Test
  void globalActionWithZeroOrNegativeBadgeCountOmitsBadge() {
    String html = render(pageBuilder()
        .addGlobalAction("No badge", "/none", "secondary", 0)
        .build());

    assertFalse(html.contains("aira-button--has-badge"));
    assertFalse(html.contains("aira-badge-count"));
  }

  @Test
  void optionalHeaderControlsAreOmittedByDefault() {
    String html = render(pageBuilder().build());

    assertFalse(html.contains("aira-global-search"));
    assertFalse(html.contains("aira-global-actions"));
    assertFalse(html.contains("aira-account-area"));
    assertFalse(html.contains("aira-environment-badge"));
  }

  @Test
  void requiredFooterTextIsPresent() {
    String html = render(pageBuilder().build());

    assertTrue(html.contains("American Immunization Registry Association (AIRA)</a> supports collaboration"));
    assertTrue(html.contains(AiraDefaults.INSTITUTIONAL_DESCRIPTION));
  }

  @Test
  void applicationNameAndVersionAppearInFooter() {
    String html = render(pageBuilder()
        .applicationName("Registry Tool")
        .applicationVersion("2.3.4")
        .build());

    assertTrue(html.contains("Registry Tool version 2.3.4"));
  }

  @Test
  void defaultLegalUrlsArePresent() {
    String html = render(pageBuilder().build());

    assertTrue(html.contains(AiraDefaults.AIRA_WEBSITE_URL));
    assertTrue(html.contains(AiraDefaults.PRIVACY_POLICY_URL));
    assertTrue(html.contains(AiraDefaults.TERMS_OF_USE_URL));
  }

  @Test
  void copyrightYearOverrideWorks() {
    String html = render(pageBuilder()
        .footerConfig(AiraFooterConfig.builder().copyrightYear(2031).build())
        .build());

    assertTrue(html.contains("Copyright 2031"));
  }

  @Test
  void textValuesAreHtmlEscaped() {
    String html = render(pageBuilder()
        .applicationName("Demo <Tool>")
        .pageHeading("Heading & More")
        .pageIntro("Intro \"quoted\"")
        .context("Context <One>", List.of(new AiraNavigationItem("A&B", "/a", true)))
        .build());

    assertTrue(html.contains("Demo &lt;Tool&gt;"));
    assertTrue(html.contains("Heading &amp; More"));
    assertTrue(html.contains("Intro &quot;quoted&quot;"));
    assertTrue(html.contains("Context &lt;One&gt;"));
    assertTrue(html.contains(">A&amp;B</a>"));
  }

  @Test
  void attributeValuesAreHtmlEscaped() {
    String html = render(pageBuilder()
        .addLocalStylesheet("/css/app\"bad.css")
        .context("Docs", List.of(new AiraNavigationItem("Docs", "/docs?x=\"<", true)))
        .logo(new AiraLogo("/images/logo\".svg", "AIRA \"Logo\""))
        .search(new AiraSearchConfig("/search?x=\"", "q\"bad", "Search", "quoted \" text"))
        .build());

    assertTrue(html.contains("href=\"/css/app&quot;bad.css?v=test\""));
    assertTrue(html.contains("href=\"/docs?x=&quot;&lt;\""));
    assertTrue(html.contains("src=\"/images/logo&quot;.svg\""));
    assertTrue(html.contains("alt=\"AIRA &quot;Logo&quot;\""));
    assertTrue(html.contains("action=\"/search?x=&quot;\""));
    assertTrue(html.contains("name=\"q&quot;bad\""));
    assertTrue(html.contains("placeholder=\"quoted &quot; text\""));
  }

  @Test
  void blankOptionalValuesDoNotGenerateMalformedMarkup() {
    String html = render(pageBuilder()
        .applicationSubtitle(" ")
        .pageHeading(" ")
        .pageIntro(" ")
        .identityHref(" ")
        .account(new AiraAccountConfig(" ", "Sign in", "/login"))
        .build());

    assertFalse(html.contains("aira-app-subtitle"));
    assertFalse(html.contains("<h1 class=\"aira-page-title\">"));
    assertFalse(html.contains("<p class=\"aira-page-intro\">"));
    assertFalse(html.contains("aira-identity-link"));
    assertFalse(html.contains("aira-account-label"));
  }

  @Test
  void requiredFieldsRejectInvalidValues() {
    assertThrows(IllegalArgumentException.class, () -> pageBuilder().applicationName(" ").build());
    assertThrows(IllegalArgumentException.class, () -> pageBuilder().applicationVersion(null).build());
    assertThrows(IllegalArgumentException.class, () -> pageBuilder().documentTitle("").build());
    assertThrows(IllegalArgumentException.class, () -> new AiraNavigationItem("", "/", false));
    assertThrows(IllegalArgumentException.class, () -> new AiraSearchConfig("", "q", "Search", ""));
    assertThrows(IllegalArgumentException.class, () -> new AiraActionItem("Bad", "/", "bad class"));
  }

  @Test
  void generatedPageContainsMatchingMajorOpeningAndClosingElements() {
    String html = render(pageBuilder().build());

    assertEquals(count(html, "<html"), count(html, "</html>"));
    assertEquals(count(html, "<head>"), count(html, "</head>"));
    assertEquals(count(html, "<body>"), count(html, "</body>"));
    assertEquals(count(html, "<main "), count(html, "</main>"));
    assertEquals(count(html, "<footer "), count(html, "</footer>"));
  }

  private static AiraPage.Builder pageBuilder() {
    return AiraPage.builder()
        .applicationName("AIRA Web Demo")
        .applicationVersion("test")
        .documentTitle("AIRA Component Test");
  }

  private static String render(AiraPage page) {
    StringWriter stringWriter = new StringWriter();
    PrintWriter writer = new PrintWriter(stringWriter);
    page.writeStart(writer);
    writer.println("<section>Application content</section>");
    page.writeEnd(writer);
    writer.flush();
    return stringWriter.toString();
  }

  private static int count(String value, String token) {
    int count = 0;
    int index = value.indexOf(token);
    while (index >= 0) {
      count++;
      index = value.indexOf(token, index + token.length());
    }
    return count;
  }
}
