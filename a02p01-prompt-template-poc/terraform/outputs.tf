output "role_arn" {
  description = "ARN of the IAM role to assume for local prompt-template testing."
  value       = aws_iam_role.bedrock_prompt_template_role.arn
}

output "aws_region" {
  description = "Region to export as AWS_REGION."
  value       = var.aws_region
}
