# a03p01-json-mode-structured-output-poc

Level 3 — Structured Output & Tool Use. First POC in the level: forcing a Bedrock model to answer with only a JSON object that matches a described schema, deserializing that JSON into a Java `record` with Jackson, and retrying when the model returns malformed or incomplete JSON.

## What's demonstrated

- `BedrockRuntimeConfig` / `BedrockProperties` — same client wiring as `a01p02` (region/credentials-provider configurable, `aws.bedrock.model-id` bound from config); also exposes a plain `ObjectMapper` bean (this POC's `pom.xml` doesn't pull in `spring-boot-starter-web`/`-json`, so Jackson autoconfiguration never fires — the bean has to be declared explicitly).
- `MovieRecommendation` — the target `record` (`title`, `year`, `genre`, `reason`) the model's JSON reply is deserialized into.
- `JsonStructuredOutputService` — injects a schema description into the `ConverseRequest` system prompt, strips markdown fences/surrounding prose from the reply with a regex before parsing, validates the four required fields are present, and retries (up to 3 attempts) with explicit error feedback appended to the user message when parsing fails.
- `StructuredOutputException` — thrown once retries are exhausted, wrapping the last parse failure.
- `JsonModeDemoRunner` — `CommandLineRunner` that checks credentials resolve before calling, logs the parsed `MovieRecommendation` fields, and catches/logs any failure without crashing the app.

## Requirements

**IAM permissions** — same as `a01p02`: `bedrock:InvokeModel`/`bedrock:InvokeModelWithResponseStream` scoped to the model/inference-profile ARNs invoked, provisioned as an assumable IAM role by `terraform/`.

**Bedrock model access** — enable model access for the model(s) invoked in the Bedrock console (Model access page), per region. One-time manual step, not scriptable via Terraform.

**Same model/region gotcha as `a01p02`**: defaults to `us.amazon.nova-micro-v1:0` (cross-region inference profile) because `amazon.nova-micro-v1:0` only supports `INFERENCE_PROFILE` inference type in `us-east-2`, not on-demand.

## Why forced JSON here is prompt-based, not an API flag

Bedrock's Converse API has no "JSON mode" response-format flag the way some other model APIs do — the schema has to be described in the system prompt and the model trusted to comply. That's why `JsonStructuredOutputService` treats a malformed reply as an expected failure mode (regex-extracts the JSON object from any surrounding prose/fences, validates required fields, retries with feedback) rather than something the SDK guarantees away. `a03p02`'s tool-use `inputSchema` is the actual schema-enforced alternative — this POC exists to show why you'd reach for that instead once correctness matters.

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
CREDS=$(aws sts assume-role --role-arn "$ROLE_ARN" --role-session-name a03p01-local --query Credentials --output json)
export AWS_ACCESS_KEY_ID=$(echo "$CREDS" | jq -r .AccessKeyId)
export AWS_SECRET_ACCESS_KEY=$(echo "$CREDS" | jq -r .SecretAccessKey)
export AWS_SESSION_TOKEN=$(echo "$CREDS" | jq -r .SessionToken)
export AWS_REGION=$(terraform output -raw aws_region)

# ... run the app/tests against live AWS ...

terraform destroy
```

Provisions `aws_iam_role` (trust policy allows any principal in this account to `sts:AssumeRole`, scoped down from the account root for local-dev simplicity) plus `aws_iam_role_policy` granting `bedrock:InvokeModel`/`bedrock:InvokeModelWithResponseStream` on the specific model/inference-profile ARNs used.

## Running tests

```sh
mvn test   # no credentials: contextLoads + JsonStructuredOutputServiceTest (mocked) run, live test skips
# assume the role as above, export AWS_ACCESS_KEY_ID/AWS_SECRET_ACCESS_KEY/AWS_SESSION_TOKEN/AWS_REGION
mvn test   # live test now exercises JsonStructuredOutputService against real Bedrock
```

`JsonStructuredOutputServiceTest` covers: clean-JSON parsing, extracting JSON from markdown-fenced/prose-wrapped replies, rejecting JSON missing required fields, a mocked retry-then-succeed round trip (asserting the second request's user message carries the parse-failure feedback), and exhausting retries to throw `StructuredOutputException` — all via a mocked `BedrockRuntimeClient`, no live call or credentials needed.

## Running the app

```sh
mvn spring-boot:run
```

Prints `[a03p01] ...`-prefixed log lines: credential resolution status, the model invoked, the parsed `MovieRecommendation` fields — or a caught/logged failure. Confirmed live against `us.amazon.nova-micro-v1:0` in `us-east-2`.

## `.gitignore`

No POC-local `.gitignore` needed — the repo-root `.gitignore` already excludes `target/` and Terraform's local state files for every module.
