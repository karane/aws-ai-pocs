resource "aws_iam_user" "bedrock_invoke_user" {
  name = "a01p01-bedrock-runtime-setup-poc"
}

resource "aws_iam_access_key" "bedrock_invoke_user_key" {
  user = aws_iam_user.bedrock_invoke_user.name
}

resource "aws_iam_user_policy" "bedrock_invoke_policy" {
  name = "a01p01-bedrock-invoke-model"
  user = aws_iam_user.bedrock_invoke_user.name

  policy = jsonencode({
    Version = "2012-10-17"
    Statement = [
      {
        Sid      = "InvokeModel"
        Effect   = "Allow"
        Action   = ["bedrock:InvokeModel"]
        Resource = [
          var.model_arn_pattern,
          var.inference_profile_arn_pattern,
        ]
      }
    ]
  })
}
