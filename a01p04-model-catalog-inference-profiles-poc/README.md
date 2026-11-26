# a01p04-model-catalog-inference-profiles-poc

Level 1 — AWS SDK & Bedrock Fundamentals. Fourth POC in the roadmap: discovering models and cross-region inference profiles programmatically via the Bedrock **control-plane** API (`software.amazon.awssdk:bedrock`, the `BedrockClient`), instead of the trial-and-error `aws bedrock list-foundation-models` CLI calls `a01p01`-`a01p03` relied on by hand to pick a `modelId`. Also demonstrates enabling model-invocation logging to CloudWatch Logs.

## What's demonstrated

- `BedrockControlPlaneConfig` / `BedrockCatalogProperties` — same config pattern as the prior POCs, but wires `BedrockClient` (control plane) instead of `BedrockRuntimeClient`/`BedrockRuntimeAsyncClient` (data plane/inference). These are separate clients backed by separate AWS SDK modules.
- `BedrockModelCatalogService` — `listFoundationModels()` and `FoundationModelSummary.inferenceTypesSupported()` inspection (`ON_DEMAND` vs. `PROVISIONED`), `listInferenceProfiles()`/`getInferenceProfile()` for cross-region inference profiles, and `putModelInvocationLoggingConfiguration()` to turn on CloudWatch invocation logging.
- `BedrockModelCatalogDemoRunner` — logs the foundation-model catalog (filtered by a configurable substring), each inference profile found, and detail on one specific profile if `BEDROCK_INFERENCE_PROFILE_ID` is set; gracefully skips when credentials/region aren't resolvable.

## Requirements

IAM permissions (provisioned here as a self-contained `aws_iam_role` + `aws_iam_role_policy`):
- `bedrock:ListFoundationModels`, `bedrock:GetFoundationModel`
- `bedrock:ListInferenceProfiles`, `bedrock:GetInferenceProfile`
- `bedrock:PutModelInvocationLoggingConfiguration`, `bedrock:GetModelInvocationLoggingConfiguration`
- `iam:PassRole` on the logging-delivery role, required because `PutModelInvocationLoggingConfiguration` has Bedrock assume a role to write to CloudWatch Logs on your behalf

No Bedrock model-access enablement is needed for this POC — unlike `a01p01`-`a01p03`, it never calls `InvokeModel`/`Converse`, only control-plane list/get APIs, which are available without per-model access grants.

**New dependency**: `software.amazon.awssdk:bedrock` — the control-plane module. Not to be confused with `bedrockruntime` (inference) used by every prior POC; both can coexist on the classpath, but this POC only needs the former.

## Setup

```sh
export AWS_REGION=us-east-2
aws configure   # or export AWS_ACCESS_KEY_ID / AWS_SECRET_ACCESS_KEY / AWS_SESSION_TOKEN
```

`application.yml` defaults `aws.bedrock.model-id-filter` to `nova` (so the printed catalog stays short) and `aws.bedrock.inference-profile-id` to `us.amazon.nova-micro-v1:0`. Set `BEDROCK_LOGGING_LOG_GROUP_NAME`/`BEDROCK_LOGGING_ROLE_ARN` (from `terraform output`) only if you want to exercise `enableCloudWatchInvocationLogging` — the demo runner itself doesn't call it by default, since it's an account-wide setting change; `BedrockModelCatalogServiceLiveTest` and manual exploration are the intended ways to exercise it.

## Terraform lifecycle

```sh
cd terraform
terraform init
terraform apply

ROLE_ARN=$(terraform output -raw role_arn)
CREDS=$(aws sts assume-role --role-arn "$ROLE_ARN" --role-session-name a01p04-local --query Credentials --output json)
export AWS_ACCESS_KEY_ID=$(echo "$CREDS" | jq -r .AccessKeyId)
export AWS_SECRET_ACCESS_KEY=$(echo "$CREDS" | jq -r .SecretAccessKey)
export AWS_SESSION_TOKEN=$(echo "$CREDS" | jq -r .SessionToken)
export AWS_REGION=$(terraform output -raw aws_region)
export BEDROCK_INFERENCE_PROFILE_ID=$(terraform output -raw inference_profile_id)
export BEDROCK_LOGGING_LOG_GROUP_NAME=$(terraform output -raw logging_log_group_name)
export BEDROCK_LOGGING_ROLE_ARN=$(terraform output -raw logging_role_arn)

# ... run the app/tests against live AWS ...

terraform destroy
```

This module provisions, in addition to the IAM role/policy:
- `aws_bedrock_inference_profile` — an application inference profile created from the `us.amazon.nova-micro-v1:0` system-defined profile (its `model_source.copy_from` must point at that profile's ARN, not the bare foundation-model ARN — see BLOG.md), so `listInferenceProfiles()`/`getInferenceProfile()` have a non-`SYSTEM_DEFINED` profile to inspect beyond whatever the account already has by default.
- `aws_cloudwatch_log_group` plus an `aws_iam_role`/`aws_iam_role_policy` Bedrock itself assumes — the invocation-logging destination and delivery role.

It is self-contained, not shared with `a01p01`-`a01p03`'s Terraform — every POC in this repo provisions and tears down its own infrastructure independently.

**Verified end-to-end against a live AWS account** (`terraform apply` → assumed the provisioned role → `mvn test`/`mvn spring-boot:run` against real Bedrock → `aws bedrock put-model-invocation-logging-configuration` with the provisioned log group/role → `terraform destroy`), not just `terraform validate`/unit tests. Two apply-time-only issues were found and fixed this way (see BLOG.md): `description`'s validation regex rejects commas, and `model_source.copy_from` must reference the system-defined inference profile ARN, not the bare foundation-model ARN, for a model that requires `INFERENCE_PROFILE` routing. Note: disabling account-level invocation logging afterward requires `bedrock:DeleteModelInvocationLoggingConfiguration`, which this POC's own scoped role intentionally doesn't grant (only `Put`/`Get`) — use a broader-privileged identity for that cleanup step if you exercise this path yourself.

## Running tests

```sh
mvn test   # no credentials: contextLoads + BedrockModelCatalogServiceTest run, live tests skip
# assume the role as above, export AWS creds/region
mvn test   # live tests now exercise BedrockModelCatalogService against real Bedrock
```

`BedrockModelCatalogServiceTest` covers request/response mapping and argument capture with a mocked `BedrockClient` (no live calls needed). `BedrockModelCatalogServiceLiveTest` asserts the account actually has foundation models and that `listInferenceProfiles()` is callable.

## Running the app

```sh
mvn spring-boot:run
```

Prints `[a01p04] ...`-prefixed log lines: the foundation-model count/filter match, each matching model's on-demand/provisioned-throughput/streaming support, every inference profile found, and detail for `BEDROCK_INFERENCE_PROFILE_ID` if set.

## `.gitignore`

No POC-local `.gitignore` is needed — the repo-root `.gitignore` already excludes `target/` and friends for every module.

## What's next

`a01p05-inference-parameters-poc` — `InferenceConfiguration` (temperature/topP/maxTokens/stopSequences) and provider-specific `additionalModelRequestFields`, now that a model/profile can be picked programmatically instead of hardcoded.
