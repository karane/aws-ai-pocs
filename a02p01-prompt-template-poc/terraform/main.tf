data "aws_caller_identity" "current" {}

# IAM role scoped to bedrock:InvokeModel/InvokeModelWithResponseStream for the Converse API —
# the same shape as a01p02's module (this POC only varies what text goes into the Converse
# request's user message; the Bedrock IAM action surface is identical), provisioned
# independently per this repo's convention of self-contained Terraform per POC rather than a
# literal cross-module file reference.
resource "aws_iam_role" "bedrock_prompt_template_role" {
  name = "a02p01-prompt-template-poc"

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

resource "aws_iam_role_policy" "bedrock_prompt_template_policy" {
  name = "a02p01-prompt-template-invoke"
  role = aws_iam_role.bedrock_prompt_template_role.id

  policy = jsonencode({
    Version = "2012-10-17"
    Statement = [
      {
        Sid    = "ConverseInvoke"
        Effect = "Allow"
        Action = [
          "bedrock:InvokeModel",
          "bedrock:InvokeModelWithResponseStream",
        ]
        Resource = [
          var.model_arn_pattern,
          var.inference_profile_arn_pattern,
        ]
      }
    ]
  })
}
