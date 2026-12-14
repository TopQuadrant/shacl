/*
 *  Licensed under the Apache License, Version 2.0 (the "License");
 *  you may not use this file except in compliance with the License.
 *  You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 *  Unless required by applicable law or agreed to in writing, software
 *  distributed under the License is distributed on an "AS IS" BASIS,
 *  WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 *  See the License for the specific language governing permissions and
 *  limitations under the License.
 *
 *  See the NOTICE file distributed with this work for additional
 *  information regarding copyright ownership.
 */
package org.topbraid.shacl.tools;

import org.apache.jena.rdf.model.Model;
import org.apache.jena.rdf.model.Resource;
import org.topbraid.jenax.util.JenaDatatypes;
import org.topbraid.shacl.validation.ValidationEngineConfiguration;
import org.topbraid.shacl.validation.ValidationUtil;
import org.topbraid.shacl.vocabulary.SH;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/**
 * Stand-alone utility to perform constraint validation of a given file.
 * <p>
 * Example arguments:
 * <p>
 * -datafile my.ttl
 * <p>
 * -messageLanguages de,en produces the default sh:resultMessage texts in these languages,
 * as language-tagged literals (see {@link ValidationEngineConfiguration#setMessageLanguages(List)})
 *
 * @author Holger Knublauch
 */
public class Validate extends AbstractTool {

    private final static String VALIDATE_SHAPES = "-validateShapes";
    private final static String ADD_BLANK_NODES = "-addBlankNodes";
    private final static String NO_IMPORTS = "-noImports";
    private final static String MESSAGE_LANGUAGES = "-messageLanguages";

    public static void main(String[] args) throws IOException {
        // Temporarily redirect system.err to avoid SLF4J warning
        PrintStream oldPS = System.err;
        System.setErr(new PrintStream(new ByteArrayOutputStream()));
        Validate validate = new Validate();
        System.setErr(oldPS);
        validate.run(args);
    }

    private void run(String[] args) throws IOException {
        List<String> messageLanguages;
        try {
            messageLanguages = getMessageLanguages(args);
        } catch (IllegalArgumentException ex) {
            System.err.println(ex.getMessage());
            System.exit(1);
            return;
        }
        Model dataModel = getDataModel(args);
        Model shapesModel = getShapesModel(args);
        String outFormat = getOutputFormat(args);
        if (shapesModel == null) {
            shapesModel = dataModel;
        }
        boolean validateShapes = Arrays.asList(args).contains(VALIDATE_SHAPES);
        boolean addBlankNodes = Arrays.asList(args).contains(ADD_BLANK_NODES);
        boolean noImports = Arrays.asList(args).contains(NO_IMPORTS);
        if (noImports) {
            dm.setProcessImports(false);
        }
        ValidationEngineConfiguration configuration = new ValidationEngineConfiguration()
                .setValidateShapes(validateShapes)
                .setMessageLanguages(messageLanguages);
        Resource report = ValidationUtil.validateModel(dataModel, shapesModel, configuration);

        if (addBlankNodes) {
            // If addBlankNodes is true, then the code will walk through the report and add the blank nodes to the report
            Model referencedNodes = BlankNodeFinder.findBlankNodes(report.getModel(), shapesModel);
            report.getModel().add(referencedNodes);
        }

        report.getModel().write(System.out, outFormat);

        if (report.hasProperty(SH.conforms, JenaDatatypes.FALSE)) {
            // See https://github.com/TopQuadrant/shacl/issues/56
            System.exit(1);
        }
    }


    /**
     * Gets the languages of the -messageLanguages option, e.g. "-messageLanguages de,en".
     *
     * @param args the command line arguments
     * @return the language tags, or an empty list if the option is not given
     * @throws IllegalArgumentException if the option has no value or a value is not a valid language tag
     */
    static List<String> getMessageLanguages(String[] args) {
        List<String> languages = new ArrayList<>();
        for (int i = 0; i < args.length; i++) {
            if (MESSAGE_LANGUAGES.equals(args[i])) {
                if (i + 1 >= args.length || args[i + 1].startsWith("-")) {
                    throw new IllegalArgumentException("Missing value for " + MESSAGE_LANGUAGES + ", e.g. " + MESSAGE_LANGUAGES + " de,en");
                }
                for (String tag : args[i + 1].split(",")) {
                    tag = tag.trim();
                    if (tag.isEmpty()) {
                        continue;
                    }
                    if ("und".equals(Locale.forLanguageTag(tag).toLanguageTag())) {
                        throw new IllegalArgumentException("Invalid language tag for " + MESSAGE_LANGUAGES + ": " + tag);
                    }
                    languages.add(tag);
                }
            }
        }
        return languages;
    }
}
