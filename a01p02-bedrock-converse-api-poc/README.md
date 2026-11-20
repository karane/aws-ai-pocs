# a01p02-bedrock-converse-api-poc

Level 1 — AWS SDK & Bedrock Fundamentals. Second POC in the roadmap: the unified `Converse` API, which replaces `a01p01`'s hand-rolled, provider-specific JSON body with one request/response shape that works across Anthropic, Amazon Nova, Meta, and Mistral models on Bedrock.

## What's demonstrated

- `BedrockRuntimeConfig` / `BedrockProperties` — same client wiring as `a01p01` (region/credentials-provider configurable, `aws.bedrock.model-id` bound from config).
- `BedrockConverseService` — builds a `ConverseRequest` via `.builder().modelId().messages().system()`, using SDK `Message`/`ContentBlock`/`SystemContentBlock` builders instead of manual JSON; extracts reply text and token `Usage` from `ConverseResponse`.
- `BedrockConverseApiDemoRunner` — `CommandLineRunner` that checks credentials resolve before calling, logs the reply and its `Usage` (input/output/total tokens), and catches/logs any `Converse` failure without crashing the app.

## Requirements

**IAM permissions** — the calling identity needs `bedrock:InvokeModel` and `bedrock:InvokeModelWithResponseStream` scoped to the model(s)/inference profile(s) invoked (the roadmap calls these out together even though this POC only uses the non-streaming call — `InvokeModelWithResponseStream` is what `Converse` uses under the hood for the next POC, `a01p03`'s `ConverseStream`). Provisioned by `terraform/` as an **IAM role** this time, not an IAM user — see below.

**Bedrock model access** — enable model access for the model(s) you invoke in the Bedrock console (Model access page), per region. One-time manual step, not scriptable via Terraform.

**Same model/region gotcha as `a01p01`**: this POC defaults to `us.amazon.nova-micro-v1:0` (the cross-region inference profile) because in `us-east-2`, `amazon.nova-micro-v1:0` only supports `INFERENCE_PROFILE` inference type, not on-demand. Check `aws bedrock list-foundation-models --region <region> --query "modelSummaries[?modelId=='<model-id>'].inferenceTypesSupported"` before switching models/regions.

## Why an IAM role this time, not an IAM user

`a01p01` provisioned an IAM user with long-lived access keys, since it only needed to demonstrate the simplest possible credentials setup. This POC demonstrates the next step up: an **assumable IAM role** with short-lived STS credentials, which is the pattern every POC from here on reuses once compute (Lambda, ECS, SageMaker) starts assuming roles on your behalf instead of a human running `aws configure`.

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
CREDS=$(aws sts assume-role --role-arn "$ROLE_ARN" --role-session-name a01p02-local --query Credentials --output json)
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
mvn test                 # no credentials: contextLoads + BedrockConverseServiceTest (mocked) run, live test skips
# assume the role as above, export AWS_ACCESS_KEY_ID/AWS_SECRET_ACCESS_KEY/AWS_SESSION_TOKEN/AWS_REGION
mvn test                 # live test now exercises BedrockConverseService against real Bedrock
```

`BedrockConverseServiceTest` mocks `BedrockRuntimeClient` with Mockito to assert the `ConverseRequest` is built correctly (model ID, system block, user message) without any live call or credentials.

## Running the app

```sh
mvn spring-boot:run
```

Prints `[a01p02] ...`-prefixed log lines: credential resolution status, the model invoked, the reply text, and token usage — or a caught/logged failure.

