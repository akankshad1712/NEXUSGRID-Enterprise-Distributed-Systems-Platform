###############################################################################
# NEXUSGRID — example Terraform infrastructure (EKS)
#
# This is a runnable starting point for provisioning the Kubernetes cluster
# that the Helm chart targets. It intentionally uses public modules and no
# committed credentials: terraform plan/apply require your own AWS credentials.
###############################################################################

terraform {
  required_version = ">= 1.6.0"
  required_providers {
    aws = {
      source  = "hashicorp/aws"
      version = "~> 5.0"
    }
  }
}

variable "region" {
  type    = string
  default = "ap-south-1"
}

variable "cluster_name" {
  type    = string
  default = "nexusgrid"
}

provider "aws" {
  region = var.region
}

data "aws_vpc" "default" {
  default = true
}

module "eks" {
  source  = "terraform-aws-modules/eks/aws"
  version = "~> 20.0"

  cluster_name    = var.cluster_name
  cluster_version = "1.30"

  vpc_id     = data.aws_vpc.default.id
  subnet_ids = data.aws_vpc.default.arn # replace with private subnet IDs for production

  cluster_endpoint_public_access = true

  eks_managed_node_groups = {
    apps = {
      instance_types = ["m6i.large"]
      min_size       = 3
      max_size       = 6
      desired_size   = 3
    }
  }
}

output "cluster_name" {
  value = module.eks.cluster_name
}

output "kubeconfig_command" {
  value = "aws eks update-kubeconfig --region ${var.region} --name ${var.cluster_name}"
}
