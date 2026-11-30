variable "aws_region" {
  description = "AWS region the Bedrock Runtime client and IAM role operate in."
  type        = string
  default     = "us-east-2"
}

variable "model_arn_pattern" {
  description = "ARN pattern scoping bedrock:InvokeModel/InvokeModelWithResponseStream to allowed foundation models in this account/region."
  type        = string
  default     = "arn:aws:bedrock:*::foundation-model/amazon.nova-micro-v1:0"
}

variable "inference_profile_arn_pattern" {
  description = "ARN pattern scoping bedrock:InvokeModel/InvokeModelWithResponseStream to the cross-region inference profile the app actually invokes. Required in regions (e.g. us-east-2) where the model only supports INFERENCE_PROFILE inference type, not on-demand."
  type        = string
  default     = "arn:aws:bedrock:*:*:inference-profile/us.amazon.nova-micro-v1:0"
}
