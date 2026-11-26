variable "aws_region" {
  description = "AWS region the Bedrock control-plane client and IAM role operate in."
  type        = string
  default     = "us-east-2"
}

variable "model_arn_pattern" {
  description = "ARN pattern scoping bedrock:ListFoundationModels/GetFoundationModel and related read calls to allowed foundation models in this account/region."
  type        = string
  default     = "arn:aws:bedrock:*::foundation-model/amazon.nova-micro-v1:0"
}

variable "source_inference_profile_id" {
  description = "System-defined cross-region inference profile ID this POC's application profile copies from. amazon.nova-micro-v1:0 only supports INFERENCE_PROFILE invocation (not on-demand) in us-east-2, so an application profile must be created from this system-defined profile, not the bare foundation-model ARN."
  type        = string
  default     = "us.amazon.nova-micro-v1:0"
}

variable "log_retention_days" {
  description = "Retention period for the CloudWatch Logs log group used as the Bedrock invocation-logging destination."
  type        = number
  default     = 14
}
