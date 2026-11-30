# a01p05-inference-parameters-poc

Level 1 — AWS SDK & Bedrock Fundamentals. Fifth and final **Core** POC in the roadmap: `InferenceConfiguration` — the parameters shared across every provider on the Converse API (`temperature`/`topP`/`maxTokens`/`stopSequences`) — and `additionalModelRequestFields`, the escape hatch for provider-specific knobs (like Anthropic's `top_k`) that have no equivalent in the common configuration.

## What's demonstrated

- `BedrockRuntimeConfig`/`BedrockProperties` — same config pattern as `a01p02`/`a01p03`, wiring the sync `BedrockRuntimeClient`.
- `BedrockInferenceParametersService` — `converseWithDefaults()` (no `InferenceConfiguration` at all, so the provider's own defaults apply), `converseWithParams()` (explicit `InferenceConfiguration` plus optional `additionalModelRequestFields` as an SDK `Document`), and `anthropicTopK()` building that provider-specific field.
- `InferenceParametersDemoRunner` — runs the same prompt three ways (provider defaults, deterministic low-temperature/low-maxTokens, and a creative high-temperature call carrying an Anthropic-only `top_k` field) and logs each reply, with per-call (not just per-run) failure isolation — one call failing doesn't stop the others from being attempted and logged.

## Requirements

Same IAM shape as `a01p02`/`a01p03`: `bedrock:InvokeModel`/`bedrock:InvokeModelWithResponseStream`, provisioned here as another self-contained `aws_iam_role`/`aws_iam_role_policy`. Model access for `amazon.nova-micro-v1:0` must already be enabled in the Bedrock console (same one-time step as every prior POC).

No new Maven dependency beyond `a01p02`'s `bedrockruntime` — `additionalModelRequestFields` is built with `software.amazon.awssdk.core.document.Document`, part of the SDK core already on the classpath.

## Gotcha: a provider-specific field isn't just ignored by other providers

`additionalModelRequestFields` is documented as a pass-through for fields a given model understands that aren't part of the common `InferenceConfiguration` — the natural assumption is that a model which doesn't recognize a field simply ignores it. Running this POC's third demo call (`top_k` in `additionalModelRequestFields`, intended for Anthropic models) against `amazon.nova-micro-v1:0` instead produced a hard failure:

```
ValidationException: The model returned the following errors: Malformed input request: #: extraneous key [top_k] is not permitted, please reformat your input and try again.
```

Nova validates its request body strictly and rejects unrecognized fields outright, rather than ignoring them. `additionalModelRequestFields` is provider-specific in the strongest sense — it isn't safe to pass the same extra field across model families and assume the ones that don't need it will no-op. The demo runner isolates each of its three calls in its own try/catch specifically so this expected failure (when running against a non-Anthropic model) doesn't prevent the other two calls from being attempted and logged.

## Setup

```sh
export AWS_REGION=us-east-2
aws configure   # or export AWS_ACCESS_KEY_ID / AWS_SECRET_ACCESS_KEY / AWS_SESSION_TOKEN
```

`application.yml` defaults `aws.bedrock.model-id` to `us.amazon.nova-micro-v1:0`. Point `BEDROCK_MODEL_ID` at an Anthropic model on Bedrock to see the `top_k` call actually take effect instead of being rejected.

## Terraform lifecycle

```sh
cd terraform
terraform init
terraform apply

ROLE_ARN=$(terraform output -raw role_arn)
CREDS=$(aws sts assume-role --role-arn "$ROLE_ARN" --role-session-name a01p05-local --query Credentials --output json)
export AWS_ACCESS_KEY_ID=$(echo "$CREDS" | jq -r .AccessKeyId)
export AWS_SECRET_ACCESS_KEY=$(echo "$CREDS" | jq -r .SecretAccessKey)
export AWS_SESSION_TOKEN=$(echo "$CREDS" | jq -r .SessionToken)
export AWS_REGION=$(terraform output -raw aws_region)

# ... run the app/tests against live AWS ...

terraform destroy
```

Self-contained, not shared with `a01p02`/`a01p03`/`a01p04`'s Terraform, even though the IAM shape matches `a01p02`'s exactly — every POC in this repo provisions and tears down its own infrastructure independently.

## Running tests

```sh
mvn test   # no credentials: contextLoads + BedrockInferenceParametersServiceTest run, live tests skip
# assume the role as above, export AWS creds/region
mvn test   # live tests now exercise BedrockInferenceParametersService against real Bedrock
```

`BedrockInferenceParametersServiceTest` covers request construction (confirming `inferenceConfig`/`additionalModelRequestFields` are omitted vs. sent correctly) with a mocked `BedrockRuntimeClient`. `BedrockInferenceParametersServiceLiveTest` asserts a tight `maxTokens` call and a no-config defaults call both succeed against real Bedrock.

## Running the app

```sh
mvn spring-boot:run
```

Prints `[a01p05] ...`-prefixed log lines for each of the three calls (defaults, deterministic, creative+provider-specific field), or a per-call warning if one fails — e.g. the expected `top_k` rejection against a non-Anthropic model, described above.

## `.gitignore`

No POC-local `.gitignore` is needed — the repo-root `.gitignore` already excludes `target/` and friends for every module.

## What's next

`a01p06-multi-model-profile-poc` (Stretch) — Spring profiles switching the active `modelId` between Claude/Nova, `@ConditionalOnProperty`-based model selection, and a common `ChatService` facade decoupled from the concrete foundation model. This closes out Level 1; Level 2 (`a02p01-prompt-template-poc`) starts on prompting and templates.
