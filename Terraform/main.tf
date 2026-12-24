
provider "aws" {
  region = var.aws_region
}

resource "aws_security_group" "devops_sg" {

  name        = "devops-project-2-sg"
  description = "Security group for DevOps CI server"


  # SSH Access

  ingress {
    description = "SSH Access"
    from_port   = 22
    to_port     = 22
    protocol    = "tcp"
    cidr_blocks = [var.my_ip]
  }

  # Jenkins Access

  ingress {
    description = "Jenkins Dashboard"
    from_port   = 8080
    to_port     = 8080
    protocol    = "tcp"
    cidr_blocks = [var.my_ip]
  }

  ingress {
    description = "app access"
    from_port   = 3000
    to_port     = 3000
    protocol    = "tcp"
    cidr_blocks = [var.my_ip]
  }

   ingress {
    description = "app access"
    from_port   = 80
    to_port     = 80
    protocol    = "tcp"
    cidr_blocks = [var.my_ip]
  }



  # Outbound Traffic

  egress {
    description = "Allow Outbound Traffic"
    from_port   = 0
    to_port     = 0
    protocol    = "-1"
    cidr_blocks = ["0.0.0.0/0"]
  }

  tags = {
    Name        = "devops-project-2-sg"
    Environment = "DevOps-Lab"
  }
}



# Create EC2 Instance for DevOps Server

resource "aws_instance" "devops_server" {

  ami           = var.ami_id
  instance_type = var.instance_type
  key_name = var.key_name
  security_groups = [aws_security_group.devops_sg.name]
  associate_public_ip_address = true

  root_block_device {
    volume_size           = var.volume_size
    volume_type           = "gp3"
    delete_on_termination = true
    encrypted             = true
  }

 


  tags = {
    Name        = var.instance_name
    Environment = "DevOps-Lab"
    Project     = "DevOps-Project-2"
  }
}

