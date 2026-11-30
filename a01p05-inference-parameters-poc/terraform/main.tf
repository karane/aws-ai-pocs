data "aws_caller_identity" "current" {}

# IAM role scoped to bedrock:InvokeModel/InvokeModelWithResponseStream for the Converse API,
# assumable by any principal in this account via `aws sts assume-role` for local testing.
# Same IAM shape as a01p02's module (this POC only varies the request body's
# InferenceConfiguration/additionalModelRequestFields, not the IAM action surface), but
# provisioned independently per this repo's convention of self-contained Terraform per POC.
resource "aws_iam_role" "bedrock_inference_params_role" {
  name = "a01p05-inference-parameters-poc"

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

resource "aws_iam_role_policy" "bedrock_inference_params_policy" {
  name = "a01p05-inference-parameters-invoke"
  role = aws_iam_role.bedrock_inference_params_role.id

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
