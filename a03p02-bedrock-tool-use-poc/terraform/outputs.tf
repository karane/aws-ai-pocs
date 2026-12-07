output "role_arn" {
  description = "ARN of the IAM role to assume for local tool-use testing."
  value       = aws_iam_role.tool_use_role.arn
}

output "aws_region" {
  description = "Region to export as AWS_REGION."
  value       = var.aws_region
}
