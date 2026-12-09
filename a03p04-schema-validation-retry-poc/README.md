# a03p04-schema-validation-retry-poc

Level 3 — Structured Output & Tool Use. Fourth (last Core) POC in the level: Bean Validation (`@NotNull`, `@Size`, `@Pattern`, `@Min`/`@Max`, `@DecimalMin`/`@DecimalMax`) on model output deserialized into a `record`, a retry loop that re-prompts the model on `ConstraintViolationException`, and extracting a model-reported confidence score alongside the structured fields.

## What's demonstrated

- `ProductReview` — the target `record` (`productName`, `rating`, `sentiment`, `summary`, `confidenceScore`), carrying `jakarta.validation` constraints: `@NotBlank`/`@Size` on text fields, `@Min`/`@Max` on the 1–5 rating, `@Pattern` enumerating the three allowed `sentiment` values, and `@DecimalMin`/`@DecimalMax` on `confidenceScore`.
- `ReviewExtractionService` — same forced-JSON-prompt + regex-extraction approach as `a03p01`, but adds a second failure mode on top of "didn't parse": *parsed fine but violates a business rule* (`rating: 9`, `sentiment: "meh"`, `confidenceScore: 1.5`). Both failure modes feed the same retry loop, with the specific violated field and message folded into the next prompt.
- `SchemaValidationException` — thrown once retries are exhausted, wrapping the last parse or validation failure.
- `SchemaValidationDemoRunner` — `CommandLineRunner` that checks credentials resolve before calling, extracts and validates a hardcoded negative product review, logs every field including the model's own `confidenceScore`, and catches/logs any failure without crashing the app.

## Requirements

**IAM permissions** — same as `a03p01`: `bedrock:InvokeModel`/`bedrock:InvokeModelWithResponseStream` scoped to the model/inference-profile ARNs invoked, provisioned as an assumable IAM role by `terraform/`.

**Bedrock model access** — enable model access for the model(s) invoked in the Bedrock console (Model access page), per region. One-time manual step, not scriptable via Terraform.

**Same model/region gotcha as `a03p01`**: defaults to `us.amazon.nova-micro-v1:0` (cross-region inference profile).

## Why validation is a second, separate failure mode from `a03p01`'s parsing

`a03p01` only had to ask "is this valid JSON with the right fields present?" This POC's model output can be syntactically perfect JSON that's still *wrong*: a `rating` of 9 on a 1–5 scale, a `sentiment` value that isn't one of the three allowed strings. Jackson's `readValue` succeeding says nothing about those rules — that's exactly what Bean Validation's `Validator.validate(review)` catches after the fact, throwing `ConstraintViolationException` with one `ConstraintViolation` per broken rule. The retry loop in `ReviewExtractionService.extract()` treats a caught `Exception` from either `parse()` (malformed JSON) or `validate()` (valid JSON, broken business rule) identically — both become specific feedback text appended to the next prompt.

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
CREDS=$(aws sts assume-role --role-arn "$ROLE_ARN" --role-session-name a03p04-local --query Credentials --output json)
export AWS_ACCESS_KEY_ID=$(echo "$CREDS" | jq -r .AccessKeyId)
export AWS_SECRET_ACCESS_KEY=$(echo "$CREDS" | jq -r .SecretAccessKey)
export AWS_SESSION_TOKEN=$(echo "$CREDS" | jq -r .SessionToken)
export AWS_REGION=$(terraform output -raw aws_region)

# ... run the app/tests against live AWS ...

terraform destroy
```

Provisions `aws_iam_role` plus `aws_iam_role_policy` granting `bedrock:InvokeModel`/`bedrock:InvokeModelWithResponseStream` on the model/inference-profile ARNs used.

## Running tests

```sh
mvn test   # no credentials: contextLoads + ReviewExtractionServiceTest (mocked) run, live test skips
# assume the role as above, export AWS_ACCESS_KEY_ID/AWS_SECRET_ACCESS_KEY/AWS_SESSION_TOKEN/AWS_REGION
mvn test   # live test now exercises ReviewExtractionService against real Bedrock
```

`ReviewExtractionServiceTest` covers: parsing clean JSON, `validate()` throwing `ConstraintViolationException` for an out-of-range `rating`, an invalid `sentiment` enum value, and an out-of-range `confidenceScore` (three separate business-rule violations, each asserted independently), a mocked retry-then-succeed round trip where the first response has an invalid rating and the second is valid (asserting the second request's prompt carries the word "rating" from the violation message), and exhausting retries to throw `SchemaValidationException` — all via a mocked `BedrockRuntimeClient` and a real Hibernate `Validator`, no live call needed.

## Running the app

```sh
mvn spring-boot:run
```

Prints `[a03p04] ...`-prefixed log lines: credential resolution status, the model invoked, and every validated `ProductReview` field including `confidenceScore` — or a caught/logged failure. Confirmed live against `us.amazon.nova-micro-v1:0`: extracted `rating=1`, `sentiment=negative`, `confidenceScore=0.95` from a hardcoded negative review, all within their validated ranges on the first attempt.

## `.gitignore`

No POC-local `.gitignore` needed — the repo-root `.gitignore` already excludes `target/` and Terraform's local state files for every module.
