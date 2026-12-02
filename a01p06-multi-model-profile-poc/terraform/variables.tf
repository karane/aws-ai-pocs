variable "aws_region" {
  description = "AWS region the Bedrock Runtime client and IAM role operate in."
  type        = string
  default     = "us-east-2"
}

# Consumed by both the "nova" and "claude" Spring profiles (application-nova.yml /
# application-claude.yml), each reading its own entry via BEDROCK_MODEL_ID at runtime.
variable "model_ids" {
  description = "Model ID per provider profile this POC switches between."
  type        = map(string)
  default = {
    nova   = "us.amazon.nova-micro-v1:0"
    claude = "us.anthropic.claude-haiku-4-5-20251001-v1:0"
  }
}

variable "model_arn_patterns" {
  description = "ARN patterns scoping bedrock:InvokeModel/InvokeModelWithResponseStream to the foundation models used by either profile."
  type        = list(string)
  default = [
    "arn:aws:bedrock:*::foundation-model/amazon.nova-micro-v1:0",
    "arn:aws:bedrock:*::foundation-model/anthropic.claude-haiku-4-5-20251001-v1:0",
  ]
}

variable "inference_profile_arn_patterns" {
  description = "ARN patterns scoping bedrock:InvokeModel/InvokeModelWithResponseStream to the cross-region inference profiles either profile actually invokes (both model families require INFERENCE_PROFILE routing in us-east-2, not on-demand)."
  type        = list(string)
  default = [
    "arn:aws:bedrock:*:*:inference-profile/us.amazon.nova-micro-v1:0",
    "arn:aws:bedrock:*:*:inference-profile/us.anthropic.claude-haiku-4-5-20251001-v1:0",
  ]
}
