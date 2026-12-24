variable "aws_region" {
  description = "AWS region for the DevOps resources"
  type        = string
  default     = "ap-south-2"
}
variable "my_ip" {
    description = "Your public IP address with /32"
    type        = string
}
variable "ami_id" {
    description = "AMI ID for the EC2 instance"
    type        = string
}

variable "instance_type" {
  description = "EC2 instance type"
  type        = string
  
}

variable "instance_name" {
  description = "EC2 instance name"
  type        = string
  default     = "devops-project-2"
}

variable "key_name" {
  description = "Existing AWS EC2 key pair name"
  type        = string
}


variable "volume_size" {
  description = "Root EBS volume size"
  type        = number
  default     = 100
}