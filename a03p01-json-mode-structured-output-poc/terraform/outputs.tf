output "role_arn" {
  description = "ARN of the IAM role to assume for local structured-output testing."
  value       = aws_iam_role.json_mode_role.arn
}

output "aws_region" {
  description = "Region to export as AWS_REGION."
  value       = var.aws_region
}
