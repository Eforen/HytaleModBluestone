package tv.eforen.bluestone.logic;

/**
 * Enum representing logical operators for Bluestone gates.
 * Each operator implements a binary logic function (NOT uses only the first input).
 */
public enum LogicOperator {
    /**
     * AND gate: Output is 1 only if both inputs are 1
     */
    AND {
        @Override
        public int apply(int input1, int input2) {
            return (input1 != 0 && input2 != 0) ? 1 : 0;
        }
    },

    /**
     * OR gate: Output is 1 if either input is 1
     */
    OR {
        @Override
        public int apply(int input1, int input2) {
            return (input1 != 0 || input2 != 0) ? 1 : 0;
        }
    },

    /**
     * NOT gate: Output is the inverse of the first input (second input is ignored)
     */
    NOT {
        @Override
        public int apply(int input1, int input2) {
            return input1 == 0 ? 1 : 0;
        }
    },

    /**
     * NAND gate: Output is 0 only if both inputs are 1 (NOT AND)
     */
    NAND {
        @Override
        public int apply(int input1, int input2) {
            return (input1 != 0 && input2 != 0) ? 0 : 1;
        }
    },

    /**
     * XOR gate: Output is 1 if inputs differ
     */
    XOR {
        @Override
        public int apply(int input1, int input2) {
            return (input1 != input2) ? 1 : 0;
        }
    },

    /**
     * NOR gate: Output is 1 only if both inputs are 0 (NOT OR)
     */
    NOR {
        @Override
        public int apply(int input1, int input2) {
            return (input1 == 0 && input2 == 0) ? 1 : 0;
        }
    };

    /**
     * Applies the logical operator to two inputs.
     * 
     * @param input1 First input (0 or 1)
     * @param input2 Second input (0 or 1, ignored for NOT)
     * @return Output (0 or 1)
     */
    public abstract int apply(int input1, int input2);
}

