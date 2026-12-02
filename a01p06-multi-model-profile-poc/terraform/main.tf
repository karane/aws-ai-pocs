data "aws_caller_identity" "current" {}

# Single IAM role covering both models this POC's "nova" and "claude" Spring profiles can
# select at runtime — one role shared across profiles, since the app itself (not IAM) decides
# which model a given run actually invokes.
resource "aws_iam_role" "bedrock_multi_model_role" {
  name = "a01p06-multi-model-profile-poc"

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

resource "aws_iam_role_policy" "bedrock_multi_model_policy" {
  name = "a01p06-multi-model-invoke"
  role = aws_iam_role.bedrock_multi_model_role.id

  policy = jsonencode({
    Version = "2012-10-17"
    Statement = [
      {
        Sid    = "ConverseInvokeAnyProfile"
        Effect = "Allow"
        Action = [
          "bedrock:InvokeModel",
          "bedrock:InvokeModelWithResponseStream",
        ]
        Resource = concat(var.model_arn_patterns, var.inference_profile_arn_patterns)
      }
    ]
  })
}
