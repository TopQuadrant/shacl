package org.topbraid.shacl.validation;

import org.apache.jena.rdf.model.Resource;
import org.topbraid.shacl.validation.messages.MessageProvider;
import org.topbraid.shacl.validation.messages.PropertiesMessageProvider;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * Configures the behavior of the validation engine.
 */
public class ValidationEngineConfiguration {

    // By default don't produce sh:detail
    private boolean reportDetails = false;

    // By default validate all constraints
    private Set<Resource> skippedConstraintComponents = new HashSet<>();

    // By default validate shapes
    private boolean validateShapes = true;

    // By default collect all possible errors
    private int validationErrorBatch = -1;

    // Shared, so that every engine uses the same cache of messages
    private static final MessageProvider DEFAULT_MESSAGE_PROVIDER = new PropertiesMessageProvider();

    // By default use the messages that come with the engine
    private MessageProvider messageProvider = DEFAULT_MESSAGE_PROVIDER;

    // By default produce English messages without language tag
    private List<String> messageLanguages = Collections.emptyList();


    /**
     * Creates a clone of this, with exactly the same values.
     */
    @Override
    public ValidationEngineConfiguration clone() {
        ValidationEngineConfiguration c = new ValidationEngineConfiguration();
        c.reportDetails = this.reportDetails;
        c.skippedConstraintComponents = new HashSet<>(this.skippedConstraintComponents);
        c.validateShapes = this.validateShapes;
        c.validationErrorBatch = this.validationErrorBatch;
        c.messageProvider = this.messageProvider;
        c.messageLanguages = this.messageLanguages;
        return c;
    }


    /**
     * Checks whether the report shall include sh:detail triples (for sh:node etc).
     *
     * @return true to report details (false is default)
     */
    public boolean getReportDetails() {
        return reportDetails;
    }

    /**
     * Specifies whether the report shall include sh:detail triples where supported.
     *
     * @param reportDetails true to produce sh:details, false for the default
     * @return current configuration after modification
     */
    public ValidationEngineConfiguration setReportDetails(boolean reportDetails) {
        this.reportDetails = reportDetails;
        return this;
    }

    /**
     * Maximum number of validations before returning the report.
     *
     * @return number of validations or -1 to mean all validations
     */
    public int getValidationErrorBatch() {
        return validationErrorBatch;
    }

    /**
     * Set the maximum number of validations before returning the report.
     *
     * @param validationErrorBatch maximum number of validations or -1 for all validations
     * @return current configuration after modification
     */
    public ValidationEngineConfiguration setValidationErrorBatch(int validationErrorBatch) {
        this.validationErrorBatch = validationErrorBatch;
        return this;
    }

    /**
     * Should the engine validates shapes
     *
     * @return boolean flag for shapes validation
     */
    public boolean getValidateShapes() {
        return validateShapes;
    }

    /**
     * Sets an option for the engine to validate shapes
     *
     * @param validateShapes boolean flat indicating if shapes must be validated
     * @return current configuration after modification
     */
    public ValidationEngineConfiguration setValidateShapes(boolean validateShapes) {
        this.validateShapes = validateShapes;
        return this;
    }

    /**
     * Checks whether the engine should skip constraints of a given constraint component.
     *
     * @param component the constraint component
     * @return true  if component shall be skipped
     */
    public boolean isSkippedConstraintComponent(Resource component) {
        return skippedConstraintComponents.contains(component);
    }

    public void addSkippedConstraintComponent(Resource component) {
        skippedConstraintComponents.add(component);
    }


    /**
     * Gets the provider of the default sh:resultMessage texts, used for constraints whose shape has no sh:message.
     *
     * @return the message provider (by default a {@link PropertiesMessageProvider} for the messages that come with the engine)
     */
    public MessageProvider getMessageProvider() {
        return messageProvider;
    }

    /**
     * Sets the provider of the default sh:resultMessage texts, used for constraints whose shape has no sh:message.
     *
     * @param messageProvider the message provider, not null
     * @return this configuration
     */
    public ValidationEngineConfiguration setMessageProvider(MessageProvider messageProvider) {
        this.messageProvider = Objects.requireNonNull(messageProvider, "messageProvider");
        return this;
    }

    /**
     * Gets the languages of the default sh:resultMessage texts.
     *
     * @return the language tags, in order (empty by default)
     * @see #setMessageLanguages(List)
     */
    public List<String> getMessageLanguages() {
        return messageLanguages;
    }

    /**
     * Sets the languages of the default sh:resultMessage texts, used for constraints whose shape has no sh:message.
     * For each language that the message provider has a message in, the result gets one sh:resultMessage
     * with that language tag, e.g. "..."@ja. Languages without a message are left out; if none of them has one,
     * the result gets the English message without language tag.
     * With no languages (the default), each result gets the English message without language tag.
     *
     * @param languageTags BCP 47 language tags such as "en", "ja" or "pt-BR"
     * @return this configuration
     */
    public ValidationEngineConfiguration setMessageLanguages(List<String> languageTags) {
        this.messageLanguages = Collections.unmodifiableList(new ArrayList<>(languageTags));
        return this;
    }

    /**
     * Sets the languages of the default sh:resultMessage texts.
     *
     * @param languageTags BCP 47 language tags such as "en", "ja" or "pt-BR"
     * @return this configuration
     * @see #setMessageLanguages(List)
     */
    public ValidationEngineConfiguration setMessageLanguages(String... languageTags) {
        return setMessageLanguages(Arrays.asList(languageTags));
    }
}
