output "role_arn" {
  description = "ARN of the IAM role to assume for local testing, covering both profiles."
  value       = aws_iam_role.bedrock_multi_model_role.arn
}

output "aws_region" {
  description = "Region to export as AWS_REGION."
  value       = var.aws_region
}

output "model_ids" {
  description = "Model ID per provider profile; export the relevant entry as BEDROCK_MODEL_ID alongside the matching spring.profiles.active value."
  value       = var.model_ids
}
