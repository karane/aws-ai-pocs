package com.pocs.bedrocktooluse.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import software.amazon.awssdk.core.document.Document;

class CalculatorToolTest {

    private final CalculatorTool tool = new CalculatorTool();

    @Test
    void addsTwoNumbers() {
        Document input = input("add", 2, 3);
        assertThat(tool.execute(input)).isEqualTo(5.0);
    }

    @Test
    void multipliesTwoNumbers() {
        Document input = input("multiply", 123.5, 42);
        assertThat(tool.execute(input)).isEqualTo(5187.0);
    }

    @Test
    void divisionByZeroThrows() {
        Document input = input("divide", 1, 0);
        assertThatThrownBy(() -> tool.execute(input)).isInstanceOf(ArithmeticException.class);
    }

    @Test
    void toolSpecificationDeclaresExpectedNameAndRequiredFields() {
        var spec = tool.specification();
        assertThat(spec.name()).isEqualTo(CalculatorTool.NAME);
        assertThat(spec.inputSchema().json().asMap().get("required").asList())
                .extracting(Document::asString)
                .containsExactlyInAnyOrder("operation", "a", "b");
    }

    private Document input(String operation, double a, double b) {
        return Document.mapBuilder()
                .putString("operation", operation)
                .putNumber("a", a)
                .putNumber("b", b)
                .build();
    }
}
