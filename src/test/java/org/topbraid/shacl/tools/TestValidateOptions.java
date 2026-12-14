package org.topbraid.shacl.tools;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;

public class TestValidateOptions {

    @Test
    public void testMessageLanguages() {
        assertEquals(Arrays.asList("ja", "en"),
                Validate.getMessageLanguages(new String[]{"-datafile", "d.ttl", "-messageLanguages", "ja,en"}));
        assertEquals(Arrays.asList("pt-BR", "en"),
                Validate.getMessageLanguages(new String[]{"-messageLanguages", " pt-BR , en,", "-noImports"}));
        assertEquals(Collections.emptyList(),
                Validate.getMessageLanguages(new String[]{"-datafile", "d.ttl"}));
    }

    @Test
    public void testMessageLanguagesMissingValue() {
        assertThrows(IllegalArgumentException.class,
                () -> Validate.getMessageLanguages(new String[]{"-datafile", "d.ttl", "-messageLanguages"}));
        assertThrows(IllegalArgumentException.class,
                () -> Validate.getMessageLanguages(new String[]{"-messageLanguages", "-noImports"}));
    }

    @Test
    public void testMessageLanguagesInvalidTag() {
        assertThrows(IllegalArgumentException.class,
                () -> Validate.getMessageLanguages(new String[]{"-messageLanguages", "en_US"}));
    }
}
