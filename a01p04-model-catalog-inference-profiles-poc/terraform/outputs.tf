output "role_arn" {
  description = "ARN of the IAM role to assume for local model-catalog read calls."
  value       = aws_iam_role.bedrock_catalog_role.arn
}

output "aws_region" {
  description = "Region to export as AWS_REGION."
  value       = var.aws_region
}

output "inference_profile_id" {
  description = "ID of the application inference profile created by this module; export as BEDROCK_INFERENCE_PROFILE_ID."
  value       = aws_bedrock_inference_profile.nova_micro_profile.id
}

output "inference_profile_arn" {
  description = "ARN of the application inference profile created by this module."
  value       = aws_bedrock_inference_profile.nova_micro_profile.arn
}

output "logging_log_group_name" {
  description = "CloudWatch Logs log group name; export as BEDROCK_LOGGING_LOG_GROUP_NAME to enable invocation logging from the app."
  value       = aws_cloudwatch_log_group.bedrock_invocation_logs.name
}

output "logging_role_arn" {
  description = "Role Bedrock assumes to deliver invocation logs; export as BEDROCK_LOGGING_ROLE_ARN."
  value       = aws_iam_role.bedrock_invocation_logging_role.arn
}
