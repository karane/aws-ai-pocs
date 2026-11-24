data "aws_caller_identity" "current" {}

resource "aws_iam_role" "bedrock_streaming_converse_role" {
  name = "a01p03-bedrock-streaming-converse-poc"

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

resource "aws_iam_role_policy" "bedrock_streaming_converse_policy" {
  name = "a01p03-bedrock-streaming-converse-invoke"
  role = aws_iam_role.bedrock_streaming_converse_role.id

  policy = jsonencode({
    Version = "2012-10-17"
    Statement = [
      {
        Sid    = "ConverseStreamInvoke"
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
