# a03p02-bedrock-tool-use-poc

Level 3 — Structured Output & Tool Use. Second POC in the level: Bedrock's actual schema-enforced mechanism for structured interaction — `ToolConfiguration`/`ToolSpecification` with a JSON Schema `inputSchema`, `ToolUseBlock`/`ToolResultBlock` round-tripping, and driving the automatic multi-turn tool-execution loop through the Converse API.

## What's demonstrated

- `BedrockRuntimeConfig` / `BedrockProperties` — same client wiring as `a03p01`.
- `CalculatorTool` — declares a `ToolSpecification` for a `calculator` tool with a JSON Schema `inputSchema` (`operation` enum, `a`/`b` numbers, all required) built via the SDK's `Document.mapBuilder()`/`listBuilder()`, and executes the four basic arithmetic operations against the `Document` input the model sends back.
- `BedrockToolUseService` — offers the tool via `ToolConfiguration.builder().tools(...)`, drives the Converse loop: send the conversation, check `ConverseResponse.stopReason()` for `TOOL_USE`, execute every `ToolUseBlock` found in the assistant's reply locally, append the results as `ToolResultBlock`s in a new user `Message`, and repeat until the model's `stopReason` is no longer `TOOL_USE` (capped at 5 turns to avoid an infinite loop if the model keeps asking).
- `BedrockToolUseDemoRunner` — `CommandLineRunner` that checks credentials resolve before calling, asks a question that requires exact arithmetic, logs the final reply after the tool round-trip, and catches/logs any failure without crashing the app.

## Requirements

**IAM permissions** — same as `a03p01`: `bedrock:InvokeModel`/`bedrock:InvokeModelWithResponseStream` scoped to the model/inference-profile ARNs invoked, provisioned as an assumable IAM role by `terraform/`. Tool use itself needs no extra IAM permission — the tool (the calculator) runs entirely in this JVM; Bedrock only ever sends back a *request* to call it, never calls it itself.

**Bedrock model access** — enable model access for the model(s) invoked in the Bedrock console (Model access page), per region. One-time manual step, not scriptable via Terraform.

**Model must support tool use** — confirmed live against `us.amazon.nova-micro-v1:0`, which correctly recognized the calculator tool, called it with `{"operation":"multiply","a":123.5,"b":42}`, and used the exact returned value (`5187.0`) in its final answer rather than computing the multiplication itself.

## Why this is the real fix for `a03p01`'s problem

`a03p01` had to hope the model's free-text reply happened to parse as JSON. Here, the `inputSchema` on `ToolSpecification` is actual JSON Schema that Bedrock validates the model's tool call against before it ever reaches `ToolUseBlock.input()` — malformed tool-call arguments are a Bedrock-side concern, not something this POC's code has to defensively regex out of a model's prose. The tradeoff: tool use is a different interaction shape (the model *asks to call something*, your code executes it and replies), not a drop-in replacement for "give me a JSON object" in one call.

## Setup

```sh
export AWS_REGION=us-east-2
aws configure   # or export AWS_ACCESS_KEY_ID / AWS_SECRET_ACCESS_KEY / AWS_SESSION_TOKEN
```

`application.yml` defaults `aws.bedrock.model-id` to `us.amazon.nova-micro-v1:0`. Override with `BEDROCK_MODEL_ID`.

## Terraform lifecycle

```sh
cd terraform
terraform init
terraform apply

# assume the provisioned role to get short-lived credentials
ROLE_ARN=$(terraform output -raw role_arn)
CREDS=$(aws sts assume-role --role-arn "$ROLE_ARN" --role-session-name a03p02-local --query Credentials --output json)
export AWS_ACCESS_KEY_ID=$(echo "$CREDS" | jq -r .AccessKeyId)
export AWS_SECRET_ACCESS_KEY=$(echo "$CREDS" | jq -r .SecretAccessKey)
export AWS_SESSION_TOKEN=$(echo "$CREDS" | jq -r .SessionToken)
export AWS_REGION=$(terraform output -raw aws_region)

# ... run the app/tests against live AWS ...

terraform destroy
```

Provisions `aws_iam_role` (trust policy allows any principal in this account to `sts:AssumeRole`) plus `aws_iam_role_policy` granting `bedrock:InvokeModel`/`bedrock:InvokeModelWithResponseStream` on the specific model/inference-profile ARNs used.

## Running tests

```sh
mvn test   # no credentials: contextLoads + CalculatorToolTest + BedrockToolUseServiceTest (mocked) run, live test skips
# assume the role as above, export AWS_ACCESS_KEY_ID/AWS_SECRET_ACCESS_KEY/AWS_SESSION_TOKEN/AWS_REGION
mvn test   # live test now exercises BedrockToolUseService against real Bedrock
```

`CalculatorToolTest` covers the four operations plus divide-by-zero and the `ToolSpecification`'s schema shape, no AWS client involved. `BedrockToolUseServiceTest` mocks `BedrockRuntimeClient` to assert the full multi-turn loop: a `TOOL_USE` response followed by the final `END_TURN` response, verifying the second request carries three messages (original user message, the assistant's tool-use message, and the tool-result message this POC's code built) and that the tool result text matches the calculator's actual output — plus a single-turn case where no tool is requested at all.

## Running the app

```sh
mvn spring-boot:run
```

Prints `[a03p02] ...`-prefixed log lines: credential resolution status, the model invoked, and the final reply after the tool round-trip — or a caught/logged failure. Confirmed live: the model called the calculator tool and reported `5187.0` for 123.5 × 42.

## `.gitignore`

No POC-local `.gitignore` needed — the repo-root `.gitignore` already excludes `target/` and Terraform's local state files for every module.
