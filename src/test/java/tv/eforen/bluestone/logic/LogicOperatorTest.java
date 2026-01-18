package tv.eforen.bluestone.logic;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for LogicOperator enum.
 * Tests all logical operators: AND, OR, NOT, NAND, XOR, NOR
 */
class LogicOperatorTest {

    @Test
    void testAND() {
        assertEquals(0, LogicOperator.AND.apply(0, 0), "0 AND 0 = 0");
        assertEquals(0, LogicOperator.AND.apply(0, 1), "0 AND 1 = 0");
        assertEquals(0, LogicOperator.AND.apply(1, 0), "1 AND 0 = 0");
        assertEquals(1, LogicOperator.AND.apply(1, 1), "1 AND 1 = 1");
    }

    @Test
    void testOR() {
        assertEquals(0, LogicOperator.OR.apply(0, 0), "0 OR 0 = 0");
        assertEquals(1, LogicOperator.OR.apply(0, 1), "0 OR 1 = 1");
        assertEquals(1, LogicOperator.OR.apply(1, 0), "1 OR 0 = 1");
        assertEquals(1, LogicOperator.OR.apply(1, 1), "1 OR 1 = 1");
    }

    @Test
    void testNOT() {
        assertEquals(1, LogicOperator.NOT.apply(0, 0), "NOT 0 = 1");
        assertEquals(0, LogicOperator.NOT.apply(1, 0), "NOT 1 = 0");
        // NOT only uses first input, second is ignored
    }

    @Test
    void testNAND() {
        assertEquals(1, LogicOperator.NAND.apply(0, 0), "0 NAND 0 = 1");
        assertEquals(1, LogicOperator.NAND.apply(0, 1), "0 NAND 1 = 1");
        assertEquals(1, LogicOperator.NAND.apply(1, 0), "1 NAND 0 = 1");
        assertEquals(0, LogicOperator.NAND.apply(1, 1), "1 NAND 1 = 0");
    }

    @Test
    void testXOR() {
        assertEquals(0, LogicOperator.XOR.apply(0, 0), "0 XOR 0 = 0");
        assertEquals(1, LogicOperator.XOR.apply(0, 1), "0 XOR 1 = 1");
        assertEquals(1, LogicOperator.XOR.apply(1, 0), "1 XOR 0 = 1");
        assertEquals(0, LogicOperator.XOR.apply(1, 1), "1 XOR 1 = 0");
    }

    @Test
    void testNOR() {
        assertEquals(1, LogicOperator.NOR.apply(0, 0), "0 NOR 0 = 1");
        assertEquals(0, LogicOperator.NOR.apply(0, 1), "0 NOR 1 = 0");
        assertEquals(0, LogicOperator.NOR.apply(1, 0), "1 NOR 0 = 0");
        assertEquals(0, LogicOperator.NOR.apply(1, 1), "1 NOR 1 = 0");
    }

    @Test
    void testAllOperatorsExist() {
        // Ensure all required operators are defined
        assertNotNull(LogicOperator.AND);
        assertNotNull(LogicOperator.OR);
        assertNotNull(LogicOperator.NOT);
        assertNotNull(LogicOperator.NAND);
        assertNotNull(LogicOperator.XOR);
        assertNotNull(LogicOperator.NOR);
    }
}

