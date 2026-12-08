package me.lotusfx.hyperfactions.platform.bukkit.bootstrap;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.file.Files;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Downloads runtime dependencies into a libs folder and injects JARs into the plugin classloader.
 * Nothing external needs to be pre-installed: required libraries are fetched at server start.
 */
public final class DependencyManager {

    private static final String MAVEN_CENTRAL = "https://repo1.maven.org/maven2/";

    /** Simple Maven artifact coordinate. */
    public static final class Artifact {
        public final String group;
        public final String name;
        public final String version;

        public Artifact(String group, String name, String version) {
            this.group = group;
            this.name = name;
            this.version = version;
        }

        public String fileName() {
            return name + "-" + version + ".jar";
        }

        public String url() {
            String groupPath = group.replace('.', '/');
            return MAVEN_CENTRAL + groupPath + '/' + name + '/' + version + '/' + fileName();
        }
    }

    /** Full dependency list required at runtime (Adventure, economy, storage, core, etc.). */
    public static final Artifact[] MAVEN_ARTIFACTS = new Artifact[]{
            // ---- Adventure ----
            new Artifact("net.kyori", "adventure-api", "4.26.1"),
            new Artifact("net.kyori", "adventure-key", "4.26.1"),
            new Artifact("net.kyori", "adventure-text-minimessage", "4.26.1"),
            new Artifact("net.kyori", "adventure-text-serializer-legacy", "4.26.1"),
            new Artifact("net.kyori", "adventure-text-serializer-plain", "4.26.1"),
            new Artifact("net.kyori", "examination-api", "1.3.0"),
            new Artifact("net.kyori", "examination-string", "1.3.0"),
            new Artifact("org.slf4j", "slf4j-api", "1.7.36"),

            // ---- Core ----
            new Artifact("com.github.ben-manes.caffeine", "caffeine", "2.9.3"),
            new Artifact("com.google.code.gson", "gson", "2.11.0"),
            new Artifact("org.yaml", "snakeyaml", "1.33"),

            // ---- Storage ----
            new Artifact("com.zaxxer", "HikariCP", "4.0.3"),
            new Artifact("org.xerial", "sqlite-jdbc", "3.46.1.3"),
            new Artifact("com.mysql", "mysql-connector-j", "8.4.0"),
            new Artifact("org.postgresql", "postgresql", "42.7.4"),
            new Artifact("com.h2database", "h2", "2.2.224"),

            // ---- Common ----
            new Artifact("org.jetbrains", "annotations", "26.0.2-1"),
    };

    /** Bukkit plugins auto-downloaded if not installed. */
    public static final String[] OPTIONAL_PLUGINS = new String[]{
            // Vault economy API provider (actual economy provider can be any Vault-compatible plugin)
            "Vault",
            // PlaceholderAPI expansion support
            "PlaceholderAPI",
    };

    private DependencyManager() {
    }

    /**
     * Ensure all Maven artifacts are downloaded into libDir and injected into classpath.
     */
    public static void bootstrapMaven(File libDir, ClassLoader classLoader, Logger logger) {
        if (!libDir.exists() && !libDir.mkdirs()) {
            logger.warning("Could not create library directory: " + libDir);
        }

        for (Artifact artifact : MAVEN_ARTIFACTS) {
            File target = new File(libDir, artifact.fileName());
            try {
                if (!target.exists() || target.length() == 0) {
                    logger.info("Downloading " + artifact.group + ':' + artifact.name + ':' + artifact.version + " ...");
                    download(artifact.url(), target, logger);
                }
                inject(target, classLoader, logger);
            } catch (Exception e) {
                logger.log(Level.WARNING, "Failed to prepare dependency " + artifact.fileName()
                        + " - some features may not work", e);
            }
        }
    }

    /**
     * Ensure optional Bukkit plugins are downloaded to pluginsFolder if not already installed.
     * They can be loaded on the next restart or loaded at runtime if Bukkit allows it.
     */
    public static void bootstrapOptionalPlugins(File pluginsFolder, Logger logger, boolean autoDownload) {
        if (!autoDownload) return;
        if (pluginsFolder == null || !pluginsFolder.isDirectory()) return;

        // Vault
        File vaultJar = new File(pluginsFolder, "Vault.jar");
        if (vaultJar.length() == 0) { /* no-op */ }
        tryDownloadOptionalPlugin(pluginsFolder, "Vault", 
                "https://github.com/MilkBowl/Vault/releases/download/1.7.3/Vault.jar",
                "Vault.jar", logger);

        tryDownloadOptionalPlugin(pluginsFolder, "PlaceholderAPI",
                "https://github.com/PlaceholderAPI/PlaceholderAPI/releases/download/2.12.3/PlaceholderAPI-2.12.3.jar",
                "PlaceholderAPI-2.12.3.jar", logger);
    }

