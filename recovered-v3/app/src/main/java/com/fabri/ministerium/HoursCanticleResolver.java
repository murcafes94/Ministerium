package com.fabri.ministerium;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStreamReader;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Expands a named canticle linked by an installed Hours source. */
final class HoursCanticleResolver {
    private static final Pattern LINK = Pattern.compile(
            "(?is)<p\\b[^>]*>\\s*<a\\b[^>]*href=[\"']([^\"']+)[\"'][^>]*>"
                    + "\\s*(Benedictus|Magn[ií]ficat|Te Deum)\\s*</a>\\s*</p>");

    static String expand(String html, File source, File root) {
        Matcher links = LINK.matcher(html);
        StringBuffer output = new StringBuffer();
        while (links.find()) {
            String text = readSection(source, root, links.group(1), links.group(2));
            links.appendReplacement(output, Matcher.quoteReplacement(text.isEmpty() ? links.group() : text));
        }
        return links.appendTail(output).toString();
    }

    private static String readSection(File source, File root, String href, String name) {
        try {
            URI target = source.toURI().resolve(href);
            String fragment = target.getFragment();
            if (!"file".equals(target.getScheme()) || target.getAuthority() != null
                    || target.getQuery() != null || "".equals(fragment)) return "";
            URI fileUri = new URI("file", null, target.getPath(), null);
            File file = new File(fileUri).getCanonicalFile();
            if (!file.getPath().startsWith(root.getCanonicalPath() + File.separator)) return "";
            StringBuilder html = new StringBuilder();
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(
                    new FileInputStream(file), StandardCharsets.UTF_8))) {
                String line;
                while ((line = reader.readLine()) != null) html.append(line).append('\n');
            }
            String title = name.toLowerCase(java.util.Locale.ROOT).startsWith("magn")
                    ? "Magn[ií]ficat" : Pattern.quote(name);
            // Some books link a complete, single-canticle document without an anchor.
            // Do not guess a section when there is more than one heading.
            if (fragment == null) {
                Matcher single = Pattern.compile("(?is)<body\\b[^>]*>\\s*<h([1-6])\\b[^>]*>\\s*"
                        + title + "\\s*</h\\1>(.*?)</body\\s*>").matcher(html);
                if (!single.find()) return "";
                String content = single.group(2);
                if (Pattern.compile("(?is)<h[1-6]\\b").matcher(content).find()
                        || !content.contains("<p")) return "";
                return "<p>" + name + "</p>" + content;
            }
            String identifier = "\\bid=[\"']" + Pattern.quote(fragment) + "[\"']";
            Pattern heading = Pattern.compile("(?is)<h[1-6]\\b[^>]*" + identifier
                    + "[^>]*>\\s*" + title + "\\s*</h[1-6]>");
            Matcher start = heading.matcher(html);
            int contentStart;
            if (start.find()) {
                contentStart = start.end();
            } else {
                Pattern headingThenAnchor = Pattern.compile("(?is)<h[1-6]\\b[^>]*>\\s*"
                        + title + "\\s*</h[1-6]>\\s*(<p\\b[^>]*" + identifier + "[^>]*>)");
                Matcher found = headingThenAnchor.matcher(html);
                if (!found.find()) return "";
                contentStart = found.start(1);
            }
            Matcher end = Pattern.compile("(?is)<h[1-6]\\b|</body\\s*>").matcher(html);
            return end.find(contentStart) ? "<p>" + name + "</p>"
                    + html.substring(contentStart, end.start()) : "";
        } catch (Exception ignored) {
            return "";
        }
    }
}
