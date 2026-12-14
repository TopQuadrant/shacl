package org.topbraid.shacl.validation.messages;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.text.MessageFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * A {@link MessageProvider} that reads messages from properties files on the classpath,
 * following the naming of Java resource bundles:
 * <ul>
 *     <li>{@code <baseName>.properties} holds the English messages, which also serve for the language {@code en},</li>
 *     <li>{@code <baseName>_<language>.properties} holds the messages for one language, e.g. {@code messages_ja.properties},</li>
 *     <li>{@code <baseName>_<language>_<COUNTRY>.properties} holds the messages for one regional variant, e.g. {@code messages_pt_BR.properties}.</li>
 * </ul>
 * The default base name is {@value #DEFAULT_BASE_NAME}, so a translation can be added by putting a file such as
 * {@code org/topbraid/shacl/validation/messages/messages_ja.properties} on the classpath, for example in a separate JAR.
 * When the classpath holds several files of the same name, their messages are merged, and the file found
 * first on the classpath wins for a key that more than one file defines.
 * <p>
 * The files are read as UTF-8. Each value is a {@link MessageFormat} pattern: arguments are written
 * {@code {0}}, {@code {1}}, ... and a single quote must be written as two ({@code ''}).
 * A key missing from a regional file is looked up in the file for its language; a key missing from a
 * language file has no message in that language (the English text is never used in its place).
 * <p>
 * The first time messages are requested in a language other than English that has no file at all,
 * a warning is logged (once per provider and language).
 */
public class PropertiesMessageProvider implements MessageProvider {

    private static final Logger logger = LoggerFactory.getLogger(PropertiesMessageProvider.class);

    public static final String DEFAULT_BASE_NAME = "org/topbraid/shacl/validation/messages/messages";

    private final String baseName;

    private final ClassLoader classLoader;

    // Messages per resource name, e.g. ".../messages_ja.properties"; an empty map if no such file exists
    private final Map<String, Map<String, String>> cache = new ConcurrentHashMap<>();

    // The languages already checked for having a file, so that a missing one is only reported once
    private final Set<Locale> checkedLocales = ConcurrentHashMap.newKeySet();


    /**
     * Creates a provider for the default messages of the engine, at {@value #DEFAULT_BASE_NAME}.
     */
    public PropertiesMessageProvider() {
        this(DEFAULT_BASE_NAME, PropertiesMessageProvider.class.getClassLoader());
    }


    /**
     * Creates a provider for messages at another location.
     *
     * @param baseName    the resource path of the files, without language suffix and extension,
     *                    e.g. {@code com/example/shacl-messages}
     * @param classLoader the class loader to find the files with
     */
    public PropertiesMessageProvider(String baseName, ClassLoader classLoader) {
        this.baseName = baseName;
        this.classLoader = classLoader;
    }


    @Override
    public String getMessage(String key, Locale locale, Object... args) {
        String pattern = getPattern(key, locale);
        if (pattern == null) {
            return null;
        }
        return new MessageFormat(pattern, locale).format(args == null ? new Object[0] : args);
    }


    /**
     * Gets the pattern of a message, without filling in its arguments.
     *
     * @param key    the message key
     * @param locale the language
     * @return the pattern, or null if there is none for this language
     */
    public String getPattern(String key, Locale locale) {
        List<String> suffixes = getSuffixes(locale);
        if (checkedLocales.add(locale)) {
            warnIfMissing(locale, suffixes);
        }
        for (String suffix : suffixes) {
            String pattern = getMessages(baseName + suffix + ".properties").get(key);
            if (pattern != null) {
                return pattern;
            }
        }
        return null;
    }


    private void warnIfMissing(Locale locale, List<String> suffixes) {
        if (Locale.ENGLISH.getLanguage().equals(locale.getLanguage())) {
            return; // The engine falls back to its built-in English messages
        }
        for (String suffix : suffixes) {
            if (!getMessages(baseName + suffix + ".properties").isEmpty()) {
                return;
            }
        }
        logger.warn("No SHACL validation messages found for language '{}' (looked for {}_{}.properties on the classpath): "
                + "default sh:resultMessage texts will not be produced in this language", locale.toLanguageTag(), baseName, locale.getLanguage());
    }


    // The file suffixes to look in, most specific first: e.g. "_pt_BR", "_pt" for pt-BR, and also "" for English
    private static List<String> getSuffixes(Locale locale) {
        List<String> suffixes = new ArrayList<>();
        String language = locale.getLanguage();
        if (language.isEmpty()) {
            return suffixes;
        }
        if (!locale.getCountry().isEmpty()) {
            suffixes.add("_" + language + "_" + locale.getCountry());
        }
        suffixes.add("_" + language);
        if (Locale.ENGLISH.getLanguage().equals(language)) {
            suffixes.add("");
        }
        return suffixes;
    }


    private Map<String, String> getMessages(String resourceName) {
        return cache.computeIfAbsent(resourceName, this::load);
    }


    private Map<String, String> load(String resourceName) {
        Map<String, String> messages = new HashMap<>();
        try {
            Enumeration<URL> urls = classLoader.getResources(resourceName);
            while (urls.hasMoreElements()) {
                Properties properties = new Properties();
                try (InputStream is = urls.nextElement().openStream(); Reader reader = new InputStreamReader(is, StandardCharsets.UTF_8)) {
                    properties.load(reader);
                }
                for (String key : properties.stringPropertyNames()) {
                    messages.putIfAbsent(key, properties.getProperty(key));
                }
            }
        } catch (IOException ex) {
            throw new UncheckedIOException("Could not read SHACL messages from " + resourceName, ex);
        }
        return Collections.unmodifiableMap(messages);
    }
}
