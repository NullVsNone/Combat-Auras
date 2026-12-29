package com.combatauras.settings;

/** Cleans up names that the player types or imports before the side panel shows them. */
public final class DisplayName
{
    private static final String HTML = "<html>";

    private DisplayName()
    {
    }

    /**
     * On one line, and never starting with {@code <html>}: Swing would draw such a name as a web page, so an imported
     * one could load images from somebody's server.
     */
    public static String clean(String name, String fallback)
    {
        String out = name == null ? "" : name.replaceAll("\\s+", " ").trim();
        while (out.regionMatches(true, 0, HTML, 0, HTML.length()))
        {
            out = out.substring(HTML.length()).trim();
        }
        return out.isEmpty() ? fallback : out;
    }
}
