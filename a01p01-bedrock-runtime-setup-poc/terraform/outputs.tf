output "iam_user_name" {
  description = "IAM user created for local Bedrock InvokeModel access."
  value       = aws_iam_user.bedrock_invoke_user.name
}

output "aws_access_key_id" {
  description = "Access key ID for AWS_ACCESS_KEY_ID."
  value       = aws_iam_access_key.bedrock_invoke_user_key.id
}

output "aws_secret_access_key" {
  description = "Secret access key for AWS_SECRET_ACCESS_KEY."
  value       = aws_iam_access_key.bedrock_invoke_user_key.secret
  sensitive   = true
}

output "aws_region" {
  description = "Region to export as AWS_REGION."
  value       = var.aws_region
}
