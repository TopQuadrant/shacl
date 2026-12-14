package org.topbraid.shacl;

import org.apache.jena.rdf.model.Literal;
import org.apache.jena.rdf.model.Model;
import org.apache.jena.rdf.model.Statement;
import org.junit.Test;
import org.topbraid.jenax.util.JenaUtil;
import org.topbraid.shacl.validation.ValidationEngineConfiguration;
import org.topbraid.shacl.validation.ValidationUtil;
import org.topbraid.shacl.validation.messages.MessageProvider;
import org.topbraid.shacl.validation.messages.PropertiesMessageProvider;
import org.topbraid.shacl.vocabulary.SH;

import java.io.StringReader;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

/**
 * Tests the default sh:resultMessage texts and their translations (issue #84).
 */
public class TestValidationMessages {

    private static final String SHAPES = String.join("\n",
            "@prefix sh: <http://www.w3.org/ns/shacl#> .",
            "@prefix xsd: <http://www.w3.org/2001/XMLSchema#> .",
            "@prefix ex: <http://example.org/> .",
            "ex:PersonShape a sh:NodeShape ; sh:targetClass ex:Person ;",
            "  sh:property [ sh:path ex:name ; sh:minCount 1 ] ;",
            "  sh:property [ sh:path ex:nickname ; sh:minCount 2 ] ;",
            "  sh:property [ sh:path ex:email ; sh:maxCount 1 ] ;",
            "  sh:property [ sh:path ex:birthDate ; sh:datatype xsd:date ] ;",
            "  sh:property [ sh:path ex:code ; sh:pattern \"^[A-Z]{2}'\" ] ;",
            "  sh:property [ sh:path ex:age ; sh:maxInclusive 150 ] ;",
            "  sh:property [ sh:path ex:phone ; sh:minCount 1 ; sh:message \"Phone missing\"@en, \"Telefon fehlt\"@de ] .");

    private static final String DATA = String.join("\n",
            "@prefix xsd: <http://www.w3.org/2001/XMLSchema#> .",
            "@prefix ex: <http://example.org/> .",
            "ex:alice a ex:Person ;",
            "  ex:nickname \"Al\" ;",
            "  ex:email \"a@example.org\", \"alice@example.org\" ;",
            "  ex:birthDate \"yesterday\" ;",
            "  ex:code \"ab\" ;",
            "  ex:age 200 .");


    private static Model validate(ValidationEngineConfiguration configuration) {
        Model shapes = JenaUtil.createMemoryModel().read(new StringReader(SHAPES), null, "TURTLE");
        Model data = JenaUtil.createMemoryModel().read(new StringReader(DATA), null, "TURTLE");
        return ValidationUtil.validateModel(data, shapes, configuration).getModel();
    }


    private static Set<Literal> getMessages(Model report, String pathLocalName) {
        Set<Literal> messages = new HashSet<>();
        for (Statement s : report.listStatements(null, SH.resultPath, report.getResource("http://example.org/" + pathLocalName)).toList()) {
            for (Statement m : s.getSubject().listProperties(SH.resultMessage).toList()) {
                messages.add(m.getLiteral());
            }
        }
        return messages;
    }


    private static Set<Literal> literals(Model model, String... valuesAndLangs) {
        Set<Literal> literals = new HashSet<>();
        for (int i = 0; i < valuesAndLangs.length; i += 2) {
            literals.add(valuesAndLangs[i + 1] == null
                    ? model.createLiteral(valuesAndLangs[i])
                    : model.createLiteral(valuesAndLangs[i], valuesAndLangs[i + 1]));
        }
        return literals;
    }


    @Test
    public void testDefaultEnglishMessagesUnchanged() {
        Model report = validate(new ValidationEngineConfiguration());
        assertEquals(literals(report, "Property needs to have at least 1 value", null), getMessages(report, "name"));
        assertEquals(literals(report, "Property needs to have at least 2 values, but found 1", null), getMessages(report, "nickname"));
        assertEquals(literals(report, "Property may only have 1 value, but found 2", null), getMessages(report, "email"));
        assertEquals(literals(report, "Value must be a valid literal of type date e.g. ('YYYY-MM-DD')", null), getMessages(report, "birthDate"));
        assertEquals(literals(report, "Value does not match pattern \"^[A-Z]{2}'\"", null), getMessages(report, "code"));
        assertEquals(literals(report, "Value is not less than or equal to 150", null), getMessages(report, "age"));
    }


