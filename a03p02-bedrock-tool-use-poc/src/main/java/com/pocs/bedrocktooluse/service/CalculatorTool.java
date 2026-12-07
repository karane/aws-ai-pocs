package com.pocs.bedrocktooluse.service;

import java.util.Map;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.core.document.Document;
import software.amazon.awssdk.services.bedrockruntime.model.ToolInputSchema;
import software.amazon.awssdk.services.bedrockruntime.model.ToolSpecification;

@Component
public class CalculatorTool {

    public static final String NAME = "calculator";

    public ToolSpecification specification() {
        Document schema = Document.mapBuilder()
                .putString("type", "object")
                .putDocument("properties", Document.mapBuilder()
                        .putDocument("operation", Document.mapBuilder()
                                .putString("type", "string")
                                .putList("enum", l -> l.addString("add").addString("subtract")
                                        .addString("multiply").addString("divide"))
                                .putString("description", "The arithmetic operation to perform")
                                .build())
                        .putDocument("a", Document.mapBuilder()
                                .putString("type", "number")
                                .putString("description", "The first operand")
                                .build())
                        .putDocument("b", Document.mapBuilder()
                                .putString("type", "number")
                                .putString("description", "The second operand")
                                .build())
                        .build())
                .putList("required", l -> l.addString("operation").addString("a").addString("b"))
                .build();

        return ToolSpecification.builder()
                .name(NAME)
                .description("Performs an exact arithmetic calculation (add, subtract, multiply, divide) on two numbers. "
                        + "Always use this tool instead of computing arithmetic yourself.")
                .inputSchema(ToolInputSchema.builder().json(schema).build())
                .build();
    }

    public double execute(Document input) {
        Map<String, Document> fields = input.asMap();
        String operation = fields.get("operation").asString();
        double a = fields.get("a").asNumber().doubleValue();
        double b = fields.get("b").asNumber().doubleValue();

        return switch (operation) {
            case "add" -> a + b;
            case "subtract" -> a - b;
            case "multiply" -> a * b;
            case "divide" -> {
                if (b == 0) {
                    throw new ArithmeticException("Division by zero");
                }
                yield a / b;
            }
            default -> throw new IllegalArgumentException("Unknown operation: " + operation);
        };
    }
}
