output "ec2_instance_id" {
  description = "EC2 Instance ID"
  value       = aws_instance.devops_server.id
}

output "ec2_public_ip" {
  description = "EC2 Public IP"
  value       = aws_instance.devops_server.public_ip
}

# Get Jenkins initial login password
locals {
  ip   = "ip=$(curl -s ifconfig.me)"
  pass = "pass=$(sudo cat /var/lib/jenkins/secrets/initialAdminPassword)"
}