data "aws_caller_identity" "current" {}

resource "aws_iam_role" "schema_validation_role" {
  name = "a03p04-schema-validation-retry-poc"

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

resource "aws_iam_role_policy" "schema_validation_policy" {
  name = "a03p04-schema-validation-invoke"
  role = aws_iam_role.schema_validation_role.id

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
