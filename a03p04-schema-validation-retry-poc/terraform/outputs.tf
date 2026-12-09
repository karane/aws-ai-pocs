output "role_arn" {
  description = "ARN of the IAM role to assume for local schema-validation testing."
  value       = aws_iam_role.schema_validation_role.arn
}

output "aws_region" {
  description = "Region to export as AWS_REGION."
  value       = var.aws_region
}
