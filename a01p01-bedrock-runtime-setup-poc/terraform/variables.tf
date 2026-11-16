variable "aws_region" {
  description = "AWS region the Bedrock Runtime client and IAM user operate in."
  type        = string
  default     = "us-east-2"
}

variable "model_arn_pattern" {
  description = "ARN pattern scoping bedrock:InvokeModel to allowed foundation models in this account/region."
  type        = string
  default     = "arn:aws:bedrock:*::foundation-model/amazon.nova-micro-v1:0"
}

variable "inference_profile_arn_pattern" {
  description = "ARN pattern scoping bedrock:InvokeModel to the cross-region inference profile the app actually invokes. In us-east-2, amazon.nova-micro-v1:0 only supports INFERENCE_PROFILE inference type (no on-demand), so this grant is required, not optional."
  type        = string
  default     = "arn:aws:bedrock:*:*:inference-profile/us.amazon.nova-micro-v1:0"
}
