data "aws_caller_identity" "current" {}

# IAM role scoped to the Bedrock control-plane read calls this POC exercises
# (ListFoundationModels/GetFoundationModel/ListInferenceProfiles/GetInferenceProfile),
# plus PutModelInvocationLoggingConfiguration, assumable by any principal in this
# account via `aws sts assume-role` for local testing.
resource "aws_iam_role" "bedrock_catalog_role" {
  name = "a01p04-model-catalog-inference-profiles-poc"

  assume_role_policy = jsonencode({
    Version = "2012-10-17"
    Statement = [
      {
        Sid       = "AllowAccountPrincipalsToAssume"
        Effect    = "Allow"
        Principal = { AWS = "arn:aws:iam::${data.aws_caller_identity.current.account_id}:root" }
        Action    = "sts:AssumeRole"
      }
    ]
  })
}

resource "aws_iam_role_policy" "bedrock_catalog_policy" {
  name = "a01p04-model-catalog-inference-profiles-read"
  role = aws_iam_role.bedrock_catalog_role.id

  policy = jsonencode({
    Version = "2012-10-17"
    Statement = [
      {
        Sid    = "FoundationModelCatalogRead"
        Effect = "Allow"
        Action = [
          "bedrock:ListFoundationModels",
          "bedrock:GetFoundationModel",
          "bedrock:ListInferenceProfiles",
          "bedrock:GetInferenceProfile",
        ]
        # These are account/region-wide read/list APIs; Bedrock does not support
        # resource-level scoping for them, so "*" is required here.
        Resource = "*"
      },
      {
        Sid    = "InvocationLoggingConfig"
        Effect = "Allow"
        Action = [
          "bedrock:PutModelInvocationLoggingConfiguration",
          "bedrock:GetModelInvocationLoggingConfiguration",
        ]
        Resource = "*"
      },
      {
        Sid      = "PassLoggingRole"
        Effect   = "Allow"
        Action   = "iam:PassRole"
        Resource = aws_iam_role.bedrock_invocation_logging_role.arn
      }
    ]
  })
}

# CloudWatch Logs destination for Bedrock model-invocation logging
# (PutModelInvocationLoggingConfiguration), set up programmatically from the app
# rather than via the Bedrock console's "Model invocation logging" settings page.
resource "aws_cloudwatch_log_group" "bedrock_invocation_logs" {
  name              = "/aws/bedrock/a01p04-model-catalog-inference-profiles-poc"
  retention_in_days = var.log_retention_days
}

# Role Bedrock itself assumes to deliver invocation logs into the log group above.
resource "aws_iam_role" "bedrock_invocation_logging_role" {
  name = "a01p04-bedrock-invocation-logging"

  assume_role_policy = jsonencode({
    Version = "2012-10-17"
    Statement = [
      {
        Sid       = "AllowBedrockToAssume"
        Effect    = "Allow"
        Principal = { Service = "bedrock.amazonaws.com" }
        Action    = "sts:AssumeRole"
        Condition = {
          StringEquals = { "aws:SourceAccount" = data.aws_caller_identity.current.account_id }
        }
      }
    ]
  })
}

resource "aws_iam_role_policy" "bedrock_invocation_logging_policy" {
  name = "a01p04-bedrock-invocation-logging-delivery"
  role = aws_iam_role.bedrock_invocation_logging_role.id

  policy = jsonencode({
    Version = "2012-10-17"
    Statement = [
      {
        Sid    = "WriteInvocationLogs"
        Effect = "Allow"
        Action = [
          "logs:CreateLogStream",
          "logs:PutLogEvents",
        ]
        Resource = "${aws_cloudwatch_log_group.bedrock_invocation_logs.arn}:*"
      }
    ]
  })
}

# Cross-region inference profile the app inspects via GetInferenceProfile/ListInferenceProfiles.
resource "aws_bedrock_inference_profile" "nova_micro_profile" {
  name        = "a01p04-nova-micro-profile"
  description = "Application inference profile over amazon.nova-micro-v1:0 created for a01p04"

  model_source {
    copy_from = "arn:aws:bedrock:${var.aws_region}:${data.aws_caller_identity.current.account_id}:inference-profile/${var.source_inference_profile_id}"
  }
}