    private static void tryDownloadOptionalPlugin(File pluginsFolder, String name, String url,
                                                  String fileName, Logger logger) {
        // Skip if a plugin with this name is already loaded OR a matching jar exists
        try {
            ClassLoader loader = DependencyManager.class.getClassLoader();
            Class<?> bukkitClass = Class.forName("org.bukkit.Bukkit", true, loader);
            Object pm = bukkitClass.getMethod("getPluginManager").invoke(null);
            Object existing = pm.getClass().getMethod("getPlugin", String.class).invoke(pm, name);
            if (existing != null) {
                return;
            }
        } catch (Exception ignored) {
        }

        File target = new File(pluginsFolder, fileName);
        if (target.exists() && target.length() > 0) return;
        // Also check any jar in plugins folder containing name
        File[] matches = pluginsFolder.listFiles((dir, fn) ->
                fn.toLowerCase().contains(name.toLowerCase()) && fn.endsWith(".jar"));
        if (matches != null && matches.length > 0) return;

        try {
            logger.info("Downloading optional plugin " + name + " ...");
            download(url, target, logger);
            logger.info("Installed " + name + ". It may need a server restart to enable, or Bootstrap will attempt runtime load.");
            tryLoadAndEnableRuntime(target, name, logger);
        } catch (Exception e) {
            logger.log(Level.WARNING, "Could not auto-download optional plugin " + name
                    + ". Install it manually if needed.", e);
        }
    }

    private static void tryLoadAndEnableRuntime(File jarFile, String name, Logger logger) {
        try {
            ClassLoader loader = DependencyManager.class.getClassLoader();
            Class<?> bukkitClass = Class.forName("org.bukkit.Bukkit", true, loader);
            Object pm = bukkitClass.getMethod("getPluginManager").invoke(null);
            
            // pluginManager.loadPlugin(File)
            Object loaded = pm.getClass().getMethod("loadPlugin", File.class).invoke(pm, jarFile);
            if (loaded == null) return;
            
            // pluginManager.enablePlugin(Plugin)
            Class<?> pluginClass = Class.forName("org.bukkit.plugin.Plugin", true, loader);
            pm.getClass().getMethod("enablePlugin", pluginClass).invoke(pm, loaded);
            logger.info("Runtime-loaded optional plugin: " + name);
        } catch (Exception e) {
            logger.fine("Could not runtime-load " + name + " (will try again on restart): " + e.getMessage());
        }
    }

    /** Download a URL to a file. */
    public static void download(String url, File target, Logger logger) throws Exception {
        HttpURLConnection conn = null;
        InputStream in = null;
        OutputStream out = null;
        try {
            conn = (HttpURLConnection) new URL(url).openConnection();
            conn.setConnectTimeout(30000);
            conn.setReadTimeout(60000);
            conn.setRequestProperty("User-Agent", "HyperFactions-Bootstrap/1.0.0");
            conn.setInstanceFollowRedirects(true);
            int code = conn.getResponseCode();
            if (code < 200 || code >= 300) {
                throw new Exception("HTTP " + code + " for " + url);
            }
            in = conn.getInputStream();
            File tmp = new File(target.getParentFile(), target.getName() + ".part");
            out = new FileOutputStream(tmp);
            byte[] buffer = new byte[8192];
            int read;
            while ((read = in.read(buffer)) != -1) {
                out.write(buffer, 0, read);
            }
            out.close();
            out = null;
            in.close();
            in = null;
            
            // Atomic move
            try {
                Files.move(tmp.toPath(), target.toPath(), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            } catch (Exception e) {
                // Fallback
                if (tmp.renameTo(target)) { /* ok */ } else { throw e; }
            }
        } finally {
            if (in != null) try { in.close(); } catch (Exception ignored) {}
            if (out != null) try { out.close(); } catch (Exception ignored) {}
            if (conn != null) conn.disconnect();
        }
    }

    /** Inject a JAR into the plugin classloader. */
    public static void inject(File jarFile, ClassLoader classLoader, Logger logger) {
        if (jarFile == null || !jarFile.isFile()) return;
        try {
            URL url = jarFile.toURI().toURL();
            
            // Spigot/Paper PluginClassLoader has addURL; try direct public method
            try {
                java.lang.reflect.Method addURL = classLoader.getClass().getMethod("addURL", URL.class);
                addURL.setAccessible(true);
                addURL.invoke(classLoader, url);
                return;
            } catch (NoSuchMethodException ignored) {
            }
            
            // Try inherited getMethod chain
            Class<?> cl = classLoader.getClass();
            while (cl != null) {
                try {
                    java.lang.reflect.Method addURL = cl.getDeclaredMethod("addURL", URL.class);
                    addURL.setAccessible(true);
                    addURL.invoke(classLoader, url);
                    return;
                } catch (NoSuchMethodException e) {
                    cl = cl.getSuperclass();
                }
            }
            
            // Fall back: inject into URLClassLoader
            if (classLoader instanceof java.net.URLClassLoader) {
                java.lang.reflect.Method addURL = java.net.URLClassLoader.class.getDeclaredMethod("addURL", URL.class);
                addURL.setAccessible(true);
                addURL.invoke(classLoader, url);
                return;
            }
            
            logger.fine("Could not inject " + jarFile.getName() + " into classloader (may already be present)");
        } catch (Exception e) {
            logger.log(Level.FINE, "Could not inject " + jarFile.getName(), e);
        }
    }
}
