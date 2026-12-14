package org.topbraid.shacl.validation.java;

import org.topbraid.shacl.engine.Constraint;

/**
 * Validator for sh:maxLength constraints.
 *
 * @author Holger Knublauch
 */
class MaxLengthConstraintExecutor extends AbstractLengthConstraintExecutor {

    MaxLengthConstraintExecutor(Constraint constraint) {
        super(constraint);
    }


    @Override
    protected String getMessageKey() {
        return "maxLength.violation";
    }


    @Override
    protected boolean isInvalidLength(int actualLength, int expectedLength) {
        return actualLength > expectedLength;
    }
}
