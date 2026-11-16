# a01p01-bedrock-runtime-setup-poc

Level 1 — AWS SDK & Bedrock Fundamentals. First POC in the roadmap: wiring up `BedrockRuntimeClient` and calling the raw `InvokeModel` API with manual JSON marshalling.

## What's demonstrated

- `BedrockRuntimeConfig` — builds a `BedrockRuntimeClient` bean via `.builder().region().credentialsProvider()`, region/provider kept configurable instead of hardcoded.
- `BedrockProperties` — `@ConfigurationProperties` binding `aws.region` and `aws.bedrock.model-id` from `application.yml`.
- `NovaInvokeRequest` / `NovaInvokeResponse` — Jackson-mapped records for the Amazon Nova `messages-v1` request/response body shape used by `InvokeModelRequest`/`InvokeModelResponse`.
- `BedrockInvokeModelService` — marshals the request record to JSON, calls `bedrockRuntimeClient.invokeModel(...)`, unmarshals the response body.
- `BedrockRuntimeSetupDemoRunner` — `CommandLineRunner` that checks `DefaultCredentialsProvider` can resolve credentials before calling, skips gracefully if not, and catches/logs any `InvokeModel` failure without crashing the app.

## Requirements

**IAM permissions** — the calling identity needs `bedrock:InvokeModel` scoped to the model(s)/inference profile(s) invoked. Provisioned by `terraform/` (see below).

**Bedrock model access** — before this POC can call a model, enable model access for it in the Bedrock console (Model access page), per region. This is a one-time manual step Terraform cannot perform.

**Why Amazon Nova Micro, not Claude**: this POC defaults to Amazon's own cheapest text model, specifically to avoid two Anthropic-on-Bedrock-only gotchas hit while building this POC:
- Some newer Anthropic models reject direct on-demand `InvokeModel` calls with `ValidationException: ... isn't supported. Retry with the ID or ARN of an inference profile ...` and require a cross-region inference profile ID (`us.anthropic.<model-id>`) instead of the bare model ID.
- Even with model access enabled and the inference-profile ARN correctly granted, a brand-new account can still get `ResourceNotFoundException: Model use case details have not been submitted for this account` — a separate Anthropic-specific "use case details" form in the Bedrock console, independent of the model-access toggle, that can take up to ~15 minutes to propagate after submitting.

Amazon Nova models hit neither issue — no separate use-case form. **Note on region/inference type**: whether a model needs an inference profile ID or a bare model ID depends on the region. In `us-east-2`, `amazon.nova-micro-v1:0` only supports `INFERENCE_PROFILE` inference type (confirmed via `aws bedrock list-foundation-models`), so this POC invokes it as `us.amazon.nova-micro-v1:0` (the cross-region inference profile ID). In `us-east-1`, the same model can be invoked on-demand with the bare model ID instead. Always check `aws bedrock list-foundation-models --region <region> --query "modelSummaries[?modelId=='<model-id>'].inferenceTypesSupported"` before assuming which form works.

The request/response body shape (`NovaInvokeRequest`/`NovaInvokeResponse`) is Nova-specific (`schemaVersion: "messages-v1"`, `inferenceConfig.maxTokens`, `output.message.content[].text`) — a different provider would need its own DTOs, which is exactly the problem the `Converse` API (next POC) solves.

## Setup

```sh
export AWS_REGION=us-east-2
aws configure   # or export AWS_ACCESS_KEY_ID / AWS_SECRET_ACCESS_KEY / AWS_SESSION_TOKEN
```

`application.yml` defaults `aws.bedrock.model-id` to `us.amazon.nova-micro-v1:0` (the cross-region inference profile — required in `us-east-2`). Override with `BEDROCK_MODEL_ID` if you want a different model/inference profile/region (note: switching providers requires swapping `NovaInvokeRequest`/`NovaInvokeResponse` for provider-shaped DTOs, and the IAM policy's `model_arn_pattern`/`inference_profile_arn_pattern` in `terraform/variables.tf`).

## Terraform lifecycle

```sh
cd terraform
terraform init
terraform apply
terraform output -raw aws_access_key_id
terraform output -raw aws_secret_access_key   # sensitive
export AWS_ACCESS_KEY_ID=$(terraform output -raw aws_access_key_id)
export AWS_SECRET_ACCESS_KEY=$(terraform output -raw aws_secret_access_key)
export AWS_REGION=$(terraform output -raw aws_region)
# ... run the app/tests against live AWS ...
terraform destroy
```

Provisions an `aws_iam_user` scoped to `bedrock:InvokeModel` (via `aws_iam_user_policy`) plus an `aws_iam_access_key`, since this POC is exercised locally via the default credentials provider chain rather than an assumed role.

## Running tests

```sh
mvn test                 # no credentials: contextLoads + mapping tests run, live test skips
export AWS_ACCESS_KEY_ID=... AWS_SECRET_ACCESS_KEY=... AWS_REGION=...
mvn test                 # live test now exercises BedrockInvokeModelService against real Bedrock
```

## Running the app

```sh
mvn spring-boot:run
```

Prints `[a01p01] ...`-prefixed log lines: credential resolution status, the model invoked, and either the model's reply text or a caught/logged failure (e.g. missing model access).

