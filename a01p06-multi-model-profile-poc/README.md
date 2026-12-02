# a01p06-multi-model-profile-poc

Level 1 — AWS SDK & Bedrock Fundamentals. **Stretch** POC closing out Level 1: Spring profiles switch the active Bedrock model between two providers (Amazon Nova, Anthropic Claude), `@ConditionalOnProperty` selects the matching provider-specific request customization, and a `ChatService` facade stays completely decoupled from which concrete model is active.

## What's demonstrated

- `BedrockRuntimeConfig`/`BedrockProperties` — same config pattern as every prior POC, now with an extra `aws.bedrock.provider` property alongside `model-id`.
- `application-nova.yml` / `application-claude.yml` — Spring profiles, each pinning `aws.bedrock.provider` and `aws.bedrock.model-id` to one provider; `application.yml`'s defaults (`provider: nova`) keep the app and tests bootable with **no** profile active at all.
- `ModelRequestCustomizer` — a small strategy interface for provider-specific `additionalModelRequestFields`, with two `@ConditionalOnProperty`-gated implementations: `ClaudeModelRequestCustomizer` (`havingValue = "claude"`, sets Anthropic's `top_k`) and `NovaModelRequestCustomizer` (`havingValue = "nova", matchIfMissing = true`, a deliberate no-op). Exactly one is ever active, selected by the `aws.bedrock.provider` property, never both.
- `ChatService` — the facade. Callers call `chat(systemPrompt, userMessage)`; they never see a `modelId`, a provider name, or a `ConverseRequest`. Which model is invoked and which customizer runs are both resolved from Spring config, not from anything the caller passes in.
- `MultiModelProfileDemoRunner` — logs the active provider/model, then one `chat()` call, with the same graceful-skip-on-no-credentials and caught-and-logged-on-failure handling as every prior POC.

## Requirements

IAM: `bedrock:InvokeModel`/`bedrock:InvokeModelWithResponseStream`, scoped to **both** models' ARNs (and their cross-region inference profiles) in a single `aws_iam_role`/`aws_iam_role_policy` — one role covers both profiles, since IAM doesn't need to know which profile a given run picked; the app does that entirely at the Spring Boot layer.

Model access: both `amazon.nova-micro-v1:0` and `anthropic.claude-haiku-4-5-20251001-v1:0` need model access enabled in the Bedrock console. **Claude specifically needs one more thing** found running this POC live: Bedrock also requires a separate "Anthropic use case details" form submitted for the account before any Anthropic model will actually invoke, distinct from the model-access toggle itself — see the Gotcha below.

## Setup

```sh
export AWS_REGION=us-east-2
aws configure   # or export AWS_ACCESS_KEY_ID / AWS_SECRET_ACCESS_KEY / AWS_SESSION_TOKEN
```

No profile active at all still boots correctly (`aws.bedrock.provider` defaults to `nova` in `application.yml`) — this is what keeps `mvn test`'s plain `contextLoads()` green without picking a profile.

## Gotcha: Anthropic models need a use-case form Nova doesn't

Running this POC's `claude` profile live for the first time produced:

```
ResourceNotFoundException: Model use case details have not been submitted for this account.
Fill out the Anthropic use case details form before using the model. If you have already
filled out the form, try again in 15 minutes.
```

This is a *separate* one-time step from the per-model "Enable model access" button every POC's README has mentioned so far — Anthropic specifically requires Bedrock console users to submit a short use-case questionnaire before any Anthropic model (not just one SKU) will actually invoke, even after access shows as granted. Nova has no equivalent requirement. The demo runner's per-run try/catch means this surfaces as one logged warning, not a crash — exactly the "skip gracefully" behavior this repo's conventions ask for when a runtime dependency (here, account setup, not credentials) isn't satisfied yet.

## Terraform lifecycle

```sh
cd terraform
terraform init
terraform apply

ROLE_ARN=$(terraform output -raw role_arn)
CREDS=$(aws sts assume-role --role-arn "$ROLE_ARN" --role-session-name a01p06-local --query Credentials --output json)
export AWS_ACCESS_KEY_ID=$(echo "$CREDS" | jq -r .AccessKeyId)
export AWS_SECRET_ACCESS_KEY=$(echo "$CREDS" | jq -r .SecretAccessKey)
export AWS_SESSION_TOKEN=$(echo "$CREDS" | jq -r .SessionToken)
export AWS_REGION=$(terraform output -raw aws_region)

# ... run the app/tests against live AWS for each profile ...

terraform destroy
```

`variables.tf` exposes a `model_ids` map (`{ nova = "...", claude = "..." }`) consumed conceptually by both profiles — in practice each profile's own YAML pins its default and `BEDROCK_MODEL_ID` can override either at runtime, with `terraform output -json model_ids` as the source of truth for what the IAM policy was actually scoped to. Self-contained, not shared with any other POC's Terraform.

## Running tests

```sh
mvn test   # no credentials: contextLoads + NovaProfileApplicationTests + ClaudeProfileApplicationTests
           # + ChatServiceTest all run; ChatServiceLiveTest skips
# assume the role as above, export AWS creds/region
mvn test   # ChatServiceLiveTest now exercises ChatService (nova profile) against real Bedrock
```

`NovaProfileApplicationTests`/`ClaudeProfileApplicationTests` boot the full context under `@ActiveProfiles("nova")`/`@ActiveProfiles("claude")` and assert the right `ModelRequestCustomizer` bean type won — the actual proof that `@ConditionalOnProperty` wiring picks exactly one implementation per profile. `ChatServiceTest` covers the facade's request construction with a mocked client and a stub customizer, independent of Spring profiles entirely.

## Running the app

```sh
mvn spring-boot:run -Dspring-boot.run.profiles=nova
mvn spring-boot:run -Dspring-boot.run.profiles=claude
```

Both were run live against real AWS: `nova` printed a real reply end-to-end; `claude` logged the use-case-form `ResourceNotFoundException` above, gracefully, not a crash — exactly the per-profile verification this repo's definition of done calls for ("every profile/flag combination the POC introduces," not just one).

## `.gitignore`

No POC-local `.gitignore` is needed — the repo-root `.gitignore` already excludes `target/` and friends for every module.

## What's next

This closes Level 1. Level 2 starts with `a02p01-prompt-template-poc` — externalized prompt templates as classpath resources and a lightweight `{variable}`-style renderer, reusing this repo's shared IAM Terraform pattern rather than provisioning anything new.
