package org.topbraid.shacl.validation.messages;

import java.util.Locale;

/**
 * Produces the default {@code sh:resultMessage} texts of the validation engine in a given language.
 * <p>
 * Default messages are used for constraints whose shape does not declare its own {@code sh:message}.
 * Each message is identified by a key such as {@code minCount.violation}, and may take arguments
 * (for example the expected and actual number of values).
 * The keys and their English texts are listed in
 * {@code org/topbraid/shacl/validation/messages/messages.properties}.
 * <p>
 * The default implementation is {@link PropertiesMessageProvider}, which reads translations from
 * properties files on the classpath. Set a different implementation with
 * {@link org.topbraid.shacl.validation.ValidationEngineConfiguration#setMessageProvider(MessageProvider)},
 * for example to read messages from a database or to override some texts.
 */
public interface MessageProvider {

    /**
     * Gets the message for a key in a given language, with its arguments filled in.
     *
     * @param key    the message key, e.g. {@code minCount.violation}
     * @param locale the language of the message
     * @param args   the arguments of the message (may be empty)
     * @return the message, or null if this provider has no message for this key in exactly this language:
     * implementations should not fall back to another language, so that the engine never tags a message
     * with the wrong language
     */
    String getMessage(String key, Locale locale, Object... args);
}
