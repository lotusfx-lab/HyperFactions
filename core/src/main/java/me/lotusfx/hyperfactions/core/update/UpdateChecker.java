package me.lotusfx.hyperfactions.core.update;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Checks GitHub Releases for a newer HyperFactions version.
 */
public final class UpdateChecker {

    private static final Pattern TAG_NAME = Pattern.compile("\"tag_name\"\\s*:\\s*\"([^\"]+)\"");
    private static final Pattern HTML_URL = Pattern.compile("\"html_url\"\\s*:\\s*\"([^\"]+)\"");

    /** Result of an update check. */
    public static final class Result {
        public final boolean available;
        public final String currentVersion;
        public final String latestVersion;
        public final String url;
        public final String error;

        public Result(boolean available, String currentVersion, String latestVersion, String url, String error) {
            this.available = available;
            this.currentVersion = currentVersion;
            this.latestVersion = latestVersion;
            this.url = url;
            this.error = error;
        }

        public static Result error(String currentVersion, String error) {
            return new Result(false, currentVersion, "", "", error);
        }

        public static Result upToDate(String currentVersion, String latestVersion, String url) {
            return new Result(false, currentVersion, latestVersion, url, "");
        }

        public static Result available(String currentVersion, String latestVersion, String url) {
            return new Result(true, currentVersion, latestVersion, url, "");
        }
    }

    private UpdateChecker() {
    }

    /**
     * Query GitHub Releases for the latest version.
     *
     * @param repo "owner/repo" e.g. "lotusfx-lab/HyperFactions"
     * @param currentVersion current plugin version e.g. "1.0.0"
     */
    public static Result check(String repo, String currentVersion) {
        if (repo == null || repo.trim().isEmpty()) {
            return Result.error(currentVersion, "no repository configured");
        }
        String repoTrimmed = repo.trim();
        String apiUrl = "https://api.github.com/repos/" + repoTrimmed + "/releases/latest";

        HttpURLConnection conn = null;
        try {
            conn = (HttpURLConnection) new URL(apiUrl).openConnection();
            conn.setConnectTimeout(10000);
            conn.setReadTimeout(15000);
            conn.setRequestProperty("Accept", "application/vnd.github+json");
            conn.setRequestProperty("User-Agent", "HyperFactions-UpdateChecker/" + safe(currentVersion));

            int code = conn.getResponseCode();
            if (code == 404) {
                return Result.upToDate(safe(currentVersion), "", "");
            }
            if (code == 403) {
                // Possibly rate-limited; not an error worth screaming about
                return Result.upToDate(safe(currentVersion), "", "");
            }
            if (code < 200 || code >= 300) {
                return Result.error(safe(currentVersion), "GitHub returned HTTP " + code);
            }

            StringBuilder body = new StringBuilder();
            BufferedReader reader = new BufferedReader(
                    new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8));
            String line;
            int maxChars = 512 * 1024;
            while ((line = reader.readLine()) != null) {
                body.append(line);
                if (body.length() > maxChars) break;
            }
            reader.close();

            String tagName = extract(TAG_NAME, body.toString());
            String htmlUrl = extract(HTML_URL, body.toString());

            if (tagName == null || tagName.isEmpty()) {
                return Result.error(safe(currentVersion), "no release tag found");
            }

            String latest = stripV(tagName.trim());
            String current = stripV(safe(currentVersion));

            if (isNewer(latest, current)) {
                return Result.available(current, latest, htmlUrl == null ? "" : htmlUrl);
            }
            return Result.upToDate(current, latest, htmlUrl == null ? "" : htmlUrl);
        } catch (Exception e) {
            return Result.error(safe(currentVersion), e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage());
        } finally {
            if (conn != null) conn.disconnect();
        }
    }

    /** True if {@code latest} semantic version is newer than {@code current}. */
    public static boolean isNewer(String latest, String current) {
        int[] a = parseVersion(latest);
        int[] b = parseVersion(current);
        int len = Math.max(a.length, b.length);
        for (int i = 0; i < len; i++) {
            int x = i < a.length ? a[i] : 0;
            int y = i < b.length ? b[i] : 0;
            if (x != y) return x > y;
        }
        return false;
    }

    private static int[] parseVersion(String version) {
        if (version == null) return new int[]{0};
        String v = stripV(version.trim());
        // Strip anything after '-' or '+' (pre-release/build metadata)
        int dash = v.indexOf('-');
        if (dash >= 0) v = v.substring(0, dash);
        int plus = v.indexOf('+');
        if (plus >= 0) v = v.substring(0, plus);
        if (v.isEmpty()) return new int[]{0};
        String[] parts = v.split("\\.");
        int[] nums = new int[parts.length];
        for (int i = 0; i < parts.length; i++) {
            try {
                nums[i] = Integer.parseInt(parts[i].trim());
            } catch (NumberFormatException e) {
                nums[i] = 0;
            }
        }
        return nums;
    }

    private static String stripV(String s) {
        if (s == null) return "";
        String t = s.trim();
        if (t.startsWith("v") || t.startsWith("V")) return t.substring(1);
        return t;
    }

    private static String safe(String s) {
        return s == null ? "" : s;
    }

    private static String extract(Pattern pattern, String body) {
        Matcher m = pattern.matcher(body);
        if (m.find()) return m.group(1);
        return null;
    }
}