    @Test
    public void testShapeMessagesWin() {
        Model report = validate(new ValidationEngineConfiguration().setMessageLanguages("ja"));
        assertEquals(literals(report, "Phone missing", "en", "Telefon fehlt", "de"), getMessages(report, "phone"));
    }


    @Test
    public void testLanguageTaggedMessages() {
        ValidationEngineConfiguration configuration = new ValidationEngineConfiguration()
                .setMessageProvider(new PropertiesMessageProvider("i18n/test-messages", getClass().getClassLoader()))
                .setMessageLanguages("ja", "pt-BR");
        Model report = validate(configuration);
        // Both languages have this message; pt-BR has its own text
        assertEquals(literals(report,
                        "プロパティには少なくとも1個の値が必要です", "ja",
                        "A propriedade precisa ter pelo menos 1 valor", "pt-BR"),
                getMessages(report, "name"));
        // Only pt has this message: pt-BR falls back to it, ja is left out
        assertEquals(literals(report, "A propriedade pode ter no máximo 1 valor, mas tem 2", "pt-BR"), getMessages(report, "email"));
        // No language has this message: English without language tag
        assertEquals(literals(report, "Value is not less than or equal to 150", null), getMessages(report, "age"));
    }


    @Test
    public void testEnglishLanguageTag() {
        Model report = validate(new ValidationEngineConfiguration().setMessageLanguages("en", "xx"));
        assertEquals(literals(report, "Property needs to have at least 1 value", "en"), getMessages(report, "name"));
    }


    @Test
    public void testCustomProvider() {
        MessageProvider provider = (key, locale, args) -> "de".equals(locale.getLanguage()) ? key + args.length : null;
        Model report = validate(new ValidationEngineConfiguration().setMessageProvider(provider).setMessageLanguages("de"));
        assertEquals(literals(report, "minCount.violation2", "de"), getMessages(report, "name"));
        // English fallback comes from the built-in messages when the custom provider has none
        report = validate(new ValidationEngineConfiguration().setMessageProvider(provider));
        assertEquals(literals(report, "Property needs to have at least 1 value", null), getMessages(report, "name"));
    }


    @Test
    public void testNoFallbackToEnglishText() {
        PropertiesMessageProvider provider = new PropertiesMessageProvider();
        assertNull(provider.getMessage("minCount.violation", Locale.JAPANESE, 1, 0));
        assertEquals("Property needs to have at least 1 value", provider.getMessage("minCount.violation", Locale.UK, 1, 0));
    }


    @Test
    public void testEveryKeyFormats() {
        PropertiesMessageProvider provider = new PropertiesMessageProvider();
        String[] keys = {"class.violation", "closed.violation", "comparison.indeterminate", "comparison.notComparable",
                "datatype.violation", "datatype.date.violation", "disjoint.violation", "equals.missing", "equals.unexpected",
                "expression.violation", "hasValue.violation", "in.violation", "languageIn.notLiteral", "languageIn.noLanguage",
                "languageIn.violation", "lessThan.violation", "lessThanOrEquals.violation", "maxCount.violation",
                "maxExclusive.violation", "maxInclusive.violation", "maxLength.violation", "minCount.violation",
                "minExclusive.violation", "minInclusive.violation", "minLength.violation", "node.violation",
                "nodeKind.violation", "not.violation", "or.violation", "or.datatypes.violation", "pattern.violation",
                "pattern.blankNode", "qualifiedMaxCount.violation", "qualifiedMinCount.violation", "singleLine.notLiteral",
                "singleLine.violation", "uniqueLang.violation", "and.violation", "xone.violation",
                "failure.createValidator", "failure.exception"};
        for (String key : keys) {
            String message = provider.getMessage(key, Locale.ENGLISH, 3, 2, "x");
            if (message == null || message.contains("{")) {
                throw new AssertionError("Bad message for " + key + ": " + message);
            }
        }
        assertEquals("Value must have exactly one of the following 3 shapes but conforms to 2: x",
                provider.getMessage("xone.violation", Locale.ENGLISH, 3, 2, "x"));
        assertEquals("Value has more than 5 characters", provider.getMessage("maxLength.violation", Locale.ENGLISH, 5));
        assertEquals("Property may only have 0 values, but found 1", provider.getMessage("maxCount.violation", Locale.ENGLISH, 0, 1));
    }
}
