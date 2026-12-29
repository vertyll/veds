variable "bootstrap_servers" {
  type        = list(string)
  description = "Kafka bootstrap servers, e.g., [\"localhost:29092\"]"
}

variable "tls_enabled" {
  type        = bool
  description = "Connect to the broker over TLS (SSL listener :9094)"
}

variable "ca_cert_file" {
  type        = string
  description = "Path to the PEM of the CA that signed the broker cert (empty = the system's trust, or no TLS)"
}

variable "partitions" {
  type        = number
  description = "Partition count of every topic"
}

variable "replication_factor" {
  type        = number
  description = "Replication factor of every topic"
}

variable "min_insync_replicas" {
  type        = number
  description = "Replicas that must have a write before it is acknowledged; 2 with a replication factor of 3"
}
