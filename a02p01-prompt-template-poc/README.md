# a02p01-prompt-template-poc

Level 2 — Prompting & Templates. First **Core** POC in this level: externalized prompt templates as classpath resources, a lightweight `PromptTemplate` renderer using Apache Commons Text's `StringSubstitutor` with `{variable}` placeholders, and a `PromptTemplateRegistry` that loads named templates by key and renders them before sending the result to Bedrock's Converse API.

## What's demonstrated

- `BedrockRuntimeConfig`/`BedrockProperties` — same config pattern as every prior POC, wiring the sync `BedrockRuntimeClient` with region/credentials-provider configurable, not hardcoded.
- `PromptTemplate` — holds a template's raw text and renders it with `StringSubstitutor` configured for `{variable}` (not the library's default `${variable}`) delimiters; unknown/missing variables are left as the literal placeholder instead of throwing.
- `PromptTemplateRegistry` — on construction, scans `classpath:prompts/*.txt` and registers each file under a key equal to its filename without the `.txt` extension (e.g. `prompts/summarize.txt` → key `"summarize"`); exposes `get(key)`, `render(key, variables)`, and `keys()`, and throws `NoSuchPromptTemplateException` for an unknown key.
- `PromptTemplateService` — renders a named template via the registry and sends the rendered text as a single Converse API user message, reusing the same `ConverseRequest`/`Message`/`ContentBlock` pattern as `a01p02`.
- `PromptTemplateDemoRunner` — renders and sends both shipped templates (`summarize`, `translate`) with real variables, logging each reply with per-call failure isolation.
- Two example templates under `src/main/resources/prompts/`: `summarize.txt` (`{sentence_count}`, `{tone}`, `{text}`) and `translate.txt` (`{source_language}`, `{target_language}`, `{text}`).

## Requirements

Same IAM shape as `a01p02`: `bedrock:InvokeModel`/`bedrock:InvokeModelWithResponseStream`, provisioned here as another self-contained `aws_iam_role`/`aws_iam_role_policy` (not a literal Terraform module reference to `a01p02` — this repo provisions and tears down each POC's infra independently, matching the pattern `a01p05` already established). Model access for `amazon.nova-micro-v1:0` must already be enabled in the Bedrock console.

New Maven dependency: `org.apache.commons:commons-text` for `StringSubstitutor` (per the roadmap entry's stated preference for it over a hand-rolled implementation).

## Setup

```sh
export AWS_REGION=us-east-2
aws configure   # or export AWS_ACCESS_KEY_ID / AWS_SECRET_ACCESS_KEY / AWS_SESSION_TOKEN
```

`application.yml` defaults `aws.bedrock.model-id` to `us.amazon.nova-micro-v1:0`; override with `BEDROCK_MODEL_ID`.

## Terraform lifecycle

```sh
cd terraform
terraform init
terraform apply

ROLE_ARN=$(terraform output -raw role_arn)
CREDS=$(aws sts assume-role --role-arn "$ROLE_ARN" --role-session-name a02p01-local --query Credentials --output json)
export AWS_ACCESS_KEY_ID=$(echo "$CREDS" | jq -r .AccessKeyId)
export AWS_SECRET_ACCESS_KEY=$(echo "$CREDS" | jq -r .SecretAccessKey)
export AWS_SESSION_TOKEN=$(echo "$CREDS" | jq -r .SessionToken)
export AWS_REGION=$(terraform output -raw aws_region)

# ... run the app/tests against live AWS ...

terraform destroy
```

Self-contained, not shared with any other POC's Terraform state, even though the IAM shape matches `a01p02`'s exactly.

## Running tests

```sh
mvn test   # no credentials: contextLoads + PromptTemplateTest + PromptTemplateRegistryTest + PromptTemplateServiceTest run; live tests skip
# assume the role as above, export AWS creds/region
mvn test   # PromptTemplateServiceLiveTest now exercises both templates against real Bedrock
```

- `PromptTemplateTest` — un-gated, covers placeholder substitution and missing-variable behavior, no AWS involved.
- `PromptTemplateRegistryTest` — un-gated, covers loading both shipped templates by key, rendering, and the unknown-key exception.
- `PromptTemplateServiceTest` — un-gated, covers request construction with a mocked `BedrockRuntimeClient`.
- `PromptTemplateServiceLiveTest` — gated with `@EnabledIfEnvironmentVariable(named = "AWS_ACCESS_KEY_ID", matches = ".+")`, exercises `summarize` and `translate` end to end through the registry and service against real Bedrock.

## Running the app

```sh
mvn spring-boot:run
```

Prints `[a02p01] ...`-prefixed log lines for both template demos, or skips gracefully with a single info-level log line if no AWS credentials are resolvable.

## Gotcha: `StringSubstitutor`'s default placeholder syntax is `${variable}`, not `{variable}`

Apache Commons Text's `StringSubstitutor` defaults to Ant/shell-style `${variable}` delimiters. The roadmap and this POC's templates use bare `{variable}` (no `$`), matching conventional prompt-template notation. Passing the raw default-constructed `StringSubstitutor` over `{variable}` text does nothing — no substitution, no error, templates come back unchanged. The fix is constructing it with explicit delimiters: `new StringSubstitutor(variables, "{", "}")`.

## `.gitignore`

No POC-local `.gitignore` is needed — the repo-root `.gitignore` already excludes `target/` and friends for every module.

## What's next

`a02p02-system-prompt-persona-poc` — `ConverseRequest.system(SystemContentBlock)`, persona/role-consistency testing, and Claude-vs-Nova system-prompt handling differences on Bedrock.
