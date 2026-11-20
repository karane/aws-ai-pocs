data "aws_caller_identity" "current" {}

resource "aws_iam_role" "bedrock_converse_role" {
  name = "a01p02-bedrock-converse-api-poc"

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

resource "aws_iam_role_policy" "bedrock_converse_policy" {
  name = "a01p02-bedrock-converse-invoke"
  role = aws_iam_role.bedrock_converse_role.id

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
