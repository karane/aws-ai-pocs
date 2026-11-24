# a01p03-bedrock-streaming-converse-poc

Level 1 — AWS SDK & Bedrock Fundamentals. Third POC in the roadmap: `ConverseStream`, which streams the model's reply as it's generated instead of blocking for the full response like `a01p02`'s `Converse`. The async, callback-based `ConverseStreamResponseHandler` is bridged into a reactive `Flux<String>`.

## What's demonstrated

- `BedrockRuntimeConfig` / `BedrockProperties` — same config pattern as `a01p01`/`a01p02`, but wires a `BedrockRuntimeAsyncClient` (Netty-backed) instead of the sync client.
- `BedrockStreamingConverseService` — builds a `ConverseStreamRequest`, registers a `ConverseStreamResponseHandler` with `onContentBlockDelta`/`onComplete`/`onError` callbacks via its `Visitor`/builder API, and bridges those callbacks into a `Flux<String>` using `Sinks.Many`.
- `BedrockStreamingConverseDemoRunner` — subscribes to the `Flux`, logging each chunk as it arrives plus the fully reassembled reply, with graceful handling of missing credentials or call failures.

## Requirements

Same as `a01p02`: `bedrock:InvokeModel`/`bedrock:InvokeModelWithResponseStream` IAM permissions (provisioned here as another self-contained `aws_iam_role` + `aws_iam_role_policy`), model access enabled in the Bedrock console, and the same region/inference-type gotcha (`us.amazon.nova-micro-v1:0` in `us-east-2`).

**New dependency**: `software.amazon.awssdk:netty-nio-client` — the async Bedrock client needs an explicit async HTTP client on the classpath; without it, `BedrockRuntimeAsyncClient.builder().build()` fails at startup with a missing-HTTP-client error. `io.projectreactor:reactor-core`/`reactor-test` are added for the `Flux` wrapping and `StepVerifier`-based tests.

## Bridging callbacks into a `Flux`: why `onComplete`, not `onMessageStop`

Completion is wired to the `ConverseStreamResponseHandler.Builder.onComplete(Runnable)` callback (fired when the SDK has fully finished processing the event stream), not to the `Visitor`'s `onMessageStop` callback. `MessageStopEvent` signals the model finished generating text, but a `ConverseStreamMetadataEvent` (token usage, etc.) can still follow it before the stream truly ends — completing the `Flux` on `onMessageStop` would be premature and is a bug this POC's test suite caught early (see BLOG.md).

## Setup

```sh
export AWS_REGION=us-east-2
aws configure   # or export AWS_ACCESS_KEY_ID / AWS_SECRET_ACCESS_KEY / AWS_SESSION_TOKEN
```

`application.yml` defaults `aws.bedrock.model-id` to `us.amazon.nova-micro-v1:0`.

## Terraform lifecycle

```sh
cd terraform
terraform init
terraform apply

ROLE_ARN=$(terraform output -raw role_arn)
CREDS=$(aws sts assume-role --role-arn "$ROLE_ARN" --role-session-name a01p03-local --query Credentials --output json)
export AWS_ACCESS_KEY_ID=$(echo "$CREDS" | jq -r .AccessKeyId)
export AWS_SECRET_ACCESS_KEY=$(echo "$CREDS" | jq -r .SecretAccessKey)
export AWS_SESSION_TOKEN=$(echo "$CREDS" | jq -r .SessionToken)
export AWS_REGION=$(terraform output -raw aws_region)

# ... run the app/tests against live AWS ...

terraform destroy
```

This POC's `terraform/` is self-contained (its own `aws_iam_role`/`aws_iam_role_policy`), not shared with `a01p02` — every POC in this repo provisions and tears down its own infrastructure independently, even when the IAM shape is identical.

## Running tests

```sh
mvn test   # no credentials: contextLoads + BedrockStreamingConverseServiceTest run, live tests skip
# assume the role as above, export AWS creds/region
mvn test   # live tests now exercise BedrockStreamingConverseService against real Bedrock
```

`BedrockStreamingConverseServiceTest` covers request construction and the completion/error signal wiring with a mocked `BedrockRuntimeAsyncClient` — see BLOG.md for why it can't simulate real `ContentBlockDeltaEvent` dispatch directly. Actual chunk-by-chunk delta handling is verified live by `BedrockStreamingConverseServiceLiveTest`.

## Running the app

```sh
mvn spring-boot:run
```

Prints `[a01p03] ...`-prefixed log lines per chunk as it streams in, then the fully reassembled reply — or a caught/logged failure.
