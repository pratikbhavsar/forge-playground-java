package dev.forge.playground.todo;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import net.jqwik.api.Arbitraries;
import net.jqwik.api.Arbitrary;
import net.jqwik.api.ForAll;
import net.jqwik.api.Property;
import net.jqwik.api.Provide;

/**
 * Property-based tests (Lesson 5.6): rules that must hold for EVERY input, checked on many generated inputs.
 * No Spring context: the real Bean Validation engine on the request records, so thousands of tries are cheap.
 */
class TitleValidationPropertiesTests {

    private static final Validator VALIDATOR = Validation.buildDefaultValidatorFactory().getValidator();

    /** POST/PUT and PATCH must agree on which titles are acceptable. */
    @Property(tries = 2000)
    void post_and_patch_accept_the_same_titles(@ForAll("titles") String title) {
        boolean postAccepts = VALIDATOR.validateProperty(new TodoRequest(title, false), "title").isEmpty();
        boolean patchAccepts = VALIDATOR.validateProperty(new TodoPatchRequest(title, null), "title").isEmpty();
        assertThat(patchAccepts)
                .as("title %s: POST/PUT %s it, PATCH %s it", visible(title),
                        postAccepts ? "accepts" : "rejects", patchAccepts ? "accepts" : "rejects")
                .isEqualTo(postAccepts);
    }

    /** Short strings from a small alphabet full of tricky characters, so the corners get hit often. */
    @Provide
    Arbitrary<String> titles() {
        return Arbitraries.strings()
                .withChars("ab ")
                .withChars('\t', '\n', '\r', '\u000B', '\f', '\u0001', '\u00A0', '\u2003', '\u3000')
                .ofMinLength(0).ofMaxLength(6);
    }

    /** Make invisible characters readable in failure messages. */
    private static String visible(String s) {
        StringBuilder out = new StringBuilder("\"");
        s.codePoints().forEach(c -> out.append(c >= 0x21 && c < 0x7F ? Character.toString(c)
                : c == ' ' ? "\u2423" : String.format("\\u%04X", c)));
        return out.append('"').toString();
    }
}
