package org.topbraid.shacl;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.io.StringReader;

import org.apache.jena.rdf.model.Model;
import org.apache.jena.rdf.model.Resource;
import org.apache.jena.util.FileUtils;
import org.apache.jena.vocabulary.RDF;
import org.junit.Test;
import org.topbraid.jenax.util.JenaDatatypes;
import org.topbraid.jenax.util.JenaUtil;
import org.topbraid.shacl.validation.ResourceValidationReport;
import org.topbraid.shacl.validation.ValidationUtil;
import org.topbraid.shacl.vocabulary.DASH;
import org.topbraid.shacl.vocabulary.SH;

/**
 * Checks that sh:conforms agrees with the results of the report.
 * See https://github.com/TopQuadrant/shacl/issues/188
 */
public class TestReportConforms {

    private static final String PREFIXES =
            "@prefix sh: <http://www.w3.org/ns/shacl#> .\n" +
            "@prefix ex: <http://example.org/> .\n";

    private static final String DATA = PREFIXES + "ex:foo ex:p \"x\" .\n";

    // The IRI is not wrapped in <...>, so the query fails to parse and the engine reports a dash:FailureResult
    private static final String INVALID_SPARQL_SHAPE = PREFIXES +
            "ex:FooShape a sh:NodeShape ;\n" +
            "    sh:targetNode ex:foo ;\n" +
            "    sh:sparql [\n" +
            "        sh:select \"\"\"SELECT $this WHERE { $this https://foo.bar/predicate ?value . }\"\"\" ;\n" +
            "    ] .\n";

    private static Model parse(String turtle) {
        Model model = JenaUtil.createMemoryModel();
        model.read(new StringReader(turtle), "urn:dummy", FileUtils.langTurtle);
        return model;
    }

    private static Resource validate(String shapes) {
        return ValidationUtil.validateModel(parse(DATA), parse(shapes), false);
    }

    private static boolean conformsFlag(Resource report) {
        return JenaDatatypes.TRUE.equals(report.getProperty(SH.conforms).getObject());
    }

    @Test
    public void failureResultMakesReportNonConforming() {
        Resource report = validate(INVALID_SPARQL_SHAPE);

        assertTrue("expected a dash:FailureResult in the report",
                report.getModel().contains(null, RDF.type, DASH.FailureResult));
        assertFalse(conformsFlag(report));
    }

    @Test
    public void conformsFlagAgreesWithJavaReportForFailures() {
        Resource report = validate(INVALID_SPARQL_SHAPE);

        assertEquals(new ResourceValidationReport(report).conforms(), conformsFlag(report));
    }

    @Test
    public void reportWithoutResultsStillConforms() {
        Resource report = validate(PREFIXES +
                "ex:FooShape a sh:NodeShape ;\n" +
                "    sh:targetNode ex:foo ;\n" +
                "    sh:property [ sh:path ex:p ; sh:minCount 1 ] .\n");

        assertFalse(report.hasProperty(SH.result));
        assertTrue(conformsFlag(report));
    }

    @Test
    public void warningValidationResultIsStillNonConforming() {
        Resource report = validate(PREFIXES +
                "ex:FooShape a sh:NodeShape ;\n" +
                "    sh:targetNode ex:foo ;\n" +
                "    sh:property [ sh:path ex:p ; sh:minCount 2 ; sh:severity sh:Warning ] .\n");

        assertTrue(report.getModel().contains(null, SH.resultSeverity, SH.Warning));
        assertFalse(conformsFlag(report));
    }
}
